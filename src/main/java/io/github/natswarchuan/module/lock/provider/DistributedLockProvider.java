package io.github.natswarchuan.module.lock.provider;

import io.github.natswarchuan.module.lock.constant.DistributedLockConstant;
import io.github.natswarchuan.module.lock.dto.LockAcquireRequestDto;
import io.github.natswarchuan.module.lock.exception.DistributedLockAcquisitionException;

/**
 * Service Provider Interface (SPI) decoupling fenced distributed mutex acquisition, lease timeout
 * management, and token-verified release from concrete lock backends (local JVM, Redis, JDBC).
 *
 * <p>Host applications may register a primary custom {@code DistributedLockProvider} bean to swap
 * local JVM locking for clustered distributed locks without altering core framework code.
 *
 * @author NatswarChuan
 * @version 0.1.7
 * @since 2026-11-20
 */
public interface DistributedLockProvider {

  /**
   * Attempts fenced lock acquisition using an owner token carried inside {@code request}.
   *
   * @param request fenced lock request DTO
   * @return {@code true} if lock was acquired
   */
  boolean tryAcquireLockWithToken(LockAcquireRequestDto request);

  /**
   * Acquires a fenced lock or throws {@link DistributedLockAcquisitionException} on contention.
   *
   * @param request fenced lock request DTO
   */
  default void acquireLockWithToken(final LockAcquireRequestDto request) {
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
  void releaseLockWithToken(String lockKey, String ownerToken);

  /**
   * Checks whether {@code lockKey} is currently locked.
   *
   * @param lockKey unique resource identifier
   * @return {@code true} if currently held
   */
  boolean isLocked(String lockKey);
}
