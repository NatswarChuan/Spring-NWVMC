package io.github.natswarchuan.core.proxy.util;

import io.github.natswarchuan.common.constant.AiConstant;
import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.common.constant.PolicyConstant;
import io.github.natswarchuan.common.dto.AiQueryRequestDto;
import io.github.natswarchuan.common.response.ApiResponse;
import io.github.natswarchuan.common.util.DynamicResponseUtil;
import io.github.natswarchuan.core.annotation.CustomEndpoint;
import io.github.natswarchuan.core.annotation.CustomQuery;
import io.github.natswarchuan.core.proxy.dto.ProxyRouteDispatchContextDto;
import io.github.natswarchuan.core.proxy.helper.ProxyInvocationDependenciesHelper;
import io.github.natswarchuan.exception.InvalidParameterException;
import java.lang.reflect.Method;
import java.util.Objects;

/**
 * Pure Java stateless utility supporting special endpoint routing, field masking, datasource
 * context restoration, and telemetry recording for {@code ControllerProxyInvocationHandler}.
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
   * @param ctx route dispatch descriptor carrying entity, method, args, and dependencies
   * @return invocation response object or {@code null} when standard CRUD dispatch applies
   */
  public static Object tryDispatchSpecialRoute(final ProxyRouteDispatchContextDto ctx) {
    final String methodName = ctx.getMethod().getName();
    if (Objects.equals(methodName, AiConstant.METHOD_STREAM_EVENTS)) {
      return ctx.getDeps().getSseEmitterRegistryHelper().createEmitter(ctx.getEntityClass().getSimpleName());
    }
    if (Objects.equals(methodName, AiConstant.METHOD_GET_AI_CONTEXT)) {
      return packageAiContext(ctx.getEntityClass(), ctx.getMethod(), ctx.getDeps());
    }
    if (Objects.equals(methodName, CommonConstant.STR_GET_AI_CONTEXT)) {
      return packageAiContext(ctx.getEntityClass(), ctx.getMethod(), ctx.getDeps());
    }
    if (Objects.equals(methodName, AiConstant.METHOD_AI_QUERY)) {
      return executeAiQuery(ctx);
    }
    if (Objects.equals(methodName, CommonConstant.STR_QUERY_AI)) {
      return executeAiQuery(ctx);
    }
    return tryDispatchPolicyAndCustomRoute(ctx);
  }

  /**
   * Attempts to dispatch policy summary, {@link CustomQuery}, and {@link CustomEndpoint} routes.
   *
   * @param ctx route dispatch descriptor carrying entity, method, args, and dependencies
   * @return response object or {@code null} when unhandled
   */
  public static Object tryDispatchPolicyAndCustomRoute(final ProxyRouteDispatchContextDto ctx) {
    final Method method = ctx.getMethod();
    if (Objects.equals(method.getName(), PolicyConstant.METHOD_GET_POLICY_SUMMARY)) {
      return DynamicResponseUtil.packageResponse(
          method, ctx.getDeps().getHumanPolicyRegistryHelper().getPolicySummary(ctx.getEntityClass()));
    }
    if (method.isAnnotationPresent(CustomQuery.class)) {
      final Object customResult =
          ctx.getDeps().getCustomSqlExecutionHelper().executeCustomQuery(method, ctx.getArgs());
      return DynamicResponseUtil.packageResponse(method, customResult);
    }
    if (method.isAnnotationPresent(CustomEndpoint.class)) {
      return ctx.getDeps().getCustomEndpointInvokerHelper().invokeCustomEndpoint(method, ctx.getArgs());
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
   * Executes natural language AI query against entity data without preserving return type metadata.
   *
   * @param entityClass target entity class
   * @param args method arguments
   * @param deps bundled runtime dependencies
   * @return wrapped AI query response
   */
  public static Object executeAiQuery(
      final Class<?> entityClass, final Object[] args, final ProxyInvocationDependenciesHelper deps) {
    return executeAiQuery(
        ProxyRouteDispatchContextDto.builder()
            .entityClass(entityClass).args(args).deps(deps).build());
  }

  /**
   * Executes natural language AI query against entity data respecting declared return type.
   *
   * @param ctx route dispatch descriptor carrying entity class, optional method, args, and deps
   * @return wrapped AI query response
   */
  public static Object executeAiQuery(final ProxyRouteDispatchContextDto ctx) {
    final AiQueryRequestDto requestDto = extractAiQueryRequest(ctx.getArgs());
    final Object result =
        ctx.getDeps()
            .getAiNaturalLanguageQueryParserHelper()
            .executeNaturalLanguageQuery(ctx.getEntityClass(), requestDto);
    return DynamicResponseUtil.packageResponse(ctx.getMethod(), result);
  }

  /**
   * Validates and extracts the leading {@link AiQueryRequestDto} argument for AI query calls.
   *
   * @param args proxy invocation arguments
   * @return non-null {@link AiQueryRequestDto}
   */
  public static AiQueryRequestDto extractAiQueryRequest(final Object[] args) {
    if (Objects.isNull(args)) {
      throw new InvalidParameterException(
          AiConstant.METHOD_AI_QUERY, CommonConstant.EMPTY_STRING);
    }
    if (args.length == CommonConstant.ZERO) {
      throw new InvalidParameterException(
          AiConstant.METHOD_AI_QUERY, CommonConstant.EMPTY_STRING);
    }
    if (!(args[CommonConstant.ZERO] instanceof AiQueryRequestDto requestDto)) {
      throw new InvalidParameterException(
          AiConstant.METHOD_AI_QUERY, String.valueOf(args[CommonConstant.ZERO]));
    }
    return requestDto;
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
}
