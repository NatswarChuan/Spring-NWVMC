package io.github.natswarchuan.core.proxy.util;

import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.common.constant.LogConstant;
import io.github.natswarchuan.core.proxy.dto.IdempotencyGuardTokenDto;
import io.github.natswarchuan.core.proxy.dto.ProxyGuardAcquireRequestDto;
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
 * @version 0.1.3
 * @since 2026-12-08
 */
@Slf4j
public final class ControllerProxyTelemetryUtil {

  private ControllerProxyTelemetryUtil() {
    throw new UnsupportedOperationException(CommonConstant.MSG_UTILITY_CLASS);
  }

  /**
   * Evaluates RBAC security, rate limiting, circuit breaker permission, idempotency lock, retry,
   * and datasource routing prior to proxy dispatch.
   *
   * <p>Circuit breaker permission is acquired before claiming idempotency so an {@code OPEN} breaker
   * fails fast without locking client idempotency keys.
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
    try {
      final long startNanos = System.nanoTime();
      ControllerProxyEscapeUtil.evaluateSecurityIfPresent(
          entityClass, request.getMethodName(), deps);
      ControllerProxyEscapeUtil.evaluateRateLimitIfPresent(
          request.getMethod(), request.getArgs(), deps);
      final CircuitBreaker circuitBreaker =
          ControllerProxyOutcomeUtil.resolveEffectiveCircuitBreaker(
              entityClass, request.getMethod(), deps);
      final Retry retry =
          ControllerProxyOutcomeUtil.resolveEffectiveRetry(entityClass, request.getMethod(), deps);
      ControllerProxyOutcomeUtil.acquireCircuitBreakerPermission(circuitBreaker, deps);
      return acquireIdempotencyAndBindDataSource(
          ProxyGuardAcquireRequestDto.builder()
              .entityClass(entityClass)
              .invocation(request)
              .circuitBreaker(circuitBreaker)
              .retry(retry)
              .startNanos(startNanos)
              .build(),
          deps);
    } finally {
      log.debug(LogConstant.FINISH_METHOD, LogConstant.OP_PREPARE_PROTECTED_GUARDS);
    }
  }

  /**
   * Acquires the idempotency lock and binds datasource context while rolling back acquired
   * idempotency tokens and circuit-breaker permits cleanly if either setup step throws.
   *
   * @param request guard acquisition parameters
   * @param deps proxy runtime dependencies
   * @return initialized {@link ProxyGuardContextDto}
   */
  public static ProxyGuardContextDto acquireIdempotencyAndBindDataSource(
      final ProxyGuardAcquireRequestDto request, final ProxyInvocationDependenciesHelper deps) {
    log.debug(LogConstant.START_METHOD, LogConstant.OP_ACQUIRE_IDEMPOTENCY_AND_DS);
    IdempotencyGuardTokenDto idempotencyToken = null;
    try {
      idempotencyToken =
          ControllerProxyOutcomeUtil.beginIdempotencyGuardToken(
              request.getEntityClass(), request.getInvocation().getMethod(), deps);
      ControllerProxyOutcomeUtil.bindDataSourceContext(request.getInvocation().getMethod(), deps);
      return ProxyGuardContextDto.builder()
          .entitySimpleName(request.getEntityClass().getSimpleName())
          .method(request.getInvocation().getMethod())
          .methodName(request.getInvocation().getMethodName())
          .idempotencyToken(idempotencyToken)
          .circuitBreaker(request.getCircuitBreaker())
          .permitAcquired(Objects.nonNull(request.getCircuitBreaker()))
          .retry(request.getRetry())
          .startNanos(request.getStartNanos())
          .build();
    } catch (final Throwable ex) {
      ControllerProxyOutcomeUtil.releaseIdempotency(idempotencyToken, deps);
      ControllerProxyOutcomeUtil.releaseCircuitBreakerPermissionIfAcquired(
          request.getCircuitBreaker());
      throw ex;
    } finally {
      log.debug(LogConstant.FINISH_METHOD, LogConstant.OP_ACQUIRE_IDEMPOTENCY_AND_DS);
    }
  }

  /**
   * Finalizes successful guarded dispatch by wrapping outcome transformations and telemetry.
   *
   * @param guards acquired guard context
   * @param rawResult raw service result
   * @param deps proxy runtime dependencies
   * @param <R> response payload type
   * @return transformed response payload
   */
  public static <R> R finalizeGuardSuccess(
      final ProxyGuardContextDto guards,
      final R rawResult,
      final ProxyInvocationDependenciesHelper deps) {
    log.debug(LogConstant.START_METHOD, LogConstant.OP_FINALIZE_GUARD_SUCCESS);
    try {
      return finalizeSuccessfulInvocation(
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
    } finally {
      log.debug(LogConstant.FINISH_METHOD, LogConstant.OP_FINALIZE_GUARD_SUCCESS);
    }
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
   * @param <R> transformed response payload type
   * @return post-processed response payload
   */
  @SuppressWarnings(CommonConstant.SUPPRESS_UNCHECKED)
  public static <R> R finalizeSuccessfulInvocation(
      final ProxyInvocationOutcomeDto outcome, final ProxyInvocationDependenciesHelper deps) {
    log.debug(LogConstant.START_METHOD, LogConstant.OP_PROXY_FINALIZE_SUCCESS);
    try {
      final R processedResult =
          (R)
              ControllerProxyOutcomeUtil.applyPostExecutionTransforms(
                  outcome.getMethod(), outcome.getRawResult(), deps);
      ControllerProxyOutcomeUtil.completeIdempotency(outcome.getIdempotencyToken(), deps);
      recordSuccessOutcome(outcome, deps, System.nanoTime() - outcome.getStartNanos());
      return processedResult;
    } finally {
      log.debug(LogConstant.FINISH_METHOD, LogConstant.OP_PROXY_FINALIZE_SUCCESS);
    }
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
