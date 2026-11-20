package io.github.natswarchuan.core.util;

import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.common.util.DynamicResponseUtil;
import io.github.natswarchuan.core.annotation.ServiceOverride;
import io.github.natswarchuan.core.helper.CustomEndpointInvokerHelper;
import io.github.natswarchuan.core.proxy.util.ControllerProxySpecialRouteUtil;
import java.lang.reflect.InvocationHandler;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.util.Objects;

/**
 * Pure Java stateless utility resolving Stage 2 Escape Hatch metadata, bridged {@code default}
 * interface overrides, and {@link ServiceOverride} routing rules without nested conditionals.
 *
 * @author NatswarChuan
 * @version 0.0.3
 * @since 2026-11-15
 */
public final class EscapeHatchResolutionUtil {

  private EscapeHatchResolutionUtil() {
    throw new UnsupportedOperationException(CommonConstant.MSG_UTILITY_CLASS);
  }

  /**
   * Resolves a concrete {@code default} interface implementation when the invoked method itself is
   * {@code default} or when JVM generic erasure dispatched through a superinterface bridge method.
   *
   * @param controllerInterface target controller interface class
   * @param invokedMethod method passed to {@link InvocationHandler#invoke}
   * @return concrete default method to execute, or {@code null} when none overrides this route
   */
  public static Method resolveEffectiveDefaultMethod(
      final Class<?> controllerInterface, final Method invokedMethod) {
    if (Objects.isNull(invokedMethod)) {
      return null;
    }
    if (invokedMethod.isDefault()) {
      return invokedMethod;
    }
    if (Objects.isNull(controllerInterface)) {
      return null;
    }
    for (final Method candidate : controllerInterface.getMethods()) {
      if (isMatchingDefaultOverride(candidate, invokedMethod)) {
        return candidate;
      }
    }
    return null;
  }

  /**
   * Checks whether a candidate interface method is a non-bridge {@code default} override matching
   * the invoked method name and parameter arity.
   *
   * @param candidate interface method candidate
   * @param invokedMethod invoked proxy method
   * @return {@code true} if candidate represents an interface default override
   */
  public static boolean isMatchingDefaultOverride(
      final Method candidate, final Method invokedMethod) {
    if (!candidate.isDefault()) {
      return false;
    }
    if (candidate.isBridge()) {
      return false;
    }
    if (!Objects.equals(candidate.getName(), invokedMethod.getName())) {
      return false;
    }
    return candidate.getParameterCount() == invokedMethod.getParameterCount();
  }

  /**
   * Executes fallback {@link InvocationHandler#invokeDefault} and wraps return payload cleanly when
   * no Escape Hatch helper is wired in isolated unit tests.
   *
   * @param proxy dynamic proxy instance
   * @param defaultMethod resolved default method
   * @param args invocation arguments
   * @param customInvoker optional custom endpoint invoker helper
   * @return packaged controller response
   * @throws Throwable propagated from underlying default method
   */
  public static Object invokeFallbackDefault(
      final Object proxy,
      final Method defaultMethod,
      final Object[] args,
      final CustomEndpointInvokerHelper customInvoker)
      throws Throwable {
    final Object rawResult = InvocationHandler.invokeDefault(proxy, defaultMethod, args);
    if (Objects.nonNull(customInvoker)) {
      return customInvoker.packageInvocationResult(rawResult);
    }
    return DynamicResponseUtil.packageResponse(defaultMethod, rawResult);
  }

  /**
   * Resolves effective {@link ServiceOverride} metadata with method-level precedence over interface
   * level, respecting explicit method-level opt-out ({@code bypassAutoDispatch = false}).
   *
   * @param controllerInterface target controller interface
   * @param invokedMethod invoked proxy method
   * @return active {@link ServiceOverride} annotation, or {@code null}
   */
  public static ServiceOverride resolveActiveServiceOverride(
      final Class<?> controllerInterface, final Method invokedMethod) {
    if (Objects.isNull(invokedMethod)) {
      return null;
    }
    final ServiceOverride directAnnotation = invokedMethod.getAnnotation(ServiceOverride.class);
    if (Objects.nonNull(directAnnotation)) {
      return filterEnabledOverride(directAnnotation);
    }
    final ServiceOverride declaredOverride =
        findDeclaredMethodOverrideAnnotation(controllerInterface, invokedMethod);
    if (Objects.nonNull(declaredOverride)) {
      return filterEnabledOverride(declaredOverride);
    }
    return resolveTypeLevelOverride(controllerInterface);
  }

  /**
   * Finds any declared {@link ServiceOverride} annotation on {@code controllerInterface} matching
   * {@code invokedMethod} name and arity.
   *
   * @param controllerInterface controller interface
   * @param invokedMethod invoked proxy method
   * @return declared method annotation or {@code null}
   */
  public static ServiceOverride findDeclaredMethodOverrideAnnotation(
      final Class<?> controllerInterface, final Method invokedMethod) {
    if (Objects.isNull(controllerInterface)) {
      return null;
    }
    for (final Method declared : controllerInterface.getDeclaredMethods()) {
      if (!isMethodMatchingNameAndArity(declared, invokedMethod)) {
        continue;
      }
      final ServiceOverride candidate = declared.getAnnotation(ServiceOverride.class);
      if (Objects.nonNull(candidate)) {
        return candidate;
      }
    }
    return null;
  }

  /**
   * Resolves type-level {@link ServiceOverride} annotation on the controller interface if active.
   *
   * @param controllerInterface controller interface
   * @return active type-level annotation or {@code null}
   */
  public static ServiceOverride resolveTypeLevelOverride(final Class<?> controllerInterface) {
    if (Objects.isNull(controllerInterface)) {
      return null;
    }
    return filterEnabledOverride(controllerInterface.getAnnotation(ServiceOverride.class));
  }

  /**
   * Returns {@code annotation} only when non-null and {@code bypassAutoDispatch} is {@code true}.
   *
   * @param annotation candidate {@link ServiceOverride} annotation
   * @return active annotation or {@code null}
   */
  public static ServiceOverride filterEnabledOverride(final ServiceOverride annotation) {
    if (Objects.isNull(annotation)) {
      return null;
    }
    if (!annotation.bypassAutoDispatch()) {
      return null;
    }
    return annotation;
  }

  /**
   * Determines whether a proxy invocation should bypass auto-CRUD and route as a special route
   * (SSE/AI/policy/custom query/endpoint) without an active {@link ServiceOverride}.
   *
   * @param controllerInterface target controller interface
   * @param invokedMethod invoked proxy method
   * @return {@code true} if special route dispatch applies
   */
  public static boolean shouldRouteAsSpecialRoute(
      final Class<?> controllerInterface, final Method invokedMethod) {
    if (!ControllerProxySpecialRouteUtil.isSpecialRouteMethod(invokedMethod)) {
      return false;
    }
    return Objects.isNull(resolveActiveServiceOverride(controllerInterface, invokedMethod));
  }

  /**
   * Checks whether candidate declared method matches invoked method name and parameter count.
   *
   * @param candidate declared method
   * @param invokedMethod invoked proxy method
   * @return {@code true} if name and arity match
   */
  public static boolean isMethodMatchingNameAndArity(
      final Method candidate, final Method invokedMethod) {
    if (!Objects.equals(candidate.getName(), invokedMethod.getName())) {
      return false;
    }
    return candidate.getParameterCount() == invokedMethod.getParameterCount();
  }

  /**
   * Resolves target method name from {@link ServiceOverride#methodName()} or defaults to invoked
   * controller method name.
   *
   * @param override active override annotation
   * @param method invoked controller method
   * @return resolved Java method name
   */
  public static String resolveTargetMethodName(
      final ServiceOverride override, final Method method) {
    if (Objects.isNull(override)) {
      return method.getName();
    }
    final String configured = override.methodName();
    if (Objects.isNull(configured)) {
      return method.getName();
    }
    if (configured.isBlank()) {
      return method.getName();
    }
    return configured.trim();
  }

  /**
   * Checks whether candidate method on override bean is non-static, non-bridge, and matches name
   * and arity.
   *
   * @param candidate candidate method on service bean
   * @param targetMethodName expected method name
   * @param arity expected parameter count
   * @return {@code true} if compatible
   */
  public static boolean isCompatibleOverrideCandidate(
      final Method candidate, final String targetMethodName, final int arity) {
    if (Modifier.isStatic(candidate.getModifiers())) {
      return false;
    }
    if (candidate.isBridge()) {
      return false;
    }
    if (!Objects.equals(candidate.getName(), targetMethodName)) {
      return false;
    }
    return candidate.getParameterCount() == arity;
  }
}
