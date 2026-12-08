package io.github.natswarchuan.core.proxy.util;

import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.common.constant.LogConstant;
import io.github.natswarchuan.core.proxy.dto.IdempotencyGuardTokenDto;
import io.github.natswarchuan.core.proxy.dto.ProxyGuardContextDto;
import io.github.natswarchuan.core.proxy.dto.ProxyInvocationOutcomeDto;
import io.github.natswarchuan.core.proxy.dto.ProxyProtectedInvocationDto;
import io.github.natswarchuan.core.proxy.helper.ProxyInvocationDependenciesHelper;
import io.github.resilience4j.circuitbreaker.CircuitBreaker;
import io.github.resilience4j.retry.Retry;
import java.util.Objects;
import lombok.extern.slf4j.Slf4j;

/**
 * Pure Java stateless utility handling guard preparation, response finalization, idempotency
 * completion, circuit-breaker feedback, and Micrometer telemetry for proxy endpoints.
 *
 * @author NatswarChuan
 * @version 0.1.2
 * @since 2026-12-08
 */
@Slf4j
public final class ControllerProxyTelemetryUtil {

  private ControllerProxyTelemetryUtil() {
    throw new UnsupportedOperationException(CommonConstant.MSG_UTILITY_CLASS);
  }

  /**
   * Evaluates RBAC security, rate limiting, idempotency, circuit breaker, retry, and datasource
   * routing prior to proxy dispatch.
   *
   * @param entityClass managed entity class
   * @param request encapsulated invocation descriptor
   * @param deps proxy runtime dependencies
   * @return acquired guard execution context for finalization or failure cleanup
   */
  public static ProxyGuardContextDto prepareProtectedGuards(
      final Class<?> entityClass,
      final ProxyProtectedInvocationDto request,
      final ProxyInvocationDependenciesHelper deps) {
    log.debug(LogConstant.START_METHOD, LogConstant.OP_PREPARE_PROTECTED_GUARDS);
    final long startNanos = System.nanoTime();
    ControllerProxyEscapeUtil.evaluateSecurityIfPresent(
        entityClass, request.getMethodName(), deps);
    ControllerProxyEscapeUtil.evaluateRateLimitIfPresent(
        request.getMethod(), request.getArgs(), deps);
    final IdempotencyGuardTokenDto idempotencyToken =
        ControllerProxyOutcomeUtil.beginIdempotencyGuardToken(
            entityClass, request.getMethod(), deps);
    final CircuitBreaker circuitBreaker =
        ControllerProxyOutcomeUtil.resolveEffectiveCircuitBreaker(
            entityClass, request.getMethod(), deps);
    ControllerProxyOutcomeUtil.acquireCircuitBreakerPermission(circuitBreaker, deps);
    final Retry retry =
        ControllerProxyOutcomeUtil.resolveEffectiveRetry(entityClass, request.getMethod(), deps);
    ControllerProxyOutcomeUtil.bindDataSourceContext(request.getMethod(), deps);
    log.debug(LogConstant.FINISH_METHOD, LogConstant.OP_PREPARE_PROTECTED_GUARDS);
    return ProxyGuardContextDto.builder()
        .entitySimpleName(entityClass.getSimpleName())
        .method(request.getMethod())
        .methodName(request.getMethodName())
        .idempotencyToken(idempotencyToken)
        .circuitBreaker(circuitBreaker)
        .permitAcquired(Objects.nonNull(circuitBreaker))
        .retry(retry)
        .startNanos(startNanos)
        .build();
  }

  /**
   * Finalizes successful guarded dispatch by wrapping outcome transformations and telemetry.
   *
   * @param guards acquired guard context
   * @param rawResult raw service result
   * @param deps proxy runtime dependencies
   * @return transformed response payload
   */
  public static Object finalizeGuardSuccess(
      final ProxyGuardContextDto guards,
      final Object rawResult,
      final ProxyInvocationDependenciesHelper deps) {
    log.debug(LogConstant.START_METHOD, LogConstant.OP_FINALIZE_GUARD_SUCCESS);
    final Object processedResult =
        finalizeSuccessfulInvocation(
            ProxyInvocationOutcomeDto.builder()
                .entitySimpleName(guards.getEntitySimpleName())
                .method(guards.getMethod())
                .methodName(guards.getMethodName())
                .idempotencyToken(guards.getIdempotencyToken())
                .circuitBreaker(guards.getCircuitBreaker())
                .rawResult(rawResult)
                .startNanos(guards.getStartNanos())
                .build(),
            deps);
    log.debug(LogConstant.FINISH_METHOD, LogConstant.OP_FINALIZE_GUARD_SUCCESS);
    return processedResult;
  }

  /**
   * Records failure cleanup after a guarded dispatch throws an error.
   *
   * @param guards acquired guard context (may be {@code null} if guard setup failed early)
   * @param ex failure cause
   * @param deps proxy runtime dependencies
   */
  public static void recordGuardFailure(
      final ProxyGuardContextDto guards,
      final Throwable ex,
      final ProxyInvocationDependenciesHelper deps) {
    log.debug(LogConstant.START_METHOD, LogConstant.OP_RECORD_GUARD_FAILURE);
    try {
      if (Objects.isNull(guards)) {
        return;
      }
      ControllerProxyOutcomeUtil.releaseIdempotency(guards.getIdempotencyToken(), deps);
      recordFailureOutcome(
          ProxyInvocationOutcomeDto.builder()
              .entitySimpleName(guards.getEntitySimpleName())
              .circuitBreaker(guards.getCircuitBreaker())
              .permitAcquired(guards.isPermitAcquired())
              .methodName(guards.getMethodName())
              .startNanos(guards.getStartNanos())
              .failureCause(ex)
              .build(),
          deps);
    } finally {
      log.debug(LogConstant.FINISH_METHOD, LogConstant.OP_RECORD_GUARD_FAILURE);
    }
  }

  /**
   * Applies response masking, DTO projection, caching, idempotency completion, and success metrics.
   *
   * @param outcome captured successful invocation context
   * @param deps proxy runtime dependencies
   * @return post-processed response payload
   */
  public static Object finalizeSuccessfulInvocation(
      final ProxyInvocationOutcomeDto outcome, final ProxyInvocationDependenciesHelper deps) {
    log.debug(LogConstant.START_METHOD, LogConstant.OP_PROXY_FINALIZE_SUCCESS);
    final Object processedResult =
        ControllerProxyOutcomeUtil.applyPostExecutionTransforms(
            outcome.getMethod(), outcome.getRawResult(), deps);
    ControllerProxyOutcomeUtil.completeIdempotency(outcome.getIdempotencyToken(), deps);
    recordSuccessOutcome(outcome, deps, System.nanoTime() - outcome.getStartNanos());
    log.debug(LogConstant.FINISH_METHOD, LogConstant.OP_PROXY_FINALIZE_SUCCESS);
    return processedResult;
  }

  /**
   * Records failure metrics and circuit-breaker error signal only when permission was acquired.
   *
   * @param outcome captured failure context
   * @param deps proxy runtime dependencies
   */
  public static void recordFailureOutcome(
      final ProxyInvocationOutcomeDto outcome, final ProxyInvocationDependenciesHelper deps) {
    log.debug(LogConstant.START_METHOD, LogConstant.OP_PROXY_RECORD_FAILURE);
    final long elapsedNanos = System.nanoTime() - outcome.getStartNanos();
    if (outcome.isPermitAcquired()) {
      recordCircuitFailureIfPresent(outcome, deps, elapsedNanos);
    }
    if (Objects.nonNull(deps.getMetricsHelper())) {
      deps.getMetricsHelper()
          .recordFailure(outcome.getEntitySimpleName(), outcome.getMethodName(), elapsedNanos);
    }
    log.debug(LogConstant.FINISH_METHOD, LogConstant.OP_PROXY_RECORD_FAILURE);
  }

  /**
   * Records a circuit-breaker failure invocation when a declarative circuit-breaker helper is
   * present.
   *
   * @param outcome failure outcome carrying circuit breaker and cause
   * @param deps proxy runtime dependencies
   * @param elapsedNanos elapsed execution time in nanoseconds
   */
  public static void recordCircuitFailureIfPresent(
      final ProxyInvocationOutcomeDto outcome,
      final ProxyInvocationDependenciesHelper deps,
      final long elapsedNanos) {
    log.debug(LogConstant.START_METHOD, LogConstant.OP_PROXY_RECORD_CIRCUIT_FAILURE);
    try {
      if (Objects.isNull(deps.getCircuitBreakerHelper())) {
        return;
      }
      final CircuitBreaker circuitBreaker = outcome.getCircuitBreaker();
      deps.getCircuitBreakerHelper()
          .recordFailure(circuitBreaker, elapsedNanos, outcome.getFailureCause());
    } finally {
      log.debug(LogConstant.FINISH_METHOD, LogConstant.OP_PROXY_RECORD_CIRCUIT_FAILURE);
    }
  }

  /**
   * Records successful execution telemetry on circuit breaker and metrics helpers.
   *
   * @param outcome success outcome carrying circuit breaker and metadata
   * @param deps proxy runtime dependencies
   * @param elapsedNanos elapsed execution time in nanoseconds
   */
  public static void recordSuccessOutcome(
      final ProxyInvocationOutcomeDto outcome,
      final ProxyInvocationDependenciesHelper deps,
      final long elapsedNanos) {
    log.debug(LogConstant.START_METHOD, LogConstant.OP_PROXY_RECORD_SUCCESS);
    if (Objects.nonNull(deps.getCircuitBreakerHelper())) {
      deps.getCircuitBreakerHelper().recordSuccess(outcome.getCircuitBreaker(), elapsedNanos);
    }
    if (Objects.nonNull(deps.getMetricsHelper())) {
      deps.getMetricsHelper()
          .recordSuccess(outcome.getEntitySimpleName(), outcome.getMethodName(), elapsedNanos);
    }
    log.debug(LogConstant.FINISH_METHOD, LogConstant.OP_PROXY_RECORD_SUCCESS);
  }
}
