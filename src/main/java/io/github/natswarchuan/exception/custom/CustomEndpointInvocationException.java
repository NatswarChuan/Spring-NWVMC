package io.github.natswarchuan.exception.custom;

import io.github.natswarchuan.exception.base.BaseBusinessException;
import io.github.natswarchuan.common.constant.StandardHttpStatus;

/**
 * Custom Business Exception thrown when a custom endpoint invocation fails.
 *
 * @author NatswarChuan
 * @version 0.0.1
 * @since 2026-11-07
 */
public class CustomEndpointInvocationException extends BaseBusinessException {

  /**
   * Constructs a new CustomEndpointInvocationException with the specified status, code, and message.
   *
   * @param httpStatus HTTP status to return
   * @param errorCode unique business error code
   * @param message descriptive error message
   */
  public CustomEndpointInvocationException(
      final StandardHttpStatus httpStatus,
      final String errorCode,
      final String message) {
    super(httpStatus, errorCode, message);
  }
}

