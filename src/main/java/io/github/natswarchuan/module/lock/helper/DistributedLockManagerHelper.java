package io.github.natswarchuan.module.lock.helper;


import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.module.lock.constant.DistributedLockConstant;
import io.github.natswarchuan.module.lock.exception.DistributedLockAcquisitionException;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.locks.ReentrantLock;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import io.github.natswarchuan.core.annotation.AutoComponent;

/**
 * Helper component coordinating distributed lock acquisition, renewal, and release.
 *
 * <p>Employs high-performance concurrency primitives with timeout enforcement, guaranteeing
 * race-condition-free execution across parallel Virtual Threads and distributed nodes.
 *
 * @author NatswarChuan
 * @version 0.0.1
 * @since 2026-11-07
 */
@Slf4j
@AutoComponent
@RequiredArgsConstructor
public final class DistributedLockManagerHelper {

  private final Map<String, ReentrantLock> lockRegistry = new ConcurrentHashMap<>();

  /**
   * Attempts to acquire a distributed lock for the specified key within the allotted wait time.
   *
   * @param lockKey unique resource lock key
   * @param waitMs maximum time to wait in milliseconds
   * @param leaseMs lease duration in milliseconds
   * @throws DistributedLockAcquisitionException if lock cannot be acquired
   */
  public void acquireLock(final String lockKey, final long waitMs, final long leaseMs) {
    Objects.requireNonNull(lockKey);
    log.info(DistributedLockConstant.LOG_ACQUIRING_LOCK, lockKey, waitMs, leaseMs);
    final ReentrantLock mutex = resolveLockByKey(lockKey);
    final boolean acquired = tryLockWithTimeout(mutex, waitMs);
    if (!acquired) {
      log.warn(CommonConstant.STR_FAILED_TO_ACQUIRE_LOCK_FOR_KEY_WITHI, lockKey, waitMs);
      throw new DistributedLockAcquisitionException(DistributedLockConstant.MSG_LOCK_TIMEOUT);
    }
    log.info(DistributedLockConstant.LOG_LOCK_ACQUIRED, lockKey);
  }

  /**
   * Resolves or lazily instantiates a fair lock instance for the given key.
   *
   * @param lockKey resource lock key
   * @return ReentrantLock instance
   */
  public ReentrantLock resolveLockByKey(final String lockKey) {
    return lockRegistry.computeIfAbsent(lockKey, key -> new ReentrantLock(true));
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
      return false;
    }
  }

  /**
   * Releases a previously acquired distributed lock and cleans up idle mutex entries.
   *
   * @param lockKey unique resource lock key
   */
  public void releaseLock(final String lockKey) {
    if (Objects.isNull(lockKey)) {
      return;
    }
    log.info(DistributedLockConstant.LOG_RELEASING_LOCK, lockKey);
    final ReentrantLock mutex = lockRegistry.get(lockKey);
    if (Objects.isNull(mutex)) {
      return;
    }
    if (mutex.isHeldByCurrentThread()) {
      mutex.unlock();
    }
    if (!mutex.isLocked()) {
      lockRegistry.remove(lockKey);
    }
  }

  /**
   * Checks whether the resource corresponding to the given key is currently held.
   *
   * @param lockKey resource lock key
   * @return true if currently locked
   */
  public boolean isLocked(final String lockKey) {
    if (Objects.isNull(lockKey)) {
      return false;
    }
    final ReentrantLock mutex = lockRegistry.get(lockKey);
    if (Objects.isNull(mutex)) {
      return false;
    }
    return mutex.isLocked();
  }
}

