package io.github.natswarchuan.module.aop.aspect;


import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.common.constant.AopConstant;
import io.github.natswarchuan.common.constant.LogConstant;
import io.github.natswarchuan.config.properties.ControllerToApiProperties;
import io.github.natswarchuan.core.annotation.TrackExecutionTime;
import java.util.Objects;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import io.github.natswarchuan.core.annotation.AutoComponent;

/**
 * Aspect measuring execution latency of dynamic proxy controller actions
 * and issuing warnings when execution duration violates configured SLA thresholds.
 *
 * @author NatswarChuan
 * @version 0.0.1
 * @since 2026-11-06
 */
@Slf4j
@Aspect
@AutoComponent
@RequiredArgsConstructor
public class ExecutionProfilingAspect {

  private final ControllerToApiProperties frameworkProperties;

  /**
   * Around advice profiling duration of annotated method invocations.
   *
   * @param joinPoint join point context
   * @param annotation profiling metadata
   * @return invocation output
   * @throws Throwable if underlying method throws
   */
  @Around("@within(annotation) || @annotation(annotation)")
  public Object profileExecutionTime(
      final ProceedingJoinPoint joinPoint,
      final TrackExecutionTime annotation) throws Throwable {
    if (!isProfilingActive()) {
      return joinPoint.proceed();
    }

    final long startTime = System.currentTimeMillis();
    try {
      return joinPoint.proceed();
    } finally {
      final long duration = System.currentTimeMillis() - startTime;
      final long threshold = resolveThreshold(annotation);
      checkAndLogDuration(joinPoint.getSignature().toShortString(), duration, threshold);
    }
  }

  /**
   * Evaluates duration against threshold and emits log at appropriate level.
   *
   * @param signature method signature
   * @param duration elapsed execution duration in milliseconds
   * @param threshold warning threshold in milliseconds
   */
  public void checkAndLogDuration(final String signature, final long duration, final long threshold) {
    if (duration > threshold) {
      log.warn(
          CommonConstant.STR_PERFORMANCE_WARNING_METHOD_EXCEEDED,
          signature,
          duration,
          threshold
      );
      return;
    }
    log.debug(
        CommonConstant.STR_PERFORMANCE_METRIC_METHOD_COMPLETED,
        signature,
        duration
    );
  }

  /**
   * Resolves effective latency threshold from annotation or framework configuration.
   *
   * @param annotation profiling annotation
   * @return threshold in milliseconds
   */
  public long resolveThreshold(final TrackExecutionTime annotation) {
    if (Objects.nonNull(annotation)) {
      return annotation.warningThresholdMs();
    }
    if (Objects.nonNull(frameworkProperties.getAop())) {
      return frameworkProperties.getAop().getSlowExecutionThresholdMs();
    }
    return AopConstant.DEFAULT_SLOW_THRESHOLD_MS;
  }

  /**
   * Checks whether execution latency profiling is active globally.
   *
   * @return {@code true} if active
   */
  public boolean isProfilingActive() {
    if (Objects.isNull(frameworkProperties.getAop())) {
      return false;
    }
    return frameworkProperties.getAop().isExecutionProfilingEnabled();
  }
}

