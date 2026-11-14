package io.github.natswarchuan.core.annotation;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Inherited;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Declarative Retry resilience annotation for controller interfaces and methods.
 *
 * <p>Enables automatic exponential backoff retry for transient network, deadlock, or database glitches
 * without polluting business service methods with imperative loops.
 *
 * @author NatswarChuan
 * @version 0.0.1
 * @since 2026-11-07
 */
@Target({ElementType.TYPE, ElementType.METHOD})
@Retention(RetentionPolicy.RUNTIME)
@Documented
@Inherited
public @interface EntityRetry {

  /**
   * Logical retry instance name. Defaults to entity class name.
   *
   * @return name of the retry configuration
   */
  String name() default "";

  /**
   * Maximum number of retry attempts including the initial call. Default is 3.
   *
   * @return max attempts
   */
  int maxAttempts() default 3;

  /**
   * Initial wait duration between retry attempts in milliseconds. Default is 500ms.
   *
   * @return wait duration in milliseconds
   */
  long waitDurationMs() default 500L;

  /**
   * Exponential backoff multiplier. Default is 2.0x (e.g. 500ms -> 1000ms -> 2000ms).
   *
   * @return backoff multiplier
   */
  double backoffMultiplier() default 2.0d;
}

