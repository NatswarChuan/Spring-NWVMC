package io.github.natswarchuan.exception.custom;

import io.github.natswarchuan.exception.base.BaseBusinessException;
import io.github.natswarchuan.common.constant.RetryConstant;
import io.github.natswarchuan.common.constant.StandardHttpStatus;
import java.util.Objects;

/**
 * Custom business exception thrown when an operation fails repeatedly and exhausts its retry policy.
 *
 * @author NatswarChuan
 * @version 0.0.1
 * @since 2026-11-07
 */
public class RetryExhaustedException extends BaseBusinessException {

  /**
   * Constructs RetryExhaustedException with default message and HTTP 500 status.
   */
  public RetryExhaustedException() {
    super(
        StandardHttpStatus.INTERNAL_SERVER_ERROR,
        RetryConstant.ERR_RETRY_EXHAUSTED,
        RetryConstant.MSG_RETRY_EXHAUSTED
    );
  }

  /**
   * Constructs RetryExhaustedException with specific failure detail and cause.
   *
   * @param message specific failure description
   * @param cause underlying cause
   */
  public RetryExhaustedException(final String message, final Throwable cause) {
    super(
        StandardHttpStatus.INTERNAL_SERVER_ERROR,
        RetryConstant.ERR_RETRY_EXHAUSTED,
        message
    );
    if (Objects.nonNull(cause)) {
      initCause(cause);
    }
  }
}

