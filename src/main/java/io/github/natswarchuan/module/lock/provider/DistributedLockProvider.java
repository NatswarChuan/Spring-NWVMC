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

  /**
   * Attempts fenced lock acquisition using an owner token carried inside {@code request}.
   *
   * @param request fenced lock request DTO
   * @return {@code true} if lock was acquired
   */
  default boolean tryAcquireLockWithToken(
      final io.github.natswarchuan.module.lock.dto.LockAcquireRequestDto request) {
    return tryAcquireLock(request.getLockKey(), request.getWaitMs(), request.getLeaseMs());
  }

  /**
   * Acquires a fenced lock or throws {@link DistributedLockAcquisitionException} on contention.
   *
   * @param request fenced lock request DTO
   */
  default void acquireLockWithToken(
      final io.github.natswarchuan.module.lock.dto.LockAcquireRequestDto request) {
    if (!tryAcquireLockWithToken(request)) {
      throw new DistributedLockAcquisitionException(DistributedLockConstant.MSG_LOCK_TIMEOUT);
    }
  }

  /**
   * Releases a previously acquired lock only when owned by {@code ownerToken}.
   *
   * @param lockKey unique resource identifier
   * @param ownerToken fencing token presented at acquisition
   */
  default void releaseLockWithToken(final String lockKey, final String ownerToken) {
    releaseLock(lockKey);
  }
}
