package io.github.natswarchuan.module.lock.exception;

import io.github.natswarchuan.exception.base.BaseBusinessException;
import io.github.natswarchuan.module.lock.constant.DistributedLockConstant;
import io.github.natswarchuan.common.constant.StandardHttpStatus;

/**
 * Custom Business Exception thrown when a distributed lock cannot be acquired within the designated timeout.
 *
 * @author NatswarChuan
 * @version 0.0.1
 * @since 2026-11-07
 */
public class DistributedLockAcquisitionException extends BaseBusinessException {

  /**
   * Constructs a new DistributedLockAcquisitionException with HTTP 409 Conflict status.
   *
   * @param message descriptive failure reason
   */
  public DistributedLockAcquisitionException(final String message) {
    super(StandardHttpStatus.CONFLICT, DistributedLockConstant.ERR_LOCK_ACQUISITION_FAILED, message);
  }
}

