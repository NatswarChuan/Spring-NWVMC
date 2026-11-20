package io.github.natswarchuan.module.lock.provider;

import io.github.natswarchuan.module.lock.constant.DistributedLockConstant;
import io.github.natswarchuan.module.lock.exception.DistributedLockAcquisitionException;

/**
 * Service Provider Interface (SPI) decoupling distributed mutex acquisition, lease timeout
 * management, and release from concrete lock backends (local JVM Caffeine/ReentrantLock, Redis,
 * JDBC advisory locks).
 *
 * <p>Host applications may register a primary custom {@code DistributedLockProvider} bean to swap
 * local JVM locking for clustered distributed locks without altering core framework code.
 *
 * @author NatswarChuan
 * @version 0.0.3
 * @since 2026-11-20
 */
public interface DistributedLockProvider {

  /**
   * Acquires an exclusive lock or throws {@link DistributedLockAcquisitionException} when contention
   * exceeds {@code waitMs}.
   *
   * @param lockKey unique resource identifier
   * @param waitMs maximum wait time in milliseconds
   * @param leaseMs configured lease TTL in milliseconds
   */
  default void acquireLock(final String lockKey, final long waitMs, final long leaseMs) {
    if (!tryAcquireLock(lockKey, waitMs, leaseMs)) {
      throw new DistributedLockAcquisitionException(DistributedLockConstant.MSG_LOCK_TIMEOUT);
    }
  }

  /**
   * Attempts to acquire a mutually exclusive lock for {@code lockKey} within {@code waitMs}.
   *
   * @param lockKey unique resource identifier
   * @param waitMs maximum wait time in milliseconds
   * @param leaseMs configured lease TTL in milliseconds
   * @return {@code true} if the lock was acquired cleanly
   */
  boolean tryAcquireLock(String lockKey, long waitMs, long leaseMs);

  /**
   * Releases a previously held lock identified by {@code lockKey}.
   *
   * @param lockKey unique resource identifier
   */
  void releaseLock(String lockKey);

  /**
   * Checks whether {@code lockKey} is currently locked.
   *
   * @param lockKey unique resource identifier
   * @return {@code true} if currently held
   */
  boolean isLocked(String lockKey);
}
