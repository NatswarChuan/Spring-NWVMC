package io.github.natswarchuan.module.realtime.websocket.util;

import io.github.natswarchuan.common.constant.BridgeConstant;
import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.common.util.ReflectionMetadataCacheUtil;
import io.github.natswarchuan.core.proxy.util.ControllerProxyObjectUtil;
import io.github.natswarchuan.module.realtime.websocket.config.WebSocketStompConfig;
import io.github.natswarchuan.module.realtime.websocket.constant.WebSocketStompConstant;
import io.github.natswarchuan.module.realtime.websocket.dto.WebSocketHandshakeProxyRequestDto;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.util.Objects;
import lombok.extern.slf4j.Slf4j;

/**
 * Pure Java dynamic proxy builder bridging {@link WebSocketStompConfig} onto Spring WebSocket's
 * {@code WebSocketMessageBrokerConfigurer} including inbound STOMP channel authorization.
 *
 * @author NatswarChuan
 * @version 0.1.4
 * @since 2026-12-21
 */
@Slf4j
public final class WebSocketStompConfigProxyUtil {

  private WebSocketStompConfigProxyUtil() {
    throw new UnsupportedOperationException(CommonConstant.MSG_UTILITY_CLASS);
  }

  /** Builds a dynamic proxy implementing {@code WebSocketMessageBrokerConfigurer}. */
  public static Object createMessageBrokerConfigurerProxy(final WebSocketStompConfig config) {
    log.debug(WebSocketStompConstant.LOG_START_BUILD_CONFIGURER_PROXY);
    if (Objects.isNull(config)) {
      log.debug(WebSocketStompConstant.LOG_FINISH_BUILD_CONFIGURER_PROXY, false);
      return null;
    }
    final Class<?> configurerInterface =
        ReflectionMetadataCacheUtil.resolveClass(
            BridgeConstant.CLASS_WEBSOCKET_MESSAGE_BROKER_CONFIGURER);
    if (Objects.isNull(configurerInterface)) {
      log.debug(WebSocketStompConstant.LOG_FINISH_BUILD_CONFIGURER_PROXY, false);
      return null;
    }
    final Object proxy =
        Proxy.newProxyInstance(
            configurerInterface.getClassLoader(),
            new Class<?>[] {configurerInterface},
            (p, method, args) ->
                dispatchBrokerConfigurerCall(
                    config,
                    WebSocketHandshakeProxyRequestDto.builder()
                        .proxy(p)
                        .method(method)
                        .args(args)
                        .build()));
    log.debug(WebSocketStompConstant.LOG_FINISH_BUILD_CONFIGURER_PROXY, true);
    return proxy;
  }

  /** Routes a dynamic {@code WebSocketMessageBrokerConfigurer} method invocation cleanly. */
  public static Object dispatchBrokerConfigurerCall(
      final WebSocketStompConfig config, final WebSocketHandshakeProxyRequestDto request) {
    if (Objects.isNull(request)) {
      return null;
    }
    final Method method = request.getMethod();
    if (Objects.isNull(method)) {
      return null;
    }
    if (ControllerProxyObjectUtil.isObjectStandardMethod(method.getName())) {
      return handleProxyObjectMethod(request, WebSocketStompConfig.class.getName());
    }
    return handleBrokerConfigurerInvocation(config, method, request.getArgs());
  }

  /** Handles standard {@link Object} methods on dynamic broker configurer proxies. */
  public static Object handleBrokerConfigurerObjectMethod(
      final Object proxy, final Method method, final Object[] args) {
    return handleProxyObjectMethod(
        WebSocketHandshakeProxyRequestDto.builder().proxy(proxy).method(method).args(args).build(),
        WebSocketStompConfig.class.getName());
  }

  /** Handles standard {@link Object} methods uniformly on dynamic WebSocket proxies. */
  public static Object handleProxyObjectMethod(
      final WebSocketHandshakeProxyRequestDto request, final String label) {
    if (Objects.isNull(request)) {
      return label;
    }
    final Object proxy = request.getProxy();
    if (Objects.isNull(request.getMethod())) {
      return label;
    }
    final String methodName = request.getMethod().getName();
    if (Objects.equals(methodName, CommonConstant.METHOD_EQUALS)) {
      return ControllerProxyObjectUtil.invokeProxyEquals(proxy, request.getArgs());
    }
    return ControllerProxyObjectUtil.invokeStandardDescriptorMethod(proxy, label, methodName);
  }

  /** Dispatches configurer calls including {@code configureClientInboundChannel}. */
  public static Object handleBrokerConfigurerInvocation(
      final WebSocketStompConfig config, final Method method, final Object[] args) {
    if (Objects.isNull(method)) {
      return null;
    }
    final String methodName = method.getName();
    if (Objects.equals(methodName, WebSocketStompConstant.METHOD_REGISTER_STOMP_ENDPOINTS)) {
      config.registerStompEndpoints(extractFirstArgument(args));
      return null;
    }
    if (Objects.equals(methodName, WebSocketStompConstant.METHOD_CONFIGURE_MESSAGE_BROKER)) {
      config.configureMessageBroker(extractFirstArgument(args));
      return null;
    }
    if (Objects.equals(
        methodName, WebSocketStompConstant.METHOD_CONFIGURE_CLIENT_INBOUND_CHANNEL)) {
      config.configureClientInboundChannel(extractFirstArgument(args));
      return null;
    }
    if (Objects.equals(method.getReturnType(), boolean.class)) {
      return Boolean.TRUE;
    }
    return null;
  }

  /** Safely extracts the first argument from a reflective proxy invocation array. */
  public static Object extractFirstArgument(final Object[] args) {
    if (Objects.isNull(args)) {
      return null;
    }
    if (args.length <= CommonConstant.ZERO) {
      return null;
    }
    return args[CommonConstant.ZERO];
  }
}
