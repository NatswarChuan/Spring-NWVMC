package io.github.natswarchuan.core.proxy.handler;

import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.common.constant.LogConstant;
import io.github.natswarchuan.core.proxy.dto.IdempotencyGuardTokenDto;
import io.github.natswarchuan.core.proxy.helper.ProxyInvocationDependenciesHelper;
import io.github.natswarchuan.core.proxy.util.ControllerDtoContractUtil;
import io.github.natswarchuan.core.proxy.util.ControllerProxyEscapeUtil;
import io.github.natswarchuan.core.proxy.util.ControllerProxyObjectUtil;
import io.github.natswarchuan.core.proxy.util.ControllerProxyOutcomeUtil;
import io.github.natswarchuan.core.proxy.util.ControllerProxySpecialRouteUtil;
import io.github.natswarchuan.core.util.EscapeHatchResolutionUtil;
import io.github.natswarchuan.exception.ProxyInvocationException;
import io.github.natswarchuan.module.datasource.context.DataSourceContextHolder;
import io.github.resilience4j.circuitbreaker.CircuitBreaker;
import io.github.resilience4j.retry.Retry;
import java.lang.reflect.InvocationHandler;
import java.lang.reflect.Method;
import java.util.Objects;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

/**
 * Dynamic {@link InvocationHandler} powering all proxy controller interfaces.
 *
 * <p>Dispatches incoming HTTP requests across CRUD, {@code default} interface methods, {@code
 * @ServiceOverride}, {@code @CustomEndpoint}, {@code @CustomQuery}, AI, and SSE pipelines under a
 * unified security, rate-limit, idempotency, circuit-breaker, datasource, masking, and metrics
 * execution envelope.
 *
 * @param <E> entity type associated with this controller proxy
 * @author NatswarChuan
 * @version 0.1.1
 * @since 2026-11-06
 */
@Slf4j
@RequiredArgsConstructor
public class ControllerProxyInvocationHandler<E> implements InvocationHandler {

  private final Class<?> controllerInterface;
  private final Class<E> entityClass;
  private final ProxyInvocationDependenciesHelper deps;

  /**
   * Returns the underlying managed entity class.
   *
   * @return entity class
   */
  public Class<E> getEntityClass() {
    return entityClass;
  }

  /** {@inheritDoc} */
  @Override
  public Object invoke(final Object proxy, final Method method, final Object[] args)
      throws Throwable {
    final String methodName = method.getName();
    if (ControllerProxyObjectUtil.isObjectStandardMethod(methodName)) {
      return handleObjectStandardMethod(proxy, methodName, args);
    }
    return invokeProtectedOperation(proxy, method, methodName, args);
  }

  /**
   * Executes protected proxy dispatch without a proxy target instance (legacy/unit test entry).
   *
   * @param method invoked method descriptor
   * @param methodName method name
   * @param args invocation arguments
   * @return execution response
   * @throws Throwable when execution fails
   */
  public Object invokeProtectedOperation(
      final Method method, final String methodName, final Object[] args) throws Throwable {
    return invokeProtectedOperation(null, method, methodName, args);
  }

  /**
   * Executes unified security, rate-limiting, idempotency, circuit-breaker, datasource routing,
   * masking, DTO projection, HTTP caching, and metrics around all proxy endpoints.
   *
   * @param proxy active dynamic proxy instance (nullable)
   * @param method invoked method descriptor
   * @param methodName invoked method name
   * @param args invocation arguments
   * @return processed response
   * @throws Throwable propagated execution error
   */
  public Object invokeProtectedOperation(
      final Object proxy, final Method method, final String methodName, final Object[] args)
      throws Throwable {
    ControllerDtoContractUtil.bindControllerInterface(controllerInterface);
    ControllerDtoContractUtil.bindInvokedMethod(method);
    ControllerProxyObjectUtil.bindInvocationArgs(args);
    final String previousDataSourceKey = DataSourceContextHolder.peekDataSourceKey();
    IdempotencyGuardTokenDto idempotencyToken = null;
    CircuitBreaker circuitBreaker = null;
    boolean circuitPermitAcquired = false;
    final long startNanos = System.nanoTime();
    try {
      ControllerProxyEscapeUtil.evaluateSecurityIfPresent(entityClass, methodName, deps);
      ControllerProxyEscapeUtil.evaluateRateLimitIfPresent(method, args, deps);
      idempotencyToken =
          ControllerProxyOutcomeUtil.beginIdempotencyGuardToken(entityClass, method, deps);
      circuitBreaker =
          ControllerProxyOutcomeUtil.resolveEffectiveCircuitBreaker(entityClass, method, deps);
      ControllerProxyOutcomeUtil.acquireCircuitBreakerPermission(circuitBreaker, deps);
      circuitPermitAcquired = Objects.nonNull(circuitBreaker);
      final Retry retry =
          ControllerProxyOutcomeUtil.resolveEffectiveRetry(entityClass, method, deps);
      log.debug(
          LogConstant.START_ENTITY_OPERATION,
          methodName,
          entityClass.getSimpleName(),
          controllerInterface);
      ControllerProxyOutcomeUtil.bindDataSourceContext(method, deps);
      final Object result = executeWithRetryIfConfigured(proxy, retry, method, args);
      return finalizeSuccessfulInvocation(
          method, idempotencyToken, circuitBreaker, result, startNanos);
    } catch (final Throwable ex) {
      ControllerProxyOutcomeUtil.releaseIdempotency(idempotencyToken, deps);
      recordFailureOutcome(
          circuitBreaker, circuitPermitAcquired, methodName, System.nanoTime() - startNanos, ex);
      throw ex;
    } finally {
      ControllerProxyObjectUtil.clearInvocationArgs();
      ControllerDtoContractUtil.clearInvokedMethod();
      ControllerDtoContractUtil.clearControllerInterface();
      ControllerProxyOutcomeUtil.restoreDataSourceContext(previousDataSourceKey);
    }
  }

  /**
   * Applies response masking, DTO projection, HTTP caching, idempotency completion, and telemetry
   * after target invocation completes cleanly.
   */
  public Object finalizeSuccessfulInvocation(
      final Method method,
      final IdempotencyGuardTokenDto idempotencyToken,
      final CircuitBreaker circuitBreaker,
      final Object rawResult,
      final long startNanos) {
    final Object processedResult =
        ControllerProxyOutcomeUtil.applyPostExecutionTransforms(method, rawResult, deps);
    ControllerProxyOutcomeUtil.completeIdempotency(idempotencyToken, deps);
    recordSuccessOutcome(circuitBreaker, method.getName(), System.nanoTime() - startNanos);
    return processedResult;
  }

  /**
   * Records failure metrics and circuit-breaker error signal only when permission was acquired.
   */
  public void recordFailureOutcome(
      final CircuitBreaker circuitBreaker,
      final boolean permitAcquired,
      final String methodName,
      final long elapsedNanos,
      final Throwable ex) {
    if (permitAcquired) {
      recordCircuitFailureIfPresent(circuitBreaker, elapsedNanos, ex);
    }
    if (Objects.nonNull(deps.getMetricsHelper())) {
      deps.getMetricsHelper().recordFailure(entityClass.getSimpleName(), methodName, elapsedNanos);
    }
  }

  /**
   * Records a circuit-breaker failure invocation when a declarative circuit-breaker helper is
   * present.
   *
   * @param circuitBreaker the active circuit breaker instance
   * @param elapsedNanos elapsed execution time in nanoseconds
   * @param ex the failure cause
   */
  public void recordCircuitFailureIfPresent(
      final CircuitBreaker circuitBreaker, final long elapsedNanos, final Throwable ex) {
    if (Objects.isNull(deps.getCircuitBreakerHelper())) {
      return;
    }
    deps.getCircuitBreakerHelper().recordFailure(circuitBreaker, elapsedNanos, ex);
  }

  /**
   * Records successful execution telemetry on circuit breaker and metrics helpers.
   *
   * @param circuitBreaker active circuit breaker or {@code null}
   * @param methodName invoked method name
   * @param elapsedNanos elapsed execution time in nanoseconds
   */
  public void recordSuccessOutcome(
      final CircuitBreaker circuitBreaker, final String methodName, final long elapsedNanos) {
    if (Objects.nonNull(deps.getCircuitBreakerHelper())) {
      deps.getCircuitBreakerHelper().recordSuccess(circuitBreaker, elapsedNanos);
    }
    if (Objects.nonNull(deps.getMetricsHelper())) {
      deps.getMetricsHelper().recordSuccess(entityClass.getSimpleName(), methodName, elapsedNanos);
    }
  }

  /**
   * Dispatches standard operations without a proxy reference (legacy unit test compatibility).
   *
   * @param method target method descriptor
   * @param methodName method name
   * @param args method arguments
   * @return response object
   * @throws Throwable when execution fails
   */
  public Object executeOperation(
      final Method method, final String methodName, final Object[] args) throws Throwable {
    return executeOperation(null, method, methodName, args);
  }

  /**
   * Dispatches Escape Hatch overrides, special routes, business actions, or standard CRUD pipelines.
   *
   * @param proxy dynamic proxy instance (nullable)
   * @param method target method descriptor
   * @param methodName method name
   * @param args method arguments
   * @return response object
   * @throws Throwable when override bean or service execution fails
   */
  public Object executeOperation(
      final Object proxy, final Method method, final String methodName, final Object[] args)
      throws Throwable {
    final Method defaultOverride =
        EscapeHatchResolutionUtil.resolveEffectiveDefaultMethod(controllerInterface, method);
    if (Objects.nonNull(defaultOverride)) {
      return ControllerProxyEscapeUtil.dispatchDefaultOverride(proxy, defaultOverride, args, deps);
    }
    if (EscapeHatchResolutionUtil.shouldRouteAsSpecialRoute(controllerInterface, method)) {
      return ControllerProxySpecialRouteUtil.tryDispatchSpecialRoute(
          entityClass, method, args, deps);
    }
    if (Objects.nonNull(
        EscapeHatchResolutionUtil.resolveActiveServiceOverride(controllerInterface, method))) {
      return ControllerProxyEscapeUtil.dispatchServiceOverride(method, args, deps);
    }
    return ControllerProxyEscapeUtil.dispatchBusinessOrCrud(entityClass, method, deps);
  }

  /** Handles standard Java {@link Object} methods for the proxy instance. */
  @SuppressWarnings(CommonConstant.SUPPRESS_UNCHECKED)
  public <P, A, R> R handleObjectStandardMethod(
      final P proxy, final String methodName, final A[] args) {
    if (Objects.equals(methodName, CommonConstant.METHOD_EQUALS)) {
      return ControllerProxyEscapeUtil.handleObjectEquals(proxy, args);
    }
    final String label =
        ControllerProxyEscapeUtil.buildProxyLabel(controllerInterface, entityClass);
    return (R) ControllerProxyObjectUtil.invokeStandardDescriptorMethod(proxy, label, methodName);
  }

  /** Executes target operation wrapped with retry policy when configured. */
  public Object executeWithRetryIfConfigured(
      final Object proxy, final Retry retry, final Method method, final Object[] args)
      throws Throwable {
    final String methodName = method.getName();
    if (Objects.isNull(deps.getRetryHelper())) {
      return executeOperation(proxy, method, methodName, args);
    }
    if (Objects.isNull(retry)) {
      return executeOperation(proxy, method, methodName, args);
    }
    return deps.getRetryHelper()
        .executeWithRetry(retry, () -> invokeForRetry(proxy, method, methodName, args));
  }

  /** Executes a single retry attempt wrapping checked exceptions while preserving root cause. */
  public Object invokeForRetry(
      final Object proxy, final Method method, final String methodName, final Object[] args) {
    try {
      return executeOperation(proxy, method, methodName, args);
    } catch (final RuntimeException ex) {
      throw ex;
    } catch (final Throwable t) {
      throw new ProxyInvocationException(methodName, t);
    }
  }
}
