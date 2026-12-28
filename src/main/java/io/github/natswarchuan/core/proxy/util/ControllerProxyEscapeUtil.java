package io.github.natswarchuan.core.proxy.util;

import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.common.constant.ReflectionCacheConstant;
import io.github.natswarchuan.common.util.ControllerProxyContextUtil;
import io.github.natswarchuan.common.util.DynamicResponseUtil;
import io.github.natswarchuan.core.annotation.BusinessAction;
import io.github.natswarchuan.core.helper.EscapeHatchDispatchHelper;
import io.github.natswarchuan.core.proxy.dto.ProxyRouteDispatchContextDto;
import io.github.natswarchuan.core.proxy.helper.ProxyInvocationDependenciesHelper;
import io.github.natswarchuan.core.util.EscapeHatchResolutionUtil;
import java.lang.reflect.Method;
import java.util.Objects;

/**
 * Pure Java stateless utility supporting security pre-checks, Escape Hatch dispatch delegation,
 * and standard {@link Object} descriptor resolution for dynamic controller proxies.
 *
 * @author NatswarChuan
 * @version 0.1.1
 * @since 2026-12-03
 */
public final class ControllerProxyEscapeUtil {

  private ControllerProxyEscapeUtil() {
    throw new UnsupportedOperationException(CommonConstant.MSG_UTILITY_CLASS);
  }

  /**
   * Evaluates declarative/DB-RBAC security policy when evaluator helper is configured.
   *
   * @param entityClass managed entity class
   * @param methodName invoked controller method name
   * @param deps bundled runtime dependencies
   */
  public static void evaluateSecurityIfPresent(
      final Class<?> entityClass,
      final String methodName,
      final ProxyInvocationDependenciesHelper deps) {
    if (Objects.nonNull(deps.getSecurityEvaluatorHelper())) {
      deps.getSecurityEvaluatorHelper().evaluateSecurity(entityClass, methodName);
    }
  }

  /**
   * Evaluates declarative {@code @RateLimit} quota when evaluator helper is configured.
   *
   * @param method invoked method descriptor
   * @param args invocation arguments
   * @param deps bundled runtime dependencies
   */
  public static void evaluateRateLimitIfPresent(
      final Method method, final Object[] args, final ProxyInvocationDependenciesHelper deps) {
    if (Objects.nonNull(deps.getRateLimitEvaluatorHelper())) {
      deps.getRateLimitEvaluatorHelper()
          .evaluateRateLimit(
              ControllerDtoContractUtil.resolveActiveControllerInterface(), method, args);
    }
  }

  /**
   * Executes a resolved {@code default} interface override through Escape Hatch dispatch.
   *
   * @param ctx route dispatch descriptor carrying proxy, default method, args, and dependencies
   * @return packaged response
   * @throws Throwable propagated from user-defined default implementation
   */
  public static Object dispatchDefaultOverride(final ProxyRouteDispatchContextDto ctx)
      throws Throwable {
    final EscapeHatchDispatchHelper escapeHelper = ctx.getDeps().getEscapeHatchDispatchHelper();
    if (Objects.nonNull(escapeHelper)) {
      return escapeHelper.invokeDefaultMethod(ctx.getProxy(), ctx.getMethod(), ctx.getArgs());
    }
    return EscapeHatchResolutionUtil.invokeFallbackDefault(
        ProxyRouteDispatchContextDto.builder()
            .proxy(ctx.getProxy())
            .method(ctx.getMethod())
            .args(ctx.getArgs())
            .customInvoker(ctx.getDeps().getCustomEndpointInvokerHelper())
            .build());
  }

  /**
   * Delegates active {@code @ServiceOverride} routes to {@link EscapeHatchDispatchHelper}.
   *
   * @param method invoked controller method
   * @param args invocation arguments
   * @param deps bundled runtime dependencies
   * @return packaged service override response
   * @throws Throwable propagated from custom Spring service bean
   */
  public static Object dispatchServiceOverride(
      final Method method, final Object[] args, final ProxyInvocationDependenciesHelper deps)
      throws Throwable {
    if (Objects.nonNull(deps.getEscapeHatchDispatchHelper())) {
      return deps.getEscapeHatchDispatchHelper()
          .invokeServiceOverride(
              ControllerDtoContractUtil.resolveActiveControllerInterface(), method, args);
    }
    return null;
  }

  /**
   * Handles standard Java {@link Object} methods on a proxy instance.
   *
   * @param <P> proxy type
   * @param <A> argument type
   * @param <R> return type
   * @param proxy proxy instance
   * @param args invocation arguments
   * @return standard object method result
   */
  @SuppressWarnings(CommonConstant.SUPPRESS_UNCHECKED)
  public static <P, A, R> R handleObjectEquals(final P proxy, final A[] args) {
    return (R) ControllerProxyObjectUtil.invokeProxyEquals(proxy, args);
  }

  /**
   * Dispatches standard {@link BusinessAction} or CRUD read/write operations using thread-bound
   * invocation arguments and method metadata.
   *
   * @param entityClass managed domain entity class
   * @param method invoked proxy method descriptor
   * @param deps bundled runtime dependencies
   * @return packaged controller response
   */
  public static Object dispatchBusinessOrCrud(
      final Class<?> entityClass,
      final Method method,
      final ProxyInvocationDependenciesHelper deps) {
    final String methodName = method.getName();
    if (method.isAnnotationPresent(BusinessAction.class)) {
      final Object[] args = ReflectionCacheConstant.ACTIVE_INVOCATION_ARGS.get();
      ControllerProxyContextUtil.assertBusinessActionOwnership(entityClass, args, deps);
      return DynamicResponseUtil.packageResponse(
          method, deps.getAnalyticsWorkflowService().executeBusinessAction(entityClass, method, args));
    }
    if (ControllerProxyObjectUtil.isReadMethod(methodName)) {
      return DynamicResponseUtil.packageResponse(
          method, deps.getReadDispatcherHelper().dispatchRead(entityClass, methodName, deps));
    }
    return DynamicResponseUtil.packageResponse(
        method, deps.getWriteDispatcherHelper().dispatchWrite(entityClass, methodName, deps));
  }

  /**
   * Builds a human-readable descriptor label combining controller interface and entity name.
   *
   * @param controllerInterface proxy controller interface
   * @param entityClass managed entity class
   * @return hyphen-delimited descriptor label
   */
  public static String buildProxyLabel(
      final Class<?> controllerInterface, final Class<?> entityClass) {
    return controllerInterface.getSimpleName()
        + CommonConstant.HYPHEN_SEPARATOR
        + entityClass.getSimpleName();
  }
}
