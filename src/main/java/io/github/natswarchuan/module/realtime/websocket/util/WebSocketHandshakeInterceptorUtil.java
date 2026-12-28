package io.github.natswarchuan.module.realtime.websocket.util;

import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.common.util.ReflectionMetadataCacheUtil;
import io.github.natswarchuan.config.properties.ControllerToApiProperties;
import io.github.natswarchuan.core.proxy.util.ControllerProxyObjectUtil;
import io.github.natswarchuan.module.realtime.websocket.constant.WebSocketStompConstant;
import io.github.natswarchuan.module.realtime.websocket.dto.WebSocketHandshakeProxyRequestDto;
import io.github.natswarchuan.module.security.helper.JwtTokenProviderHelper;
import java.lang.reflect.Array;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.util.Objects;
import lombok.extern.slf4j.Slf4j;

/**
 * Pure Java utility registering dynamic proxy {@code HandshakeInterceptor} arrays on Spring STOMP
 * registrations without compile-time Spring WebSocket imports.
 *
 * @author NatswarChuan
 * @version 0.1.4
 * @since 2026-12-21
 */
@Slf4j
public final class WebSocketHandshakeInterceptorUtil {

  private WebSocketHandshakeInterceptorUtil() {
    throw new UnsupportedOperationException(CommonConstant.MSG_UTILITY_CLASS);
  }

  /**
   * Attaches a dynamic proxy {@code HandshakeInterceptor} when spring-websocket is present.
   *
   * @param registration Spring {@code StompWebSocketEndpointRegistration} instance
   * @param properties bound framework configuration properties
   * @param jwtHelper optional JWT validation helper
   */
  public static void attachHandshakeInterceptorIfPresent(
      final Object registration,
      final ControllerToApiProperties properties,
      final JwtTokenProviderHelper jwtHelper) {
    log.debug(WebSocketStompConstant.LOG_START_ATTACH_INTERCEPTOR);
    final Class<?> interceptorClass =
        ReflectionMetadataCacheUtil.resolveClass(WebSocketStompConstant.CLASS_HANDSHAKE_INTERCEPTOR);
    if (Objects.isNull(interceptorClass)) {
      log.debug(WebSocketStompConstant.LOG_FINISH_ATTACH_INTERCEPTOR, false);
      return;
    }
    final Class<?> arrayClass = Array.newInstance(interceptorClass, CommonConstant.ZERO).getClass();
    final Method addInterceptors =
        ReflectionMetadataCacheUtil.resolveMethod(
            registration.getClass(), WebSocketStompConstant.METHOD_ADD_INTERCEPTORS, arrayClass);
    if (Objects.isNull(addInterceptors)) {
      log.debug(WebSocketStompConstant.LOG_FINISH_ATTACH_INTERCEPTOR, false);
      return;
    }
    final WebSocketHandshakeProxyRequestDto contextTemplate =
        WebSocketHandshakeProxyRequestDto.builder()
            .properties(properties)
            .jwtHelper(jwtHelper)
            .build();
    final boolean attached =
        registerHandshakeInterceptorArray(registration, addInterceptors, contextTemplate);
    log.debug(WebSocketStompConstant.LOG_FINISH_ATTACH_INTERCEPTOR, attached);
  }

  /**
   * Instantiates and registers a dynamic proxy {@code HandshakeInterceptor} array on STOMP.
   *
   * @param registration STOMP registration instance
   * @param addInterceptors resolved {@code addInterceptors} reflection method
   * @param contextTemplate security properties and JWT helper template
   * @return {@code true} when registration succeeded
   */
  public static boolean registerHandshakeInterceptorArray(
      final Object registration,
      final Method addInterceptors,
      final WebSocketHandshakeProxyRequestDto contextTemplate) {
    try {
      final Class<?> interceptorClass =
          ReflectionMetadataCacheUtil.resolveClass(
              WebSocketStompConstant.CLASS_HANDSHAKE_INTERCEPTOR);
      final Object proxy =
          Proxy.newProxyInstance(
              interceptorClass.getClassLoader(),
              new Class<?>[] {interceptorClass},
              (p, method, args) ->
                  handleInterceptorInvocation(
                      WebSocketHandshakeProxyRequestDto.builder()
                          .proxy(p)
                          .method(method)
                          .args(args)
                          .properties(contextTemplate.getProperties())
                          .jwtHelper(contextTemplate.getJwtHelper())
                          .build()));
      final Object typedArray = Array.newInstance(interceptorClass, CommonConstant.ONE);
      Array.set(typedArray, CommonConstant.ZERO, proxy);
      addInterceptors.invoke(registration, typedArray);
      return true;
    } catch (final Exception ex) {
      log.error(WebSocketStompConstant.LOG_ERROR_STOMP_INTERCEPTOR, ex.getMessage(), ex);
      throw new io.github.natswarchuan.exception.InvalidConfigurationException(
          io.github.natswarchuan.common.constant.SecurityConstant.ERR_INVALID_CONFIGURATION,
          WebSocketStompConstant.MSG_STOMP_INTERCEPTOR_FAILED);
    }
  }

  /**
   * Handles dynamic proxy invocations on {@code HandshakeInterceptor}.
   *
   * @param request bundled proxy invocation and security context
   * @return authorization decision boolean, {@link Object} method result, or {@code null}
   */
  public static Object handleInterceptorInvocation(final WebSocketHandshakeProxyRequestDto request) {
    if (Objects.isNull(request)) {
      return null;
    }
    final Method method = request.getMethod();
    if (Objects.isNull(method)) {
      return null;
    }
    if (ControllerProxyObjectUtil.isObjectStandardMethod(method.getName())) {
      return WebSocketStompConfigProxyUtil.handleProxyObjectMethod(
          request, WebSocketStompConstant.CLASS_HANDSHAKE_INTERCEPTOR);
    }
    if (!Objects.equals(method.getName(), WebSocketStompConstant.METHOD_BEFORE_HANDSHAKE)) {
      return null;
    }
    final Object req = WebSocketStompConfigProxyUtil.extractFirstArgument(request.getArgs());
    final boolean authorized =
        WebSocketSecurityUtil.isHandshakeAuthorized(
            req, request.getProperties(), request.getJwtHelper());
    if (authorized) {
      WebSocketStompSessionUtil.populateHandshakeAttributes(
          req, request.getArgs(), request.getJwtHelper());
    }
    return Boolean.valueOf(authorized);
  }
}
