package io.github.natswarchuan.core.proxy.handler;

import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.common.constant.LogConstant;
import io.github.natswarchuan.common.constant.ProxyDispatchConstant;
import io.github.natswarchuan.common.util.DynamicResponseUtil;
import io.github.natswarchuan.core.annotation.BusinessAction;
import io.github.natswarchuan.core.proxy.helper.ProxyInvocationDependenciesHelper;
import io.github.natswarchuan.core.proxy.util.ControllerProxyObjectUtil;
import io.github.natswarchuan.core.proxy.util.ControllerProxySpecialRouteUtil;
import io.github.natswarchuan.exception.ProxyInvocationException;
import io.github.natswarchuan.module.datasource.context.DataSourceContextHolder;
import java.lang.reflect.InvocationHandler;
import java.lang.reflect.Method;
import java.util.Objects;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

/**
 * Dynamic {@link InvocationHandler} powering all proxy controller interfaces.
 *
 * <p>Dispatches incoming HTTP requests to specialized read/write dispatchers, enforces declarative
 * security, evaluates data masking, and provides realtime and AI integration.
 *
 * @param <E> entity type associated with this controller proxy
 * @author NatswarChuan
 * @version 0.0.1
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

  /**
   * Intercepts proxy controller method invocations and delegates to specialized subsystems.
   *
   * @param proxy proxy instance
   * @param method invoked method descriptor
   * @param args method invocation arguments
   * @return invocation response entity
   * @throws Throwable when underlying service raises an exception
   */
  @Override
  public Object invoke(final Object proxy, final Method method, final Object[] args)
      throws Throwable {
    final String methodName = method.getName();
    if (ControllerProxyObjectUtil.isObjectStandardMethod(methodName)) {
      return handleObjectStandardMethod(proxy, methodName, args);
    }
    if (method.isDefault()) {
      final Object defaultResult = InvocationHandler.invokeDefault(proxy, method, args);
      return deps.getCustomEndpointInvokerHelper().packageInvocationResult(defaultResult);
    }
    if (ControllerProxySpecialRouteUtil.isSpecialRouteMethod(method)) {
      return ControllerProxySpecialRouteUtil.tryDispatchSpecialRoute(
          entityClass, method, args, deps);
    }
    return invokeProtectedOperation(method, methodName, args);
  }

  /**
   * Executes security evaluation, resilience wrapping, datasource routing, masking, and metrics.
   *
   * @param method target method descriptor
   * @param methodName method name
   * @param args method arguments
   * @return packaged controller response
   * @throws Throwable when underlying invocation fails
   */
  public Object invokeProtectedOperation(
      final Method method, final String methodName, final Object[] args) throws Throwable {
    if (Objects.nonNull(deps.getRateLimitEvaluatorHelper())) {
      deps.getRateLimitEvaluatorHelper().evaluateRateLimit(controllerInterface, method);
    }
    final io.github.resilience4j.circuitbreaker.CircuitBreaker circuitBreaker =
        resolveEffectiveCircuitBreaker(method);
    ControllerProxySpecialRouteUtil.acquireCircuitBreakerPermission(circuitBreaker, deps);
    final io.github.resilience4j.retry.Retry retry = resolveEffectiveRetry(method);
    deps.getSecurityEvaluatorHelper().evaluateSecurity(entityClass, methodName);
    log.info(
        LogConstant.START_ENTITY_OPERATION,
        methodName,
        entityClass.getSimpleName(),
        controllerInterface.getSimpleName());
    final long startNanos = System.nanoTime();
    final String previousDataSourceKey = DataSourceContextHolder.getDataSourceKey();
    ControllerProxySpecialRouteUtil.bindDataSourceContext(method, deps);
    try {
      final Object result = executeWithRetryIfConfigured(retry, method, args);
      ControllerProxySpecialRouteUtil.applyDataMaskingToResult(result, deps);
      final Object cachedResult = applyHttpCache(method, result);
      recordSuccessOutcome(circuitBreaker, methodName, System.nanoTime() - startNanos);
      return cachedResult;
    } catch (final Throwable ex) {
      final long elapsed = System.nanoTime() - startNanos;
      recordFailureCircuitBreaker(circuitBreaker, elapsed, ex);
      recordFailureMetrics(methodName, elapsed);
      throw ex;
    } finally {
      ControllerProxySpecialRouteUtil.restoreDataSourceContext(previousDataSourceKey);
    }
  }

  /**
   * Records successful execution telemetry on circuit breaker and metrics helpers.
   *
   * @param circuitBreaker active circuit breaker or {@code null}
   * @param methodName invoked method name
   * @param elapsedNanos elapsed execution time in nanoseconds
   */
  public void recordSuccessOutcome(
      final io.github.resilience4j.circuitbreaker.CircuitBreaker circuitBreaker,
      final String methodName,
      final long elapsedNanos) {
    if (Objects.nonNull(deps.getCircuitBreakerHelper())) {
      deps.getCircuitBreakerHelper().recordSuccess(circuitBreaker, elapsedNanos);
    }
    if (Objects.nonNull(deps.getMetricsHelper())) {
      deps.getMetricsHelper().recordSuccess(entityClass.getSimpleName(), methodName, elapsedNanos);
    }
  }

  /**
   * Records failure outcome on active resilience circuit breaker if configured.
   *
   * @param circuitBreaker active circuit breaker or {@code null}
   * @param elapsedNanos elapsed execution time in nanoseconds
   * @param failure exception thrown during execution
   */
  public void recordFailureCircuitBreaker(
      final io.github.resilience4j.circuitbreaker.CircuitBreaker circuitBreaker,
      final long elapsedNanos,
      final Throwable failure) {
    if (Objects.nonNull(deps.getCircuitBreakerHelper())) {
      deps.getCircuitBreakerHelper().recordFailure(circuitBreaker, elapsedNanos, failure);
    }
  }

  /**
   * Records failed method telemetry metrics if metrics helper is configured.
   *
   * @param methodName invoked method name
   * @param elapsedNanos elapsed execution time in nanoseconds
   */
  public void recordFailureMetrics(final String methodName, final long elapsedNanos) {
    if (Objects.nonNull(deps.getMetricsHelper())) {
      deps.getMetricsHelper().recordFailure(entityClass.getSimpleName(), methodName, elapsedNanos);
    }
  }

  /**
   * Executes business action or delegates to read/write dispatchers.
   *
   * @param method target method descriptor
   * @param methodName method name
   * @param args method arguments
   * @return response object
   */
  public Object executeOperation(
      final Method method, final String methodName, final Object[] args) {
    if (method.isAnnotationPresent(BusinessAction.class)) {
      return DynamicResponseUtil.packageResponse(
          method, deps.getAnalyticsWorkflowService().executeBusinessAction(entityClass, method, args));
    }
    if (ControllerProxyObjectUtil.isReadMethod(methodName)) {
      final Object readResult =
          deps.getReadDispatcherHelper().dispatchRead(entityClass, methodName, args, deps);
      return DynamicResponseUtil.packageResponse(method, readResult);
    }
    final Object writeResult =
        deps.getWriteDispatcherHelper().dispatchWrite(entityClass, methodName, args, deps);
    return DynamicResponseUtil.packageResponse(method, writeResult);
  }

  /**
   * Handles standard Java Object methods for the proxy instance.
   *
   * @param <P> proxy type
   * @param <A> argument type
   * @param <R> return type
   * @param proxy proxy instance
   * @param methodName method name
   * @param args arguments
   * @return standard result
   */
  @SuppressWarnings(CommonConstant.SUPPRESS_UNCHECKED)
  public <P, A, R> R handleObjectStandardMethod(
      final P proxy, final String methodName, final A[] args) {
    if (Objects.equals(methodName, CommonConstant.METHOD_EQUALS)) {
      return (R) ControllerProxyObjectUtil.invokeProxyEquals(proxy, args);
    }
    final String label =
        controllerInterface.getSimpleName() + CommonConstant.HYPHEN_SEPARATOR + entityClass.getSimpleName();
    return (R) ControllerProxyObjectUtil.invokeStandardDescriptorMethod(proxy, label, methodName);
  }

  /**
   * Resolves circuit breaker instance from helper if present.
   *
   * @param method invoked method descriptor
   * @return circuit breaker instance or null
   */
  public io.github.resilience4j.circuitbreaker.CircuitBreaker resolveEffectiveCircuitBreaker(
      final Method method) {
    if (Objects.isNull(deps.getCircuitBreakerHelper())) {
      return null;
    }
    return deps.getCircuitBreakerHelper().resolveCircuitBreaker(controllerInterface, method, entityClass);
  }

  /**
   * Resolves retry instance from helper if present.
   *
   * @param method invoked method descriptor
   * @return retry instance or null
   */
  public io.github.resilience4j.retry.Retry resolveEffectiveRetry(final Method method) {
    if (Objects.isNull(deps.getRetryHelper())) {
      return null;
    }
    return deps.getRetryHelper().resolveRetry(controllerInterface, method, entityClass);
  }

  /**
   * Executes target operation wrapped with retry policy if configured.
   *
   * @param retry active retry instance
   * @param method invoked method descriptor
   * @param args method arguments
   * @return execution result
   * @throws Throwable when execution fails
   */
  public Object executeWithRetryIfConfigured(
      final io.github.resilience4j.retry.Retry retry, final Method method, final Object[] args)
      throws Throwable {
    final String methodName = method.getName();
    if (Objects.isNull(deps.getRetryHelper())) {
      return executeOperation(method, methodName, args);
    }
    if (Objects.isNull(retry)) {
      return executeOperation(method, methodName, args);
    }
    return deps.getRetryHelper().executeWithRetry(retry, () -> invokeForRetry(method, methodName, args));
  }

  /**
   * Executes single retry attempt converting checked throwables into {@link ProxyInvocationException}.
   *
   * @param method invoked method descriptor
   * @param methodName method name
   * @param args method arguments
   * @return operation result
   */
  public Object invokeForRetry(final Method method, final String methodName, final Object[] args) {
    try {
      return executeOperation(method, methodName, args);
    } catch (final RuntimeException ex) {
      throw ex;
    } catch (final Throwable t) {
      throw new ProxyInvocationException(methodName, String.valueOf(t.getMessage()));
    }
  }

  /**
   * Applies HTTP caching evaluation if helper is configured.
   *
   * @param method invoked method descriptor
   * @param result raw execution result
   * @return cached or enriched result
   */
  public Object applyHttpCache(final Method method, final Object result) {
    if (Objects.isNull(deps.getHttpCacheEvaluatorHelper())) {
      return result;
    }
    return deps.getHttpCacheEvaluatorHelper().applyHttpCacheIfConfigured(controllerInterface, method, result);
  }
}
