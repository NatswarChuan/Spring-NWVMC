package io.github.natswarchuan.core.annotation;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Declarative performance profiling and latency alerting annotation.
 *
 * <p>Instruments dynamic proxy controller dispatches to track latency and issue warning logs
 * when execution duration exceeds the configured threshold.
 *
 * @author NatswarChuan
 * @version 0.0.1
 * @since 2026-11-06
 */
@Target({ElementType.TYPE, ElementType.METHOD})
@Retention(RetentionPolicy.RUNTIME)
@Documented
public @interface TrackExecutionTime {

  /**
   * Latency threshold in milliseconds beyond which warning alerts are generated.
   *
   * @return threshold duration in milliseconds
   * @author NatswarChuan
   */
  long warningThresholdMs() default 500L;
}

