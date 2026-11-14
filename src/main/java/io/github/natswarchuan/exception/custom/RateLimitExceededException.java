package io.github.natswarchuan.exception.custom;

import io.github.natswarchuan.exception.base.BaseBusinessException;
import io.github.natswarchuan.common.constant.RateLimitConstant;
import io.github.natswarchuan.common.constant.StandardHttpStatus;

/**
 * Custom Business Exception thrown when a client exceeds configured rate limits.
 *
 * <p>Carries HTTP 429 Too Many Requests status code and RFC-compliant error details.
 *
 * @author NatswarChuan
 * @version 0.0.1
 * @since 2026-11-07
 */
public class RateLimitExceededException extends BaseBusinessException {

  /**
   * Constructs the RateLimitExceededException with standard error code and message.
   *
   * @param message descriptive failure reason
   */
  public RateLimitExceededException(final String message) {
    super(StandardHttpStatus.TOO_MANY_REQUESTS, RateLimitConstant.ERR_RATE_LIMIT_EXCEEDED, message);
  }
}
