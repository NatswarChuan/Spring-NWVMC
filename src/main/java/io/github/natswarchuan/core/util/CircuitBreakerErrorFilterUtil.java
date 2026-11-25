package io.github.natswarchuan.core.util;

import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.common.constant.StandardHttpStatus;
import io.github.natswarchuan.exception.BaseBusinessException;
import io.github.natswarchuan.exception.util.ExceptionCauseUnwrapperUtil;
import java.util.Objects;

/**
 * Pure Java utility classifying exceptions for declarative Resilience4j circuit breakers.
 *
 * <p>Prevents deterministic client-side 4xx {@link BaseBusinessException} outcomes ({@code 400},
 * {@code 401}, {@code 403}, {@code 404}, {@code 409}, {@code 422}, {@code 429}) from falsely
 * tripping a circuit breaker into {@code OPEN} state while still recording genuine server 5xx and
 * infrastructure failures.
 *
 * @author NatswarChuan
 * @version 0.0.3
 * @since 2026-11-24
 */
public final class CircuitBreakerErrorFilterUtil {

  private CircuitBreakerErrorFilterUtil() {
    throw new UnsupportedOperationException(CommonConstant.MSG_UTILITY_CLASS);
  }

  /**
   * Determines whether a thrown exception represents a client-caused 4xx business error that should
   * be ignored by the circuit breaker failure rate calculation.
   *
   * @param throwable candidate failure thrown during proxy invocation
   * @return {@code true} when unwrapped cause is a {@link BaseBusinessException} with HTTP 4xx code
   */
  public static boolean isClientBusinessError(final Throwable throwable) {
    if (Objects.isNull(throwable)) {
      return false;
    }
    final Throwable unwrapped = ExceptionCauseUnwrapperUtil.unwrapReflectiveWrapper(throwable);
    if (!(unwrapped instanceof BaseBusinessException businessException)) {
      return false;
    }
    return isFourXxStatus(businessException.getStatusCode());
  }

  /**
   * Checks whether an HTTP status code belongs to the client error 4xx class ({@code 400..499}).
   *
   * @param statusCode numeric HTTP status code
   * @return {@code true} when status is within {@code [400, 499]}
   */
  public static boolean isFourXxStatus(final int statusCode) {
    if (statusCode < StandardHttpStatus.BAD_REQUEST.value()) {
      return false;
    }
    return statusCode < StandardHttpStatus.INTERNAL_SERVER_ERROR.value();
  }
}
