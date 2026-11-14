package io.github.natswarchuan.module.idempotent.exception;

import io.github.natswarchuan.exception.base.BaseBusinessException;
import io.github.natswarchuan.module.idempotent.constant.IdempotentConstant;
import io.github.natswarchuan.common.constant.StandardHttpStatus;

/**
 * Custom business exception thrown when an idempotency violation occurs.
 *
 * @author NatswarChuan
 * @version 0.0.1
 * @since 2026-11-07
 */
public class IdempotencyException extends BaseBusinessException {

  /**
   * Initializes exception with Bad Request status and default message.
   *
   * @param message error description
   */
  public IdempotencyException(final String message) {
    super(StandardHttpStatus.BAD_REQUEST, IdempotentConstant.ERR_KEY_MISSING, message);
  }

  /**
   * Initializes exception with custom HTTP status, error code, and message.
   *
   * @param httpStatus custom HTTP status code
   * @param errorCode error code identifier
   * @param message error description
   */
  public IdempotencyException(
      final StandardHttpStatus httpStatus,
      final String errorCode,
      final String message) {
    super(httpStatus, errorCode, message);
  }
}

