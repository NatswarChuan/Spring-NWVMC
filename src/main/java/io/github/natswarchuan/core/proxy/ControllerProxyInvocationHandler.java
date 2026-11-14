package io.github.natswarchuan.core.proxy;

import io.github.natswarchuan.common.constant.AiConstant;
import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.common.constant.LogConstant;
import io.github.natswarchuan.common.constant.PolicyConstant;
import io.github.natswarchuan.common.response.ApiResponse;
import io.github.natswarchuan.common.util.DynamicResponseHelper;
import io.github.natswarchuan.common.util.PureJavaBeanAccessorHelper;
import io.github.natswarchuan.module.datasource.routing.DataSourceContextHolder;
import io.github.natswarchuan.common.dto.AiQueryRequestDto;
import io.github.natswarchuan.core.annotation.BusinessAction;
import io.github.natswarchuan.core.annotation.CustomQuery;
import java.lang.reflect.InvocationHandler;
import java.lang.reflect.Method;
import java.util.Objects;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

/**
 * Dynamic {@link InvocationHandler} powering all proxy controller interfaces.
 *
 * <p>Dispatches incoming HTTP requests to specialized read/write dispatchers, enforces
 * declarative security, evaluates data masking, and provides realtime and AI integration.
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
  public Object invoke(final Object proxy, final Method method, final Object[] args) throws Throwable {
    final String methodName = method.getName();
    if (isObjectStandardMethod(methodName)) {
      return handleObjectStandardMethod(proxy, methodName, args);
    }
    if (method.isDefault()) {
      final Object defaultResult = InvocationHandler.invokeDefault(proxy, method, args);
      return deps.getCustomEndpointInvokerHelper().packageInvocationResult(defaultResult);
    }
    if (Objects.equals(methodName, AiConstant.METHOD_STREAM_EVENTS)) {
      return deps.getSseEmitterRegistryHelper().createEmitter(entityClass.getSimpleName());
    }
    if (Objects.equals(methodName, AiConstant.METHOD_GET_AI_CONTEXT)) {
      return DynamicResponseHelper.packageResponse(method, deps.getAiMetadataProviderHelper().generateSystemContextPrompt(entityClass));
    }
    if (Objects.equals(methodName, "getAiContext")) {
      return DynamicResponseHelper.packageResponse(method, deps.getAiMetadataProviderHelper().generateSystemContextPrompt(entityClass));
    }
    if (Objects.equals(methodName, AiConstant.METHOD_AI_QUERY)) {
      return handleAiNaturalLanguageQuery(args);
    }
    if (Objects.equals(methodName, "queryAi")) {
      return handleAiNaturalLanguageQuery(args);
    }
    if (Objects.equals(methodName, PolicyConstant.METHOD_GET_POLICY_SUMMARY)) {
      return DynamicResponseHelper.packageResponse(method, deps.getHumanPolicyRegistryHelper().getPolicySummary(entityClass));
    }
    if (method.isAnnotationPresent(CustomQuery.class)) {
      final Object customResult = deps.getCustomSqlExecutionHelper().executeCustomQuery(method, args);
      return DynamicResponseHelper.packageResponse(method, customResult);
    }
    if (method.isAnnotationPresent(io.github.natswarchuan.core.annotation.CustomEndpoint.class)) {
      return deps.getCustomEndpointInvokerHelper().invokeCustomEndpoint(method, args);
    }

    if (Objects.nonNull(deps.getRateLimitEvaluatorHelper())) {
      deps.getRateLimitEvaluatorHelper().evaluateRateLimit(controllerInterface, method);
    }

    final io.github.resilience4j.circuitbreaker.CircuitBreaker circuitBreaker =
        resolveEffectiveCircuitBreaker(method);
    acquireCircuitBreakerPermission(circuitBreaker);

    final io.github.resilience4j.retry.Retry retry = resolveEffectiveRetry(method);

    deps.getSecurityEvaluatorHelper().evaluateSecurity(entityClass, methodName);
    log.info(LogConstant.START_ENTITY_OPERATION, methodName, entityClass.getSimpleName(), controllerInterface.getSimpleName());
    final long startNanos = System.nanoTime();
    final String previousDataSourceKey = DataSourceContextHolder.getDataSourceKey();
    bindDataSourceContext(method, methodName);
    try {
      final Object result = executeWithRetryIfConfigured(retry, method, methodName, args);
      applyDataMaskingToResult(result);
      final Object cachedResult = applyHttpCache(method, result);
      final long elapsedNanos = System.nanoTime() - startNanos;
      if (Objects.nonNull(deps.getCircuitBreakerHelper())) {
        deps.getCircuitBreakerHelper().recordSuccess(circuitBreaker, elapsedNanos);
      }
      if (Objects.nonNull(deps.getMetricsHelper())) {
        deps.getMetricsHelper().recordSuccess(entityClass.getSimpleName(), methodName, elapsedNanos);
      }
      return cachedResult;
    } catch (final Throwable ex) {
      final long elapsedNanos = System.nanoTime() - startNanos;
      if (Objects.nonNull(deps.getCircuitBreakerHelper())) {
        deps.getCircuitBreakerHelper().recordFailure(circuitBreaker, elapsedNanos, ex);
      }
      if (Objects.nonNull(deps.getMetricsHelper())) {
        deps.getMetricsHelper().recordFailure(entityClass.getSimpleName(), methodName, elapsedNanos);
      }
      throw ex;
    } finally {
      restoreDataSourceContext(previousDataSourceKey);
    }
  }

  /**
   * Binds datasource routing key into thread-local context based on target method metadata.
   *
   * @param method target method descriptor
   * @param methodName method name
   */
  public void bindDataSourceContext(final Method method, final String methodName) {
    if (Objects.nonNull(deps.getDataSourceRoutingResolverHelper())) {
      final boolean isRead = isReadMethod(methodName);
      final String targetKey = deps.getDataSourceRoutingResolverHelper().resolveTargetDataSource(method, isRead);
      DataSourceContextHolder.setDataSourceKey(targetKey);
    }
  }

  /**
   * Restores previous datasource routing key into thread-local context.
   *
   * @param previousKey previous routing key
   */
  public void restoreDataSourceContext(final String previousKey) {
    if (Objects.nonNull(previousKey)) {
      DataSourceContextHolder.setDataSourceKey(previousKey);
      return;
    }
    DataSourceContextHolder.clear();
  }

  /**
   * Executes business action or delegates to read/write dispatchers.
   *
   * @param method target method descriptor
   * @param methodName method name
   * @param args method arguments
   * @return response object
   */
  public Object executeOperation(final Method method, final String methodName, final Object[] args) {
    if (method.isAnnotationPresent(BusinessAction.class)) {
      return DynamicResponseHelper.packageResponse(method, deps.getCrudService().executeBusinessAction(entityClass, method, args));
    }
    if (isReadMethod(methodName)) {
      final Object readResult = deps.getReadDispatcherHelper().dispatchRead(entityClass, methodName, args, deps);
      return DynamicResponseHelper.packageResponse(method, readResult);
    }
    final Object writeResult = deps.getWriteDispatcherHelper().dispatchWrite(entityClass, methodName, args, deps);
    return DynamicResponseHelper.packageResponse(method, writeResult);
  }

  /**
   * Handles natural language AI query execution.
   *
   * @param args method arguments
   * @return {@link ResponseEntity} wrapping query result
   */
  public Object handleAiNaturalLanguageQuery(final Object[] args) {
    final AiQueryRequestDto requestDto = (AiQueryRequestDto) args[CommonConstant.ZERO];
    final Object result = deps.getAiNaturalLanguageQueryParserHelper().executeNaturalLanguageQuery(entityClass, requestDto);
    return DynamicResponseHelper.packageResponse(null, result);
  }

  /**
   * Inspects response entity and applies declarative field-level masking if payload is an {@link ApiResponse}.
   *
   * @param result invocation result
   */
  public void applyDataMaskingToResult(final Object result) {
        if (result instanceof ApiResponse<?> apiResponse) {
      deps.getFieldSecurityMaskingHelper().applyMasking(apiResponse.getData());
    } else {
      final Object body = PureJavaBeanAccessorHelper.getPropertyValue(result, "body");
      if (body instanceof ApiResponse<?> apiResponse) {
        deps.getFieldSecurityMaskingHelper().applyMasking(apiResponse.getData());
      }
    }
  }

  /**
   * Checks whether the method belongs to read-only query family.
   *
   * @param methodName method name
   * @return {@code true} if read method
   */
  public boolean isReadMethod(final String methodName) {
    if (Objects.equals(methodName, CommonConstant.METHOD_GET_PAGE)) {
      return true;
    }
    if (Objects.equals(methodName, CommonConstant.METHOD_GET_KEYSET_PAGE)) {
      return true;
    }
    if (Objects.equals(methodName, CommonConstant.METHOD_GET_ALL)) {
      return true;
    }
    if (Objects.equals(methodName, CommonConstant.METHOD_COUNT)) {
      return true;
    }
    if (Objects.equals(methodName, CommonConstant.METHOD_EXISTS)) {
      return true;
    }
    if (Objects.equals(methodName, CommonConstant.METHOD_AGGREGATE)) {
      return true;
    }
    if (Objects.equals(methodName, CommonConstant.METHOD_GET_DISTINCT)) {
      return true;
    }
    if (Objects.equals(methodName, CommonConstant.METHOD_GET_TOP)) {
      return true;
    }
    if (Objects.equals(methodName, CommonConstant.METHOD_GROUP_BY_ANALYTICS)) {
      return true;
    }
    if (Objects.equals(methodName, CommonConstant.METHOD_EXPORT_CSV)) {
      return true;
    }
    if (Objects.equals(methodName, CommonConstant.METHOD_EXPORT_JSONL)) {
      return true;
    }
    if (Objects.equals(methodName, CommonConstant.METHOD_GET_METADATA)) {
      return true;
    }
    if (Objects.equals(methodName, CommonConstant.METHOD_GET_SCHEMA_TYPESCRIPT)) {
      return true;
    }
    if (Objects.equals(methodName, CommonConstant.METHOD_GET_SCHEMA_JSON)) {
      return true;
    }
    if (Objects.equals(methodName, CommonConstant.METHOD_GET_ENTITY_HEALTH)) {
      return true;
    }
    if (Objects.equals(methodName, CommonConstant.METHOD_COMPARE_ENTITY_DIFF)) {
      return true;
    }
    if (Objects.equals(methodName, CommonConstant.METHOD_NAVIGATE_SUB_RESOURCES)) {
      return true;
    }
    return Objects.equals(methodName, CommonConstant.METHOD_GET_BY_ID);
  }

  /**
   * Checks whether method is a standard Java Object method.
   *
   * @param methodName method name
   * @return {@code true} if toString, hashCode, or equals
   */
  public boolean isObjectStandardMethod(final String methodName) {
    if (Objects.equals(methodName, CommonConstant.METHOD_TO_STRING)) {
      return true;
    }
    if (Objects.equals(methodName, CommonConstant.METHOD_HASH_CODE)) {
      return true;
    }
    return Objects.equals(methodName, CommonConstant.METHOD_EQUALS);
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
  public <P, A, R> R handleObjectStandardMethod(final P proxy, final String methodName, final A[] args) {
    if (Objects.equals(methodName, CommonConstant.METHOD_TO_STRING)) {
      return (R) (controllerInterface.getSimpleName() + CommonConstant.HYPHEN_SEPARATOR + entityClass.getSimpleName());
    }
    if (Objects.equals(methodName, CommonConstant.METHOD_HASH_CODE)) {
      return (R) Integer.valueOf(System.identityHashCode(proxy));
    }
    if (Objects.isNull(args)) {
      return (R) Boolean.FALSE;
    }
    return (R) Boolean.valueOf(proxy == args[CommonConstant.ZERO]);
  }

  /**
   * Resolves circuit breaker instance from helper if present.
   *
   * @param method invoked method descriptor
   * @return circuit breaker instance or null
   */
  public io.github.resilience4j.circuitbreaker.CircuitBreaker resolveEffectiveCircuitBreaker(final Method method) {
    if (Objects.isNull(deps.getCircuitBreakerHelper())) {
      return null;
    }
    return deps.getCircuitBreakerHelper().resolveCircuitBreaker(controllerInterface, method, entityClass);
  }

  /**
   * Acquires execution permission from target circuit breaker.
   *
   * @param circuitBreaker target circuit breaker
   */
  public void acquireCircuitBreakerPermission(final io.github.resilience4j.circuitbreaker.CircuitBreaker circuitBreaker) {
    if (Objects.isNull(deps.getCircuitBreakerHelper())) {
      return;
    }
    if (Objects.isNull(circuitBreaker)) {
      return;
    }
    deps.getCircuitBreakerHelper().acquirePermission(circuitBreaker);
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
   * @param methodName method name
   * @param args method arguments
   * @return execution result
   * @throws Throwable when execution fails
   */
  public Object executeWithRetryIfConfigured(
      final io.github.resilience4j.retry.Retry retry,
      final Method method,
      final String methodName,
      final Object[] args
  ) throws Throwable {
    if (Objects.isNull(deps.getRetryHelper())) {
      return executeOperation(method, methodName, args);
    }
    if (Objects.isNull(retry)) {
      return executeOperation(method, methodName, args);
    }
    return deps.getRetryHelper().executeWithRetry(
        retry,
        () -> {
          try {
            return executeOperation(method, methodName, args);
          } catch (final RuntimeException ex) {
            throw ex;
          } catch (final Throwable t) {
            throw new RuntimeException(t);
          }
        }
    );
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
