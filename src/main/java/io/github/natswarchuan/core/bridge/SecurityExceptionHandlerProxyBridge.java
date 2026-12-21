package io.github.natswarchuan.core.bridge;

import io.github.natswarchuan.common.constant.BridgeConstant;
import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.common.dto.ReflectiveInvocationRequestDto;
import io.github.natswarchuan.common.util.ReflectionMetadataCacheUtil;
import io.github.natswarchuan.core.proxy.util.ControllerProxyObjectUtil;
import io.github.natswarchuan.module.security.dto.SecurityExceptionHandlersDto;
import io.github.natswarchuan.module.security.handler.CustomAccessDeniedHandler;
import io.github.natswarchuan.module.security.handler.CustomAuthenticationEntryPoint;
import java.lang.reflect.Proxy;
import java.util.Objects;

/**
 * Pure Java reflection bridge adapting framework 401/403 handlers into Spring Security dynamic
 * proxies without compile-time Spring Security imports.
 *
 * @author NatswarChuan
 * @version 0.1.4
 * @since 2026-12-21
 */
public final class SecurityExceptionHandlerProxyBridge {

  private SecurityExceptionHandlerProxyBridge() {
    throw new UnsupportedOperationException(CommonConstant.MSG_UTILITY_CLASS);
  }

  /** Configures 401 and 403 exception handlers on HttpSecurity. */
  public static void configureExceptionHandlingReflectively(
      final Object http,
      final Class<?> customizerClass,
      final SecurityExceptionHandlersDto handlers)
      throws Exception {
    final Class<?> entryPointInterface =
        ReflectionMetadataCacheUtil.resolveClass(BridgeConstant.CLASS_AUTHENTICATION_ENTRY_POINT);
    final Class<?> deniedHandlerInterface =
        ReflectionMetadataCacheUtil.resolveClass(BridgeConstant.CLASS_ACCESS_DENIED_HANDLER);
    final Object entryPointProxy =
        createAuthenticationEntryPointProxy(
            entryPointInterface, handlers.getAuthenticationEntryPoint());
    final Object deniedHandlerProxy =
        createAccessDeniedHandlerProxy(deniedHandlerInterface, handlers.getAccessDeniedHandler());
    final Object exCustomizer =
        SecurityFilterChainBridge.createCustomizerProxy(
            customizerClass,
            configurer -> {
              SecurityFilterChainBridge.invokeAccessibleMethod(
                  ReflectiveInvocationRequestDto.builder()
                      .target(configurer)
                      .methodName(CommonConstant.STR_AUTHENTICATION_ENTRY_POINT)
                      .paramTypes(new Class<?>[] {entryPointInterface})
                      .args(new Object[] {entryPointProxy})
                      .build());
              SecurityFilterChainBridge.invokeAccessibleMethod(
                  ReflectiveInvocationRequestDto.builder()
                      .target(configurer)
                      .methodName(CommonConstant.STR_ACCESS_DENIED_HANDLER)
                      .paramTypes(new Class<?>[] {deniedHandlerInterface})
                      .args(new Object[] {deniedHandlerProxy})
                      .build());
            });
    SecurityFilterChainBridge.invokeAccessibleMethod(
        ReflectiveInvocationRequestDto.builder()
            .target(http)
            .methodName(CommonConstant.STR_EXCEPTION_HANDLING)
            .paramTypes(new Class<?>[] {customizerClass})
            .args(new Object[] {exCustomizer})
            .build());
  }

  /** Builds a dynamic proxy adapting {@link CustomAuthenticationEntryPoint}. */
  public static Object createAuthenticationEntryPointProxy(
      final Class<?> entryPointInterface,
      final CustomAuthenticationEntryPoint authenticationEntryPoint) {
    return Proxy.newProxyInstance(
        entryPointInterface.getClassLoader(),
        new Class<?>[] {entryPointInterface},
        (proxy, method, args) -> {
          if (Objects.isNull(method)) {
            return null;
          }
          final String methodName = method.getName();
          if (Objects.equals(methodName, CommonConstant.METHOD_EQUALS)) {
            return ControllerProxyObjectUtil.invokeProxyEquals(proxy, args);
          }
          if (ControllerProxyObjectUtil.isObjectStandardMethod(methodName)) {
            return ControllerProxyObjectUtil.invokeStandardDescriptorMethod(
                proxy, CommonConstant.STR_COMMENCE, methodName);
          }
          if (!Objects.equals(methodName, CommonConstant.STR_COMMENCE)) {
            return null;
          }
          if (Objects.isNull(args)) {
            return null;
          }
          if (args.length < CommonConstant.THREE) {
            return null;
          }
          authenticationEntryPoint.commence(
              args[CommonConstant.ZERO],
              args[CommonConstant.ONE],
              (Exception) args[CommonConstant.TWO]);
          return null;
        });
  }

  /** Builds a dynamic proxy adapting {@link CustomAccessDeniedHandler}. */
  public static Object createAccessDeniedHandlerProxy(
      final Class<?> deniedHandlerInterface,
      final CustomAccessDeniedHandler accessDeniedHandler) {
    return Proxy.newProxyInstance(
        deniedHandlerInterface.getClassLoader(),
        new Class<?>[] {deniedHandlerInterface},
        (proxy, method, args) -> {
          if (Objects.isNull(method)) {
            return null;
          }
          final String methodName = method.getName();
          if (Objects.equals(methodName, CommonConstant.METHOD_EQUALS)) {
            return ControllerProxyObjectUtil.invokeProxyEquals(proxy, args);
          }
          if (ControllerProxyObjectUtil.isObjectStandardMethod(methodName)) {
            return ControllerProxyObjectUtil.invokeStandardDescriptorMethod(
                proxy, CommonConstant.STR_HANDLE, methodName);
          }
          if (!Objects.equals(methodName, CommonConstant.STR_HANDLE)) {
            return null;
          }
          if (Objects.isNull(args)) {
            return null;
          }
          if (args.length < CommonConstant.THREE) {
            return null;
          }
          accessDeniedHandler.handle(
              args[CommonConstant.ZERO],
              args[CommonConstant.ONE],
              (Exception) args[CommonConstant.TWO]);
          return null;
        });
  }
}
