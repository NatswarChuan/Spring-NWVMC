package io.github.natswarchuan.core.annotation;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Inherited;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Declarative Circuit Breaker resilience annotation for controller interfaces and methods.
 *
 * <p>Protects downstream entity and service methods against cascading failures by monitoring
 * call success rates and tripping the circuit when errors exceed the configured threshold.
 *
 * @author NatswarChuan
 * @version 0.0.1
 * @since 2026-11-07
 */
@Target({ElementType.TYPE, ElementType.METHOD})
@Retention(RetentionPolicy.RUNTIME)
@Documented
@Inherited
public @interface EntityCircuitBreaker {

  /**
   * Logical circuit breaker instance name. Defaults to entity class name.
   *
   * @return name of the circuit breaker
   */
  String name() default "";

  /**
   * Failure rate threshold percentage (1.0 to 100.0) above which the circuit opens.
   *
   * @return failure threshold percentage
   */
  float failureRateThreshold() default 50.0f;

  /**
   * Duration in seconds to wait in OPEN state before transitioning to HALF_OPEN.
   *
   * @return wait duration in seconds
   */
  int waitDurationInOpenStateSeconds() default 10;

  /**
   * Number of calls evaluated in the sliding window.
   *
   * @return sliding window size
   */
  int slidingWindowSize() default 20;

  /**
   * Permitted number of calls in HALF_OPEN state to determine circuit recovery.
   *
   * @return number of trial calls
   */
  int permittedNumberOfCallsInHalfOpenState() default 5;
}

