package io.github.natswarchuan.exception;


import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.common.constant.CircuitBreakerConstant;
import io.github.natswarchuan.common.constant.StandardHttpStatus;

/**
 * Custom Business Exception thrown when a call is rejected because the target CircuitBreaker is OPEN.
 *
 * <p>Returns HTTP 503 SERVICE_UNAVAILABLE to cleanly communicate transient service unavailability
 * without triggering unhandled internal server error alarms.
 *
 * @author NatswarChuan
 * @version 0.0.1
 * @since 2026-11-07
 */
public class CircuitBreakerOpenException extends BaseBusinessException {

  /**
   * Constructs CircuitBreakerOpenException with default message and HTTP 503 status.
   */
  public CircuitBreakerOpenException() {
    super(
        StandardHttpStatus.SERVICE_UNAVAILABLE,
        CircuitBreakerConstant.ERR_CIRCUIT_BREAKER_OPEN,
        CircuitBreakerConstant.MSG_CIRCUIT_BREAKER_OPEN
    );
  }

  /**
   * Constructs CircuitBreakerOpenException with specific circuit breaker name detail.
   *
   * @param circuitBreakerName identifier of tripped circuit breaker
   */
  public CircuitBreakerOpenException(final String circuitBreakerName) {
    super(
        StandardHttpStatus.SERVICE_UNAVAILABLE,
        CircuitBreakerConstant.ERR_CIRCUIT_BREAKER_OPEN,
        CircuitBreakerConstant.MSG_CIRCUIT_BREAKER_OPEN + CommonConstant.STR_CIRCUIT + circuitBreakerName + CommonConstant.STR_SYMBOL_11
    );
  }
}

