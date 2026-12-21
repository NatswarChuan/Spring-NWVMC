package io.github.natswarchuan.core.bridge;

import io.github.natswarchuan.common.constant.BridgeConstant;
import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.common.util.ReflectionMetadataCacheUtil;
import io.github.natswarchuan.core.proxy.util.ControllerProxyObjectUtil;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.util.Objects;
import lombok.extern.slf4j.Slf4j;

/**
 * Pure Java reflection bridge synthesizing dynamic {@code HandlerMethodArgumentResolver} and {@code
 * HandlerMethodReturnValueHandler} proxies without compile-time Spring WebMVC imports.
 *
 * @author NatswarChuan
 * @version 0.0.1
 * @since 2026-11-15
 */
@Slf4j
public final class DynamicWebMvcProxyBridge {

  private DynamicWebMvcProxyBridge() {
    throw new UnsupportedOperationException(CommonConstant.MSG_UTILITY_CLASS);
  }

  /**
   * Adapts a pure Java resolver into a Spring HandlerMethodArgumentResolver proxy.
   *
   * @param resolverInstance pure Java resolver instance
   * @return proxy implementing HandlerMethodArgumentResolver
   */
  public static Object createArgumentResolverProxy(final Object resolverInstance) {
    if (Objects.isNull(resolverInstance)) {
      return null;
    }
    try {
      final Class<?> targetInterface = ReflectionMetadataCacheUtil.resolveClass(
          BridgeConstant.CLASS_HANDLER_METHOD_ARGUMENT_RESOLVER);
      return Proxy.newProxyInstance(
          targetInterface.getClassLoader(),
          new Class<?>[] {targetInterface},
          (proxy, method, args) -> invokeArgumentResolverProxy(resolverInstance, proxy, method, args));
    } catch (final Exception ex) {
      log.warn(CommonConstant.STR_FAILED_TO_CREATE_HANDLER_METHOD_ARGU, ex.getMessage(), ex);
      return resolverInstance;
    }
  }

  /**
   * Dispatches method invocations on a dynamic HandlerMethodArgumentResolver proxy via cached
   * reflection lookups.
   *
   * @param resolverInstance pure Java resolver instance
   * @param proxy dynamic proxy instance
   * @param method invoked method
   * @param args invocation arguments
   * @return invocation result
   * @throws Exception if reflective invocation fails
   */
  public static Object invokeArgumentResolverProxy(
      final Object resolverInstance,
      final Object proxy,
      final Method method,
      final Object[] args)
      throws Exception {
    final String methodName = method.getName();
    if (Objects.equals(methodName, CommonConstant.STR_SUPPORTS_PARAMETER)) {
      final Method targetMethod = ReflectionMetadataCacheUtil.resolveMethod(
          resolverInstance.getClass(), CommonConstant.STR_SUPPORTS_PARAMETER, Object.class);
      return targetMethod.invoke(resolverInstance, args[CommonConstant.ZERO]);
    }
    if (Objects.equals(methodName, CommonConstant.STR_RESOLVE_ARGUMENT)) {
      final Method targetMethod = ReflectionMetadataCacheUtil.resolveMethod(
          resolverInstance.getClass(),
          CommonConstant.STR_RESOLVE_ARGUMENT,
          Object.class,
          Object.class,
          Object.class,
          Object.class);
      return targetMethod.invoke(
          resolverInstance,
          args[CommonConstant.ZERO],
          args[CommonConstant.ONE],
          args[CommonConstant.TWO],
          args[CommonConstant.THREE]);
    }
    if (Objects.equals(methodName, CommonConstant.METHOD_EQUALS)) {
      return ControllerProxyObjectUtil.invokeProxyEquals(proxy, args);
    }
    if (ControllerProxyObjectUtil.isObjectStandardMethod(methodName)) {
      return ControllerProxyObjectUtil.invokeStandardDescriptorMethod(
          proxy, resolverInstance.getClass().getSimpleName(), methodName);
    }
    return method.invoke(resolverInstance, args);
  }

  /**
   * Adapts a pure Java return value handler into a Spring HandlerMethodReturnValueHandler proxy.
   *
   * @param handlerInstance pure Java handler instance
   * @return proxy implementing HandlerMethodReturnValueHandler
   */
  public static Object createReturnValueHandlerProxy(final Object handlerInstance) {
    if (Objects.isNull(handlerInstance)) {
      return null;
    }
    try {
      final Class<?> targetInterface = ReflectionMetadataCacheUtil.resolveClass(
          BridgeConstant.CLASS_HANDLER_METHOD_RETURN_VALUE_HANDLER);
      return Proxy.newProxyInstance(
          targetInterface.getClassLoader(),
          new Class<?>[] {targetInterface},
          (proxy, method, args) -> invokeReturnValueHandlerProxy(handlerInstance, proxy, method, args));
    } catch (final Exception ex) {
      log.warn(CommonConstant.STR_FAILED_TO_CREATE_HANDLER_METHOD_RETU, ex.getMessage(), ex);
      return handlerInstance;
    }
  }

  /**
   * Dispatches method invocations on a dynamic HandlerMethodReturnValueHandler proxy via cached
   * reflection lookups.
   *
   * @param handlerInstance pure Java handler instance
   * @param proxy dynamic proxy instance
   * @param method invoked method
   * @param args invocation arguments
   * @return invocation result
   * @throws Exception if reflective invocation fails
   */
  public static Object invokeReturnValueHandlerProxy(
      final Object handlerInstance,
      final Object proxy,
      final Method method,
      final Object[] args)
      throws Exception {
    final String methodName = method.getName();
    if (Objects.equals(methodName, CommonConstant.STR_SUPPORTS_RETURN_TYPE)) {
      final Method targetMethod = ReflectionMetadataCacheUtil.resolveMethod(
          handlerInstance.getClass(), CommonConstant.STR_SUPPORTS_RETURN_TYPE, Object.class);
      return targetMethod.invoke(handlerInstance, args[CommonConstant.ZERO]);
    }
    if (Objects.equals(methodName, CommonConstant.STR_HANDLE_RETURN_VALUE)) {
      final Method targetMethod = ReflectionMetadataCacheUtil.resolveMethod(
          handlerInstance.getClass(),
          CommonConstant.STR_HANDLE_RETURN_VALUE,
          Object.class,
          Object.class,
          Object.class,
          Object.class);
      return targetMethod.invoke(
          handlerInstance,
          args[CommonConstant.ZERO],
          args[CommonConstant.ONE],
          args[CommonConstant.TWO],
          args[CommonConstant.THREE]);
    }
    if (Objects.equals(methodName, CommonConstant.METHOD_EQUALS)) {
      return ControllerProxyObjectUtil.invokeProxyEquals(proxy, args);
    }
    if (ControllerProxyObjectUtil.isObjectStandardMethod(methodName)) {
      return ControllerProxyObjectUtil.invokeStandardDescriptorMethod(
          proxy, handlerInstance.getClass().getSimpleName(), methodName);
    }
    return method.invoke(handlerInstance, args);
  }
}

