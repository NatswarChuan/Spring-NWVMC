package io.github.natswarchuan.common.constant;

import io.github.natswarchuan.common.constant.CommonConstant;

/**
 * Constants defining keys and error parameters for Circuit Breaker and Resilience subsystem.
 *
 * @author NatswarChuan
 * @version 0.0.1
 * @since 2026-11-07
 */
public final class CircuitBreakerConstant {

  private CircuitBreakerConstant() {
    throw new UnsupportedOperationException(CommonConstant.MSG_UTILITY_CLASS);
  }

  /** Default failure rate threshold percentage (50%). */
  public static final float DEFAULT_FAILURE_RATE_THRESHOLD = 50.0f;

  /** Default wait duration in open state in seconds (10s). */
  public static final int DEFAULT_WAIT_DURATION_IN_OPEN_STATE_SECONDS = 10;

  /** Default sliding window size for call evaluation (20 calls). */
  public static final int DEFAULT_SLIDING_WINDOW_SIZE = 20;

  /** Default permitted number of calls in half-open state (5 calls). */
  public static final int DEFAULT_PERMITTED_CALLS_IN_HALF_OPEN_STATE = 5;

  /** Error code for open circuit breaker. */
  public static final String ERR_CIRCUIT_BREAKER_OPEN = "error.resilience.circuit_breaker_open";

  /** Default message for circuit breaker rejection. */
  public static final String MSG_CIRCUIT_BREAKER_OPEN = "Target service circuit breaker is OPEN. Upstream execution rejected to protect system stability.";

  /** Log template on circuit breaker fallback or trip. */
  public static final String LOG_CIRCUIT_BREAKER_TRIPPED = "Circuit breaker tripped for name={}, state=OPEN, calls evaluated={}";

  /** Warning log when two distinct entity classes collide on the same SimpleName circuit breaker key. */
  public static final String LOG_CIRCUIT_NAME_COLLISION =
      "CircuitBreaker name collision detected for '{}' between '{}' and '{}'. Set @EntityCircuitBreaker(name=...) or enable FQCN naming.";

  /** REST Endpoint for circuit breaker health and telemetry. */
  public static final String PATH_CIRCUIT_BREAKER_HEALTH = "/api/v1/system/resilience/circuit-breakers";

  /** Tag name for Resilience Telemetry Swagger documentation. */
  public static final String SWAGGER_TAG_RESILIENCE = "System Telemetry & Resilience";

  /** Tag description for Resilience Swagger documentation. */
  public static final String SWAGGER_DESC_RESILIENCE = "Endpoints for inspecting live Resilience4j Circuit Breakers, failure rates, and cluster fault-tolerance";
}

