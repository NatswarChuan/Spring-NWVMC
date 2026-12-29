package io.github.natswarchuan.module.lock.helper;

import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.core.annotation.AutoComponent;
import io.github.natswarchuan.module.lock.constant.DistributedLockConstant;
import io.github.natswarchuan.module.lock.dto.DistributedLockLeaseDto;
import io.github.natswarchuan.module.lock.exception.DistributedLockAcquisitionException;
import io.github.natswarchuan.module.lock.provider.DistributedLockProvider;
import java.util.Objects;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.locks.ReentrantLock;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

/**
 * Helper component coordinating atomic distributed lock acquisition, lease expiration, and release
 * implementing {@link DistributedLockProvider}.
 *
 * <p>Uses {@link ConcurrentHashMap#compute} reference counting around fair {@link ReentrantLock}
 * leases so active waiters and holders can never be evicted concurrently by background timers or
 * capacity sweeps. Note: {@code leaseMs} is advisory for idle-entry eviction on this JVM-local
 * provider; use a clustered Redis/JDBC {@link DistributedLockProvider} bean for hard TTL leases.
 *
 * @author NatswarChuan
 * @version 0.1.6
 * @since 2026-11-07
 */
@Slf4j
@AutoComponent
@RequiredArgsConstructor
public final class DistributedLockManagerHelper implements DistributedLockProvider {

  private final ConcurrentMap<String, DistributedLockLeaseDto> lockRegistry =
      new ConcurrentHashMap<>();
  private final java.util.concurrent.atomic.AtomicBoolean localWarningLogged =
      new java.util.concurrent.atomic.AtomicBoolean(false);

  /** {@inheritDoc} */
  @Override
  public void acquireLockWithToken(
      final io.github.natswarchuan.module.lock.dto.LockAcquireRequestDto request) {
    final boolean acquired = tryAcquireLockWithToken(request);
    if (!acquired) {
      log.warn(
          CommonConstant.STR_FAILED_TO_ACQUIRE_LOCK_FOR_KEY_WITHI,
          request.getLockKey(),
          request.getWaitMs());
      throw new DistributedLockAcquisitionException(DistributedLockConstant.MSG_LOCK_TIMEOUT);
    }
  }

  /** {@inheritDoc} */
  @Override
  public boolean tryAcquireLockWithToken(
      final io.github.natswarchuan.module.lock.dto.LockAcquireRequestDto request) {
    if (Objects.isNull(request)) {
      throw new io.github.natswarchuan.exception.InvalidParameterException(
          DistributedLockConstant.ERR_LOCK_ACQUISITION_FAILED,
          DistributedLockConstant.MSG_LOCK_KEY_REQUIRED);
    }
    final String lockKey = request.getLockKey();
    final long waitMs = request.getWaitMs();
    final long leaseMs = request.getLeaseMs();
    if (Objects.isNull(lockKey)) {
      throw new io.github.natswarchuan.exception.InvalidParameterException(
          DistributedLockConstant.ERR_LOCK_ACQUISITION_FAILED,
          DistributedLockConstant.MSG_LOCK_KEY_REQUIRED);
    }
    if (localWarningLogged.compareAndSet(false, true)) {
      log.warn(DistributedLockConstant.LOG_JVM_LOCAL_LOCK_WARNING);
    }
    log.info(DistributedLockConstant.LOG_ACQUIRING_LOCK, lockKey, waitMs, leaseMs);
    evictExpiredEntriesIfOverCapacity();
    final DistributedLockLeaseDto lease = reserveLeaseByKey(lockKey);
    final boolean acquired = tryLockWithTimeout(lease.getMutex(), waitMs);
    if (!acquired) {
      releaseLeaseReservation(lockKey, lease);
      return false;
    }
    lease.getOwnerToken().set(request.getOwnerToken());
    lease.getLeaseExpiryEpochMs().set(computeExpiryEpoch(leaseMs));
    log.info(DistributedLockConstant.LOG_LOCK_ACQUIRED, lockKey);
    return true;
  }

  /** Atomically reserves or creates a lease entry under the bucket lock. */
  public DistributedLockLeaseDto reserveLeaseByKey(final String lockKey) {
    return lockRegistry.compute(lockKey, this::allocateOrIncrementLease);
  }
  /** Allocates a new active lease or atomically increments active reference count. */
  public DistributedLockLeaseDto allocateOrIncrementLease(
      final String lockKey, final DistributedLockLeaseDto existing) {
    if (Objects.isNull(existing)) {
      final DistributedLockLeaseDto created = DistributedLockLeaseDto.createInitial();
      created.getActiveReferences().incrementAndGet();
      return created;
    }
    if (isIdleAndExpired(existing)) {
      log.debug(DistributedLockConstant.LOG_EVICTED_EXPIRED_LEASE, lockKey);
      final DistributedLockLeaseDto replacement = DistributedLockLeaseDto.createInitial();
      replacement.getActiveReferences().incrementAndGet();
      return replacement;
    }
    existing.getActiveReferences().incrementAndGet();
    return existing;
  }
  /** Evaluates whether an unreferenced lease entry has surpassed its lease deadline. */
  public boolean isIdleAndExpired(final DistributedLockLeaseDto existing) {
    if (existing.getActiveReferences().get() > CommonConstant.ZERO) {
      return false;
    }
    if (existing.getMutex().isLocked()) {
      return false;
    }
    if (existing.getMutex().hasQueuedThreads()) {
      return false;
    }
    final long expiry = existing.getLeaseExpiryEpochMs().get();
    if (expiry <= CommonConstant.ZERO_LONG) {
      return false;
    }
    return System.currentTimeMillis() > expiry;
  }
  /** Decrements active reservation count on a failed acquisition attempt and evicts when idle. */
  public void releaseLeaseReservation(
      final String lockKey, final DistributedLockLeaseDto expected) {
    lockRegistry.computeIfPresent(
        lockKey, (key, current) -> decrementAndEvictIfIdle(current, expected));
  }
  /** Retains active or waiter-queued leases during map cleanup. */
  public DistributedLockLeaseDto decrementAndEvictIfIdle(
      final DistributedLockLeaseDto current, final DistributedLockLeaseDto expected) {
    if (!Objects.equals(current, expected)) {
      return current;
    }
    final int remaining = current.getActiveReferences().decrementAndGet();
    if (remaining > CommonConstant.ZERO) {
      return current;
    }
    if (current.getMutex().isLocked()) {
      return current;
    }
    if (current.getMutex().hasQueuedThreads()) {
      return current;
    }
    return null;
  }

  /**
   * Atomically evicts an idle expired lease entry inside the concurrent map bucket only when
   * expired and unreferenced by active holders or queued threads.
   *
   * @param lockKey unique lock key
   */
  public void evictExpiredLeaseIfNeeded(final String lockKey) {
    if (Objects.isNull(lockKey)) {
      return;
    }
    lockRegistry.computeIfPresent(lockKey, this::retainOrEvictCapacityEntry);
  }

  /**
   * Performs a bounded sweep of expired idle entries only when registry size crosses capacity limit.
   */
  public void evictExpiredEntriesIfOverCapacity() {
    if (lockRegistry.size() < DistributedLockConstant.MAX_LOCK_ENTRIES) {
      return;
    }
    for (final String key : lockRegistry.keySet()) {
      lockRegistry.computeIfPresent(key, this::retainOrEvictCapacityEntry);
    }
  }

  /**
   * Evicts a single capacity-sweep entry inside bucket lock only when completely idle and expired.
   *
   * @param lockKey unique lock key
   * @param existing currently mapped lease entry
   * @return {@code existing} if still active or fresh; {@code null} to evict
   */
  public DistributedLockLeaseDto retainOrEvictCapacityEntry(
      final String lockKey, final DistributedLockLeaseDto existing) {
    if (isIdleAndExpired(existing)) {
      log.debug(DistributedLockConstant.LOG_EVICTED_CAPACITY_LEASE, lockKey);
      return null;
    }
    return existing;
  }

  /**
   * Computes lease expiration timestamp in epoch milliseconds from configured {@code leaseMs}.
   *
   * @param leaseMs requested lease duration in milliseconds
   * @return future expiration epoch timestamp, or {@code 0L} when unbounded
   */
  public long computeExpiryEpoch(final long leaseMs) {
    if (leaseMs <= CommonConstant.ZERO_LONG) {
      return CommonConstant.ZERO_LONG;
    }
    return System.currentTimeMillis() + leaseMs;
  }

  /**
   * Resolves or lazily instantiates a fair lock instance for the given key.
   *
   * @param lockKey resource lock key
   * @return ReentrantLock instance
   */
  public ReentrantLock resolveLockByKey(final String lockKey) {
    return resolveLeaseByKey(lockKey).getMutex();
  }

  /**
   * Resolves or lazily creates a lease entry for {@code lockKey} without holding a wait reservation.
   *
   * @param lockKey resource lock key
   * @return active {@link DistributedLockLeaseDto}
   */
  public DistributedLockLeaseDto resolveLeaseByKey(final String lockKey) {
    return lockRegistry.computeIfAbsent(lockKey, key -> DistributedLockLeaseDto.createInitial());
  }

  /**
   * Attempts to lock the mutex with the specified timeout in milliseconds.
   *
   * @param mutex lock instance
   * @param waitMs timeout in milliseconds
   * @return true if locked successfully
   */
  public boolean tryLockWithTimeout(final ReentrantLock mutex, final long waitMs) {
    try {
      return mutex.tryLock(waitMs, TimeUnit.MILLISECONDS);
    } catch (final InterruptedException ex) {
      Thread.currentThread().interrupt();
      log.debug(DistributedLockConstant.MSG_LOCK_TIMEOUT, ex);
      return false;
    }
  }

  /** {@inheritDoc} */
  @Override
  public void releaseLockWithToken(final String lockKey, final String ownerToken) {
    if (Objects.isNull(lockKey)) {
      return;
    }
    log.info(DistributedLockConstant.LOG_RELEASING_LOCK, lockKey);
    final DistributedLockLeaseDto lease = lockRegistry.get(lockKey);
    if (Objects.isNull(lease)) {
      return;
    }
    final ReentrantLock mutex = lease.getMutex();
    if (!mutex.isHeldByCurrentThread()) {
      return;
    }
    final String heldToken = lease.getOwnerToken().get();
    if (Objects.nonNull(heldToken)) {
      if (!io.github.natswarchuan.common.util.ConstantTimeComparisonUtil.constantTimeEquals(
          heldToken, ownerToken)) {
        return;
      }
    }
    if (mutex.getHoldCount() <= CommonConstant.ONE) {
      lease.getOwnerToken().set(null);
      lease.getLeaseExpiryEpochMs().set(CommonConstant.ZERO_LONG);
    }
    mutex.unlock();
    releaseLeaseReservation(lockKey, lease);
  }

  /** {@inheritDoc} */
  @Override
  public boolean isLocked(final String lockKey) {
    if (Objects.isNull(lockKey)) {
      return false;
    }
    final DistributedLockLeaseDto lease = lockRegistry.get(lockKey);
    if (Objects.isNull(lease)) {
      return false;
    }
    return lease.getMutex().isLocked();
  }
}
