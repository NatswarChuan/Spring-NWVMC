package io.github.natswarchuan.common.util;

import io.github.natswarchuan.common.constant.BridgeConstant;
import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.core.proxy.handler.ControllerProxyInvocationHandler;
import io.github.natswarchuan.core.proxy.util.ControllerDtoContractUtil;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.util.Objects;

/**
 * Pure Java reflection utility resolving configured {@code createDto}/{@code updateDto} targets
 * directly from active {@code @AutoRestController} proxy requests so DTO-only fields and Jakarta
 * validation execute prior to entity coercion.
 *
 * @author NatswarChuan
 * @version 0.1.5
 * @since 2026-12-22
 */
public final class AutoBodyDtoOverrideUtil {

  private AutoBodyDtoOverrideUtil() {
    throw new UnsupportedOperationException(CommonConstant.MSG_UTILITY_CLASS);
  }

  /**
   * Resolves {@code createDto} or {@code updateDto} directly from the active controller proxy.
   *
   * @param parameter method parameter descriptor
   * @param webRequest native web request
   * @return configured inbound DTO class, or {@code null} when unset
   */
  public static Class<?> resolveConfiguredDtoOverride(
      final Object parameter, final Object webRequest) {
    final Class<?> controllerInterface = resolveControllerInterfaceFromRequest(webRequest);
    if (Objects.isNull(controllerInterface)) {
      return null;
    }
    final String methodName = resolveHandlerMethodName(parameter);
    if (Objects.isNull(methodName)) {
      return null;
    }
    if (Objects.equals(methodName, CommonConstant.METHOD_CREATE)) {
      return ControllerDtoContractUtil.resolveConfiguredDtoClass(
          controllerInterface, CommonConstant.DTO_MODE_CREATE);
    }
    if (Objects.equals(methodName, CommonConstant.METHOD_CREATE_BATCH)) {
      return ControllerDtoContractUtil.resolveConfiguredDtoClass(
          controllerInterface, CommonConstant.DTO_MODE_CREATE);
    }
    if (ControllerProxyWriteCoercionUtil.isUpdateOrPatchMethod(methodName)) {
      return ControllerDtoContractUtil.resolveConfiguredDtoClass(
          controllerInterface, CommonConstant.DTO_MODE_UPDATE);
    }
    return null;
  }

  /** Extracts the declaring method name from a Spring {@code MethodParameter} reflectively. */
  public static String resolveHandlerMethodName(final Object parameter) {
    if (Objects.isNull(parameter)) {
      return null;
    }
    try {
      final Method getMethod =
          ReflectionMetadataCacheUtil.resolveMethod(
              parameter.getClass(), CommonConstant.STR_GET_METHOD);
      if (Objects.isNull(getMethod)) {
        return null;
      }
      final Object reflectedMethod = getMethod.invoke(parameter);
      if (reflectedMethod instanceof Method targetMethod) {
        return targetMethod.getName();
      }
    } catch (final Exception ignored) {
      return null;
    }
    return null;
  }

  /** Extracts the {@code @AutoRestController} interface class from the active proxy handler. */
  public static Class<?> resolveControllerInterfaceFromRequest(final Object webRequest) {
    final Object handler =
        WebRequestReflectionUtil.resolveScopedRequestAttribute(
            webRequest, BridgeConstant.ATTR_BEST_MATCHING_HANDLER);
    if (Objects.isNull(handler)) {
      return null;
    }
    try {
      final Method getBeanMethod =
          ReflectionMetadataCacheUtil.resolveMethod(
              handler.getClass(), CommonConstant.STR_GET_BEAN);
      if (Objects.isNull(getBeanMethod)) {
        return null;
      }
      final Object bean = getBeanMethod.invoke(handler);
      if (Objects.isNull(bean)) {
        return null;
      }
      if (!Proxy.isProxyClass(bean.getClass())) {
        return null;
      }
      final Object invocationHandler = Proxy.getInvocationHandler(bean);
      if (invocationHandler instanceof ControllerProxyInvocationHandler<?> proxyHandler) {
        return proxyHandler.getControllerInterface();
      }
    } catch (final Exception ignored) {
      return null;
    }
    return null;
  }
}
