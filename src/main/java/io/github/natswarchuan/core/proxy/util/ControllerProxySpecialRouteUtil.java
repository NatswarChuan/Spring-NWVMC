package io.github.natswarchuan.core.proxy.util;

import io.github.natswarchuan.common.constant.AiConstant;
import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.common.constant.PolicyConstant;
import io.github.natswarchuan.common.dto.AiQueryRequestDto;
import io.github.natswarchuan.common.response.ApiResponse;
import io.github.natswarchuan.common.util.DynamicResponseUtil;
import io.github.natswarchuan.common.util.PureJavaBeanAccessorUtil;
import io.github.natswarchuan.core.annotation.CustomEndpoint;
import io.github.natswarchuan.core.annotation.CustomQuery;
import io.github.natswarchuan.core.proxy.handler.ControllerProxyInvocationHandler;
import io.github.natswarchuan.core.proxy.helper.ProxyInvocationDependenciesHelper;
import io.github.natswarchuan.module.datasource.context.DataSourceContextHolder;
import java.lang.reflect.Method;
import java.util.Objects;

/**
 * Pure Java stateless utility supporting special endpoint routing, field masking, datasource
 * context restoration, and telemetry recording for {@link ControllerProxyInvocationHandler}.
 *
 * @author NatswarChuan
 * @version 0.0.1
 * @since 2026-11-15
 */
public final class ControllerProxySpecialRouteUtil {

  private ControllerProxySpecialRouteUtil() {
    throw new UnsupportedOperationException(CommonConstant.MSG_UTILITY_CLASS);
  }

  /**
   * Attempts to dispatch specialized proxy routes (SSE stream, AI context/query, policy summary,
   * custom SQL, and custom endpoint methods).
   *
   * @param entityClass target entity class
   * @param method invoked method descriptor
   * @param args invocation arguments
   * @param deps bundled runtime dependencies
   * @return invocation response object or {@code null} when standard CRUD dispatch applies
   */
  public static Object tryDispatchSpecialRoute(
      final Class<?> entityClass,
      final Method method,
      final Object[] args,
      final ProxyInvocationDependenciesHelper deps) {
    final String methodName = method.getName();
    if (Objects.equals(methodName, AiConstant.METHOD_STREAM_EVENTS)) {
      return deps.getSseEmitterRegistryHelper().createEmitter(entityClass.getSimpleName());
    }
    if (Objects.equals(methodName, AiConstant.METHOD_GET_AI_CONTEXT)) {
      return packageAiContext(entityClass, method, deps);
    }
    if (Objects.equals(methodName, CommonConstant.STR_GET_AI_CONTEXT)) {
      return packageAiContext(entityClass, method, deps);
    }
    if (Objects.equals(methodName, AiConstant.METHOD_AI_QUERY)) {
      return executeAiQuery(entityClass, args, deps);
    }
    if (Objects.equals(methodName, CommonConstant.STR_QUERY_AI)) {
      return executeAiQuery(entityClass, args, deps);
    }
    return tryDispatchPolicyAndCustomRoute(entityClass, method, args, deps);
  }

  /**
   * Attempts to dispatch policy summary, {@link CustomQuery}, and {@link CustomEndpoint} routes.
   *
   * @param entityClass target entity class
   * @param method invoked method descriptor
   * @param args invocation arguments
   * @param deps bundled runtime dependencies
   * @return response object or {@code null} when unhandled
   */
  public static Object tryDispatchPolicyAndCustomRoute(
      final Class<?> entityClass,
      final Method method,
      final Object[] args,
      final ProxyInvocationDependenciesHelper deps) {
    if (Objects.equals(method.getName(), PolicyConstant.METHOD_GET_POLICY_SUMMARY)) {
      return DynamicResponseUtil.packageResponse(
          method, deps.getHumanPolicyRegistryHelper().getPolicySummary(entityClass));
    }
    if (method.isAnnotationPresent(CustomQuery.class)) {
      final Object customResult =
          deps.getCustomSqlExecutionHelper().executeCustomQuery(method, args);
      return DynamicResponseUtil.packageResponse(method, customResult);
    }
    if (method.isAnnotationPresent(CustomEndpoint.class)) {
      return deps.getCustomEndpointInvokerHelper().invokeCustomEndpoint(method, args);
    }
    return null;
  }

  /**
   * Builds packaged AI system context prompt response.
   *
   * @param entityClass target entity class
   * @param method invoked method descriptor
   * @param deps bundled runtime dependencies
   * @return wrapped AI context response
   */
  public static Object packageAiContext(
      final Class<?> entityClass, final Method method, final ProxyInvocationDependenciesHelper deps) {
    return DynamicResponseUtil.packageResponse(
        method, deps.getAiMetadataProviderHelper().generateSystemContextPrompt(entityClass));
  }

  /**
   * Executes natural language AI query against entity data.
   *
   * @param entityClass target entity class
   * @param args method arguments
   * @param deps bundled runtime dependencies
   * @return wrapped AI query response
   */
  public static Object executeAiQuery(
      final Class<?> entityClass, final Object[] args, final ProxyInvocationDependenciesHelper deps) {
    final AiQueryRequestDto requestDto = (AiQueryRequestDto) args[CommonConstant.ZERO];
    final Object result =
        deps.getAiNaturalLanguageQueryParserHelper()
            .executeNaturalLanguageQuery(entityClass, requestDto);
    return DynamicResponseUtil.packageResponse(null, result);
  }

  /**
   * Checks whether a specialized proxy route exists beyond standard CRUD dispatch.
   *
   * @param method invoked method descriptor
   * @return {@code true} if handled by {@link #tryDispatchSpecialRoute}
   */
  public static boolean isSpecialRouteMethod(final Method method) {
    final String name = method.getName();
    if (Objects.equals(name, AiConstant.METHOD_STREAM_EVENTS)) {
      return true;
    }
    if (Objects.equals(name, AiConstant.METHOD_GET_AI_CONTEXT)) {
      return true;
    }
    if (Objects.equals(name, CommonConstant.STR_GET_AI_CONTEXT)) {
      return true;
    }
    if (Objects.equals(name, AiConstant.METHOD_AI_QUERY)) {
      return true;
    }
    if (Objects.equals(name, CommonConstant.STR_QUERY_AI)) {
      return true;
    }
    if (Objects.equals(name, PolicyConstant.METHOD_GET_POLICY_SUMMARY)) {
      return true;
    }
    if (method.isAnnotationPresent(CustomQuery.class)) {
      return true;
    }
    return method.isAnnotationPresent(CustomEndpoint.class);
  }

  /**
   * Restores previous datasource routing key into thread-local context.
   *
   * @param previousKey previous routing key
   */
  public static void restoreDataSourceContext(final String previousKey) {
    if (Objects.nonNull(previousKey)) {
      DataSourceContextHolder.setDataSourceKey(previousKey);
      return;
    }
    DataSourceContextHolder.clear();
  }

  /**
   * Inspects response entity and applies declarative field-level masking if payload is an {@link
   * ApiResponse}.
   *
   * @param result invocation result
   * @param deps bundled runtime dependencies
   */
  public static void applyDataMaskingToResult(
      final Object result, final ProxyInvocationDependenciesHelper deps) {
    if (Objects.isNull(result)) {
      return;
    }
    if (Objects.isNull(deps)) {
      return;
    }
    if (Objects.isNull(deps.getFieldSecurityMaskingHelper())) {
      return;
    }
    if (result instanceof ApiResponse<?> apiResponse) {
      deps.getFieldSecurityMaskingHelper().applyMasking(apiResponse.getData());
      return;
    }
    final Object body = PureJavaBeanAccessorUtil.getPropertyValue(result, CommonConstant.STR_BODY);
    if (body instanceof ApiResponse<?> apiResponse) {
      deps.getFieldSecurityMaskingHelper().applyMasking(apiResponse.getData());
    }
  }

  /**
   * Binds datasource routing key into thread-local context based on target method metadata.
   *
   * @param method target method descriptor
   * @param deps bundled runtime dependencies
   */
  public static void bindDataSourceContext(
      final Method method, final ProxyInvocationDependenciesHelper deps) {
    if (Objects.nonNull(deps.getDataSourceRoutingResolverHelper())) {
      final boolean isRead = ControllerProxyObjectUtil.isReadMethod(method.getName());
      final String targetKey =
          deps.getDataSourceRoutingResolverHelper().resolveTargetDataSource(method, isRead);
      DataSourceContextHolder.setDataSourceKey(targetKey);
    }
  }

  /**
   * Acquires execution permission from an active resilience circuit breaker if configured.
   *
   * @param circuitBreaker target circuit breaker instance
   * @param deps bundled runtime dependencies
   */
  public static void acquireCircuitBreakerPermission(
      final io.github.resilience4j.circuitbreaker.CircuitBreaker circuitBreaker,
      final ProxyInvocationDependenciesHelper deps) {
    if (Objects.isNull(deps.getCircuitBreakerHelper())) {
      return;
    }
    if (Objects.isNull(circuitBreaker)) {
      return;
    }
    deps.getCircuitBreakerHelper().acquirePermission(circuitBreaker);
  }

  /**
   * Marks an active dynamic proxy idempotency token completed so duplicates are deduplicated.
   *
   * @param idempotencyKey acquired token (nullable)
   * @param deps bundled runtime dependencies
   */
  public static void completeIdempotency(
      final String idempotencyKey, final ProxyInvocationDependenciesHelper deps) {
    if (Objects.isNull(idempotencyKey)) {
      return;
    }
    if (Objects.isNull(deps.getProxyIdempotencyGuardHelper())) {
      return;
    }
    deps.getProxyIdempotencyGuardHelper().completeSafely(idempotencyKey);
  }

  /**
   * Releases an in-flight dynamic proxy idempotency token on execution failure.
   *
   * @param idempotencyKey acquired token (nullable)
   * @param deps bundled runtime dependencies
   */
  public static void releaseIdempotency(
      final String idempotencyKey, final ProxyInvocationDependenciesHelper deps) {
    if (Objects.isNull(idempotencyKey)) {
      return;
    }
    if (Objects.isNull(deps.getProxyIdempotencyGuardHelper())) {
      return;
    }
    deps.getProxyIdempotencyGuardHelper().releaseSafely(idempotencyKey);
  }
}
