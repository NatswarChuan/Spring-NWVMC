package io.github.natswarchuan.core.util;

import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.common.util.DynamicResponseUtil;
import io.github.natswarchuan.core.annotation.ServiceOverride;
import io.github.natswarchuan.core.proxy.dto.ProxyRouteDispatchContextDto;
import io.github.natswarchuan.core.proxy.util.ControllerProxySpecialRouteUtil;
import java.lang.reflect.InvocationHandler;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.util.Objects;

/**
 * Pure Java utility resolving Escape Hatch metadata, bridged {@code default} interface overrides,
 * and {@link ServiceOverride} routing rules with exact/erased-generic parameter matching.
 *
 * @author NatswarChuan
 * @version 0.1.6
 * @since 2026-11-15
 */
public final class EscapeHatchResolutionUtil {

  private EscapeHatchResolutionUtil() {
    throw new UnsupportedOperationException(CommonConstant.MSG_UTILITY_CLASS);
  }

  /** Resolves a concrete {@code default} interface implementation or bridged superinterface override. */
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

  /** Matches non-bridge {@code default} override by name and compatible parameter types. */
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
    return areParameterTypesCompatible(
        candidate.getParameterTypes(), invokedMethod.getParameterTypes());
  }

  /** Matches exact parameter types with erased-generic assignable bridge fallback. */
  public static boolean areParameterTypesCompatible(
      final Class<?>[] candidateParams, final Class<?>[] invokedParams) {
    if (candidateParams.length != invokedParams.length) {
      return false;
    }
    for (int i = CommonConstant.ZERO; i < candidateParams.length; i++) {
      if (!isSingleParamTypeCompatible(candidateParams[i], invokedParams[i])) {
        return false;
      }
    }
    return true;
  }

  /** Returns {@code true} when parameter types match identically or via generic erasure. */
  public static boolean isSingleParamTypeCompatible(
      final Class<?> candidateType, final Class<?> invokedType) {
    if (Objects.equals(candidateType, invokedType)) {
      return true;
    }
    if (invokedType.isAssignableFrom(candidateType)) {
      return true;
    }
    return candidateType.isAssignableFrom(invokedType);
  }

  /** Executes fallback {@link InvocationHandler#invokeDefault} and wraps return payload cleanly. */
  public static Object invokeFallbackDefault(final ProxyRouteDispatchContextDto ctx)
      throws Throwable {
    final Object rawResult =
        InvocationHandler.invokeDefault(ctx.getProxy(), ctx.getMethod(), ctx.getArgs());
    if (Objects.nonNull(ctx.getCustomInvoker())) {
      return ctx.getCustomInvoker().packageInvocationResult(rawResult);
    }
    return DynamicResponseUtil.packageResponse(ctx.getMethod(), rawResult);
  }

  /** Resolves effective {@link ServiceOverride} with method-level precedence over type level. */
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

  /** Finds declared {@link ServiceOverride} on {@code controllerInterface} matching signature. */
  public static ServiceOverride findDeclaredMethodOverrideAnnotation(
      final Class<?> controllerInterface, final Method invokedMethod) {
    if (Objects.isNull(controllerInterface)) {
      return null;
    }
    for (final Method declared : controllerInterface.getDeclaredMethods()) {
      if (!isMethodMatchingSignature(declared, invokedMethod)) {
        continue;
      }
      final ServiceOverride candidate = declared.getAnnotation(ServiceOverride.class);
      if (Objects.nonNull(candidate)) {
        return candidate;
      }
    }
    return null;
  }

  /** Resolves type-level {@link ServiceOverride} annotation when active. */
  public static ServiceOverride resolveTypeLevelOverride(final Class<?> controllerInterface) {
    if (Objects.isNull(controllerInterface)) {
      return null;
    }
    return filterEnabledOverride(controllerInterface.getAnnotation(ServiceOverride.class));
  }

  /** Returns {@code annotation} only when non-null and {@code bypassAutoDispatch} is {@code true}. */
  public static ServiceOverride filterEnabledOverride(final ServiceOverride annotation) {
    if (Objects.isNull(annotation)) {
      return null;
    }
    if (!annotation.bypassAutoDispatch()) {
      return null;
    }
    return annotation;
  }

  /** Determines whether a proxy invocation should dispatch as a special route. */
  public static boolean shouldRouteAsSpecialRoute(
      final Class<?> controllerInterface, final Method invokedMethod) {
    if (!ControllerProxySpecialRouteUtil.isSpecialRouteMethod(invokedMethod)) {
      return false;
    }
    return Objects.isNull(resolveActiveServiceOverride(controllerInterface, invokedMethod));
  }

  /** Matches method name and compatible parameter types. */
  public static boolean isMethodMatchingSignature(
      final Method candidate, final Method invokedMethod) {
    if (!Objects.equals(candidate.getName(), invokedMethod.getName())) {
      return false;
    }
    return areParameterTypesCompatible(
        candidate.getParameterTypes(), invokedMethod.getParameterTypes());
  }

  /** Matches candidate declared method name and parameter count. */
  public static boolean isMethodMatchingNameAndArity(
      final Method candidate, final Method invokedMethod) {
    if (!Objects.equals(candidate.getName(), invokedMethod.getName())) {
      return false;
    }
    return candidate.getParameterCount() == invokedMethod.getParameterCount();
  }

  /** Resolves target method name from {@link ServiceOverride#methodName()} or invoked name. */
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

  /** Matches non-static, non-bridge override candidates by name and parameter compatibility. */
  public static boolean isCompatibleOverrideCandidate(
      final Method candidate, final String targetMethodName, final Class<?>[] invokedParams) {
    if (Modifier.isStatic(candidate.getModifiers())) {
      return false;
    }
    if (candidate.isBridge()) {
      return false;
    }
    if (!Objects.equals(candidate.getName(), targetMethodName)) {
      return false;
    }
    return areParameterTypesCompatible(candidate.getParameterTypes(), invokedParams);
  }

  /** Matches non-static, non-bridge override candidates by name and arity. */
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
