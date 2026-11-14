package io.github.natswarchuan.module.timetravel.exception;

import io.github.natswarchuan.exception.base.BaseBusinessException;
import io.github.natswarchuan.module.timetravel.constant.TimeTravelConstant;
import io.github.natswarchuan.common.constant.StandardHttpStatus;

/**
 * Custom business exception thrown when historical entity state cannot be reconstructed.
 *
 * @author NatswarChuan
 */
public class TimeTravelReconstructionException extends BaseBusinessException {

  /**
   * Initializes exception with default Bad Request status and error code.
   *
   * @param message error description
   */
  public TimeTravelReconstructionException(final String message) {
    super(StandardHttpStatus.BAD_REQUEST, TimeTravelConstant.ERR_RECONSTRUCTION_FAILED, message);
  }

  /**
   * Initializes exception with custom HTTP status, error code, and message.
   *
   * @param httpStatus custom HTTP status code
   * @param errorCode error code identifier
   * @param message error description
   */
  public TimeTravelReconstructionException(
      final StandardHttpStatus httpStatus,
      final String errorCode,
      final String message) {
    super(httpStatus, errorCode, message);
  }
}

