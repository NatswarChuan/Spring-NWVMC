package io.github.natswarchuan.module.lock.helper;

import com.github.benmanes.caffeine.cache.Cache;
import com.github.benmanes.caffeine.cache.Caffeine;
import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.core.annotation.AutoComponent;
import io.github.natswarchuan.module.lock.constant.DistributedLockConstant;
import io.github.natswarchuan.module.lock.dto.DistributedLockLeaseDto;
import io.github.natswarchuan.module.lock.exception.DistributedLockAcquisitionException;
import io.github.natswarchuan.module.lock.provider.DistributedLockProvider;
import java.util.Objects;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.locks.ReentrantLock;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

/**
 * Helper component coordinating bounded distributed lock acquisition, lease expiration, and release
 * implementing {@link DistributedLockProvider}.
 *
 * <p>Employs bounded Caffeine storage and fair {@link ReentrantLock} leases while strictly guarding
 * active locked mutexes against premature cache invalidation across parallel Virtual Threads.
 *
 * @author NatswarChuan
 * @version 0.0.3
 * @since 2026-11-07
 */
@Slf4j
@AutoComponent
@RequiredArgsConstructor
public final class DistributedLockManagerHelper implements DistributedLockProvider {

  private final Cache<String, DistributedLockLeaseDto> lockRegistry =
      Caffeine.newBuilder()
          .maximumSize(DistributedLockConstant.MAX_LOCK_ENTRIES)
          .expireAfterAccess(DistributedLockConstant.DEFAULT_IDLE_EXPIRE_MINUTES, TimeUnit.MINUTES)
          .build();

  /**
   * Attempts to acquire a distributed lock for the specified key within the allotted wait time.
   *
   * @param lockKey unique resource lock key
   * @param waitMs maximum time to wait in milliseconds
   * @param leaseMs lease duration in milliseconds
   * @throws DistributedLockAcquisitionException if lock cannot be acquired
   */
  @Override
  public void acquireLock(final String lockKey, final long waitMs, final long leaseMs) {
    final boolean acquired = tryAcquireLock(lockKey, waitMs, leaseMs);
    if (!acquired) {
      log.warn(CommonConstant.STR_FAILED_TO_ACQUIRE_LOCK_FOR_KEY_WITHI, lockKey, waitMs);
      throw new DistributedLockAcquisitionException(DistributedLockConstant.MSG_LOCK_TIMEOUT);
    }
  }

  /** {@inheritDoc} */
  @Override
  public boolean tryAcquireLock(final String lockKey, final long waitMs, final long leaseMs) {
    Objects.requireNonNull(lockKey);
    log.info(DistributedLockConstant.LOG_ACQUIRING_LOCK, lockKey, waitMs, leaseMs);
    for (int attempt = CommonConstant.ZERO; attempt < CommonConstant.TWO; attempt++) {
      evictExpiredLeaseIfNeeded(lockKey);
      final DistributedLockLeaseDto lease = resolveLeaseByKey(lockKey);
      final boolean acquired = tryLockWithTimeout(lease.getMutex(), waitMs);
      if (!acquired) {
        return false;
      }
      if (isCanonicalActiveLease(lockKey, lease)) {
        lease.getLeaseExpiryEpochMs().set(computeExpiryEpoch(leaseMs));
        log.info(DistributedLockConstant.LOG_LOCK_ACQUIRED, lockKey);
        return true;
      }
      lease.getMutex().unlock();
    }
    return false;
  }

  /**
   * Verifies that the acquired mutex still matches the canonical registry entry so concurrent
   * cleanup cannot cause split-brain locking across two distinct mutex instances.
   *
   * @param lockKey unique resource lock key
   * @param lease acquired lease entry
   * @return {@code true} when {@code lease} remains registered as the canonical entry
   */
  public boolean isCanonicalActiveLease(
      final String lockKey, final DistributedLockLeaseDto lease) {
    final DistributedLockLeaseDto registered = lockRegistry.getIfPresent(lockKey);
    return Objects.equals(registered, lease);
  }

  /**
   * Atomically evicts an idle lease entry inside the concurrent map bucket only when expired and
   * unreferenced by active holders or queued threads.
   *
   * @param lockKey unique lock key
   */
  public void evictExpiredLeaseIfNeeded(final String lockKey) {
    lockRegistry.asMap().computeIfPresent(lockKey, this::retainOrEvictExpiredLease);
  }

  /**
   * Evaluates whether an existing lease entry may be evicted atomically under bucket lock.
   *
   * @param lockKey unique lock key
   * @param existing registered lease entry
   * @return {@code existing} if still active or queued; {@code null} to evict
   */
  public DistributedLockLeaseDto retainOrEvictExpiredLease(
      final String lockKey, final DistributedLockLeaseDto existing) {
    if (existing.getMutex().isLocked()) {
      return existing;
    }
    if (existing.getMutex().hasQueuedThreads()) {
      return existing;
    }
    final long expiry = existing.getLeaseExpiryEpochMs().get();
    if (expiry <= CommonConstant.ZERO_LONG) {
      return existing;
    }
    if (System.currentTimeMillis() > expiry) {
      log.debug(DistributedLockConstant.LOG_EVICTED_EXPIRED_LEASE, lockKey);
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
   * Resolves or lazily creates a bounded lease entry for {@code lockKey}.
   *
   * @param lockKey resource lock key
   * @return active {@link DistributedLockLeaseDto}
   */
  public DistributedLockLeaseDto resolveLeaseByKey(final String lockKey) {
    return lockRegistry
        .asMap()
        .computeIfAbsent(lockKey, key -> DistributedLockLeaseDto.createInitial());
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
  public void releaseLock(final String lockKey) {
    if (Objects.isNull(lockKey)) {
      return;
    }
    log.info(DistributedLockConstant.LOG_RELEASING_LOCK, lockKey);
    final DistributedLockLeaseDto lease = lockRegistry.getIfPresent(lockKey);
    if (Objects.isNull(lease)) {
      return;
    }
    final ReentrantLock mutex = lease.getMutex();
    if (mutex.isHeldByCurrentThread()) {
      lease.getLeaseExpiryEpochMs().set(CommonConstant.ZERO_LONG);
      mutex.unlock();
    }
    lockRegistry.asMap().computeIfPresent(lockKey, (key, current) -> retainOrCleanupIdleLease(current));
  }

  /**
   * Retains active or waiter-queued leases during map cleanup to preserve wait-queue exclusivity.
   *
   * @param current registered lease entry
   * @return {@code current} if held or queued; {@code null} when completely idle
   */
  public DistributedLockLeaseDto retainOrCleanupIdleLease(final DistributedLockLeaseDto current) {
    if (current.getMutex().isLocked()) {
      return current;
    }
    if (current.getMutex().hasQueuedThreads()) {
      return current;
    }
    return null;
  }

  /** {@inheritDoc} */
  @Override
  public boolean isLocked(final String lockKey) {
    if (Objects.isNull(lockKey)) {
      return false;
    }
    final DistributedLockLeaseDto lease = lockRegistry.getIfPresent(lockKey);
    if (Objects.isNull(lease)) {
      return false;
    }
    return lease.getMutex().isLocked();
  }
}
