package io.github.natswarchuan.core.helper;

import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.common.constant.EscapeHatchConstant;
import io.github.natswarchuan.common.util.DynamicResponseUtil;
import io.github.natswarchuan.common.util.MethodHandleCacheUtil;
import io.github.natswarchuan.common.util.NamingConventionUtil;
import io.github.natswarchuan.core.annotation.AutoComponent;
import io.github.natswarchuan.core.annotation.ServiceOverride;
import io.github.natswarchuan.core.bridge.RuntimeContext;
import io.github.natswarchuan.core.bridge.SpringRuntimeBridge;
import io.github.natswarchuan.core.util.EscapeHatchResolutionUtil;
import io.github.natswarchuan.exception.InvalidConfigurationException;
import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.reflect.Method;
import java.util.Objects;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

/**
 * Enterprise Helper orchestrating Stage 2 Escape Hatch dispatch for {@code @AutoRestController}
 * dynamic proxies.
 *
 * <p>Supports zero-friction overriding of individual auto-generated CRUD or analytical endpoints
 * through either interface {@code default} methods (including JVM bridge overrides of generic
 * super-methods) or {@link ServiceOverride}-annotated Spring service beans.
 *
 * @author NatswarChuan
 * @version 0.0.3
 * @since 2026-11-15
 */
@Slf4j
@AutoComponent
@RequiredArgsConstructor
public final class EscapeHatchDispatchHelper {

  private final RuntimeContext runtimeContext;

  /**
   * Delegates resolution of bridged or direct {@code default} interface methods to {@link
   * EscapeHatchResolutionUtil}.
   *
   * @param controllerInterface target controller interface class
   * @param invokedMethod method passed to {@link java.lang.reflect.InvocationHandler#invoke}
   * @return concrete default method to execute, or {@code null} when none overrides this route
   */
  public Method resolveEffectiveDefaultMethod(
      final Class<?> controllerInterface, final Method invokedMethod) {
    return EscapeHatchResolutionUtil.resolveEffectiveDefaultMethod(
        controllerInterface, invokedMethod);
  }

  /**
   * Delegates resolution of active {@link ServiceOverride} metadata to {@link
   * EscapeHatchResolutionUtil}.
   *
   * @param controllerInterface target controller interface
   * @param invokedMethod invoked proxy method
   * @return {@link ServiceOverride} annotation when bypass is enabled, or {@code null}
   */
  public ServiceOverride resolveActiveServiceOverride(
      final Class<?> controllerInterface, final Method invokedMethod) {
    return EscapeHatchResolutionUtil.resolveActiveServiceOverride(
        controllerInterface, invokedMethod);
  }

  /**
   * Executes an interface {@code default} method override using {@link MethodHandles#privateLookupIn}
   * and normalizes its return payload into the expected endpoint response type.
   *
   * @param proxy dynamic proxy instance
   * @param defaultMethod resolved default interface method
   * @param args invocation arguments
   * @return normalized controller return value or {@link io.github.natswarchuan.common.response.ApiResponse}
   * @throws Throwable propagated directly from the user-defined default implementation
   */
  public Object invokeDefaultMethod(
      final Object proxy, final Method defaultMethod, final Object[] args) throws Throwable {
    final Class<?> declaringClass = defaultMethod.getDeclaringClass();
    log.debug(
        EscapeHatchConstant.LOG_START_ESCAPE_HATCH,
        declaringClass.getSimpleName(),
        defaultMethod.getName());
    final MethodHandles.Lookup lookup =
        MethodHandles.privateLookupIn(declaringClass, MethodHandles.lookup());
    final MethodHandle boundHandle =
        lookup.unreflectSpecial(defaultMethod, declaringClass).bindTo(proxy);
    final Object rawResult = executeBoundHandle(boundHandle, args);
    log.debug(
        EscapeHatchConstant.LOG_DEFAULT_OVERRIDE_INVOKED,
        declaringClass.getSimpleName(),
        defaultMethod.getName());
    return DynamicResponseUtil.packageResponse(defaultMethod, rawResult);
  }

  /**
   * Invokes a pre-bound {@link MethodHandle} handling null and zero-length argument arrays cleanly.
   *
   * @param boundHandle bound method handle
   * @param args invocation arguments
   * @return raw invocation return value
   * @throws Throwable propagated directly from target implementation
   */
  public Object executeBoundHandle(final MethodHandle boundHandle, final Object[] args)
      throws Throwable {
    if (Objects.isNull(args)) {
      return boundHandle.invokeWithArguments();
    }
    if (args.length == CommonConstant.ZERO) {
      return boundHandle.invokeWithArguments();
    }
    return boundHandle.invokeWithArguments(args);
  }

  /**
   * Executes a controller method routed through {@link ServiceOverride} onto a custom Spring bean
   * using cached {@link MethodHandle} dispatch.
   *
   * @param controllerInterface controller interface class
   * @param method invoked controller method
   * @param args invocation arguments
   * @return packaged controller response or {@link io.github.natswarchuan.common.response.ApiResponse}
   * @throws Throwable propagated directly from the custom service bean method
   */
  public Object invokeServiceOverride(
      final Class<?> controllerInterface, final Method method, final Object[] args)
      throws Throwable {
    final ServiceOverride override =
        EscapeHatchResolutionUtil.resolveActiveServiceOverride(controllerInterface, method);
    final String interfaceName = controllerInterface.getSimpleName();
    log.debug(EscapeHatchConstant.LOG_START_ESCAPE_HATCH, interfaceName, method.getName());
    final Object targetBean = resolveTargetBean(override, controllerInterface, method);
    final String targetMethodName =
        EscapeHatchResolutionUtil.resolveTargetMethodName(override, method);
    final MethodHandle handle = resolveOverrideMethodHandle(targetBean, targetMethodName, method);
    final Object rawResult = invokeTargetMethodHandle(handle, targetBean, args);
    log.debug(
        EscapeHatchConstant.LOG_SERVICE_OVERRIDE_INVOKED,
        targetBean.getClass().getSimpleName(),
        targetMethodName);
    return DynamicResponseUtil.packageResponse(method, rawResult);
  }

  /**
   * Executes an unreflected instance {@link MethodHandle} against {@code targetBean} safely.
   *
   * @param handle cached instance method handle
   * @param targetBean resolved Spring service bean instance
   * @param args invocation arguments
   * @return raw return value
   * @throws Throwable propagated directly from the custom service bean method
   */
  public Object invokeTargetMethodHandle(
      final MethodHandle handle, final Object targetBean, final Object[] args) throws Throwable {
    if (Objects.isNull(args)) {
      return handle.invoke(targetBean);
    }
    if (args.length == CommonConstant.ZERO) {
      return handle.invoke(targetBean);
    }
    if (args.length == CommonConstant.ONE) {
      return handle.invoke(targetBean, args[CommonConstant.ZERO]);
    }
    return handle.asSpreader(Object[].class, args.length).invoke(targetBean, args);
  }

  /**
   * Resolves the target Spring service bean declared on {@link ServiceOverride} or via naming
   * convention ({@code <controller>ServiceOverride} or {@code <entity>ServiceOverride}).
   *
   * @param override active {@link ServiceOverride} metadata
   * @param controllerInterface controller interface
   * @param method invoked controller method
   * @return resolved Spring bean instance
   */
  public Object resolveTargetBean(
      final ServiceOverride override,
      final Class<?> controllerInterface,
      final Method method) {
    final Object explicitBean = lookupExplicitBean(override, controllerInterface);
    if (Objects.nonNull(explicitBean)) {
      return explicitBean;
    }
    final String detail =
        String.format(
            EscapeHatchConstant.MSG_SERVICE_OVERRIDE_BEAN_MISSING,
            controllerInterface.getSimpleName(),
            method.getName());
    throw new InvalidConfigurationException(
        EscapeHatchConstant.ERR_SERVICE_OVERRIDE_BEAN_MISSING, detail);
  }

  /**
   * Queries {@link RuntimeContext} by class, explicit bean name, or conventional override bean name.
   *
   * @param override active {@link ServiceOverride} annotation
   * @param controllerInterface controller interface
   * @return resolved bean instance, or {@code null} if unavailable
   */
  public Object lookupExplicitBean(
      final ServiceOverride override, final Class<?> controllerInterface) {
    if (Objects.isNull(this.runtimeContext)) {
      return null;
    }
    if (!Objects.equals(override.targetBean(), Void.class)) {
      return this.runtimeContext.getBean(override.targetBean());
    }
    if (!override.beanName().isBlank()) {
      return this.runtimeContext.getBean(override.beanName().trim());
    }
    final String controllerConventionalName =
        NamingConventionUtil.decapitalize(controllerInterface.getSimpleName())
            + EscapeHatchConstant.SUFFIX_SERVICE_OVERRIDE_BEAN;
    if (this.runtimeContext.containsBean(controllerConventionalName)) {
      return this.runtimeContext.getBean(controllerConventionalName);
    }
    final String entityBase =
        NamingConventionUtil.extractEntityBaseName(controllerInterface.getSimpleName());
    final String entityConventionalName =
        NamingConventionUtil.decapitalize(entityBase)
            + EscapeHatchConstant.SUFFIX_SERVICE_OVERRIDE_BEAN;
    if (this.runtimeContext.containsBean(entityConventionalName)) {
      return this.runtimeContext.getBean(entityConventionalName);
    }
    return SpringRuntimeBridge.getBean(this.runtimeContext, controllerInterface);
  }

  /**
   * Resolves exact or generic-erasure-compatible {@link MethodHandle} on the custom override bean.
   *
   * @param targetBean target service bean instance
   * @param targetMethodName target method name
   * @param controllerMethod invoked controller method
   * @return unreflected cached {@link MethodHandle}
   */
  public MethodHandle resolveOverrideMethodHandle(
      final Object targetBean, final String targetMethodName, final Method controllerMethod) {
    final MethodHandle exactHandle =
        MethodHandleCacheUtil.resolveMethodHandle(
            targetBean.getClass(), targetMethodName, controllerMethod.getParameterTypes());
    if (Objects.nonNull(exactHandle)) {
      return exactHandle;
    }
    final int arity = controllerMethod.getParameterCount();
    final MethodHandle compatibleHandle =
        findCompatibleOverrideHandle(targetBean.getClass(), targetMethodName, arity);
    if (Objects.nonNull(compatibleHandle)) {
      return compatibleHandle;
    }
    final String detail =
        String.format(
            EscapeHatchConstant.MSG_SERVICE_OVERRIDE_METHOD_MISSING,
            targetMethodName,
            arity,
            targetBean.getClass().getSimpleName());
    throw new InvalidConfigurationException(
        EscapeHatchConstant.ERR_SERVICE_OVERRIDE_METHOD_MISSING, detail);
  }

  /**
   * Scans public methods on {@code targetClass} for the first non-static, non-bridge signature
   * matching {@code targetMethodName} and {@code arity}.
   *
   * @param targetClass override bean class
   * @param targetMethodName expected method name
   * @param arity expected parameter count
   * @return resolved {@link MethodHandle}, or {@code null} if not found
   */
  public MethodHandle findCompatibleOverrideHandle(
      final Class<?> targetClass, final String targetMethodName, final int arity) {
    for (final Method candidate : targetClass.getMethods()) {
      if (EscapeHatchResolutionUtil.isCompatibleOverrideCandidate(
          candidate, targetMethodName, arity)) {
        return MethodHandleCacheUtil.createUnreflectedMethodHandle(candidate);
      }
    }
    return null;
  }
}
