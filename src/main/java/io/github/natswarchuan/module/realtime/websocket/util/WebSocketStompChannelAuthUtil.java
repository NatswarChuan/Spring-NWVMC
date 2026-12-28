package io.github.natswarchuan.module.realtime.websocket.util;

import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.common.constant.HttpHeaderConstant;
import io.github.natswarchuan.common.constant.SecurityConstant;
import io.github.natswarchuan.common.util.ReflectionMetadataCacheUtil;
import io.github.natswarchuan.config.properties.ControllerToApiProperties;
import io.github.natswarchuan.config.properties.SecurityPolicyProperties;
import io.github.natswarchuan.core.bridge.SecurityRuntimeBridge;
import io.github.natswarchuan.core.proxy.util.ControllerProxyObjectUtil;
import io.github.natswarchuan.exception.AccessDeniedBusinessException;
import io.github.natswarchuan.exception.InvalidConfigurationException;
import io.github.natswarchuan.module.realtime.websocket.constant.WebSocketStompConstant;
import io.github.natswarchuan.module.realtime.websocket.dto.WebSocketHandshakeProxyRequestDto;
import io.github.natswarchuan.module.security.helper.JwtTokenProviderHelper;
import io.github.natswarchuan.module.security.model.EnterpriseUserPrincipal;
import java.lang.reflect.Array;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.util.Map;
import java.util.Objects;
import lombok.extern.slf4j.Slf4j;

/**
 * Pure Java reflective {@code ChannelInterceptor} builder validating STOMP {@code CONNECT},
 * {@code SUBSCRIBE}, and {@code SEND} frames against JWT identity, bound tenants, wildcard/path
 * traversal guards, and direct broker topic send restrictions.
 *
 * @author NatswarChuan
 * @version 0.1.5
 * @since 2026-12-21
 */
@Slf4j
public final class WebSocketStompChannelAuthUtil {

  private WebSocketStompChannelAuthUtil() {
    throw new UnsupportedOperationException(CommonConstant.MSG_UTILITY_CLASS);
  }

  /** Attaches a dynamic {@code ChannelInterceptor} proxy onto {@code ChannelRegistration} fail-closed. */
  public static boolean attachChannelAuthInterceptor(
      final Object channelRegistration, final ControllerToApiProperties properties, final JwtTokenProviderHelper jwtHelper) {
    return attachChannelAuthInterceptor(channelRegistration,
        WebSocketHandshakeProxyRequestDto.builder().properties(properties).jwtHelper(jwtHelper).build());
  }

  /** Attaches a dynamic {@code ChannelInterceptor} proxy using a full authorization context DTO. */
  public static boolean attachChannelAuthInterceptor(
      final Object channelRegistration, final WebSocketHandshakeProxyRequestDto authContext) {
    if (Objects.isNull(channelRegistration)) {
      return false;
    }
    final Class<?> interceptorClass = ReflectionMetadataCacheUtil.resolveClass(WebSocketStompConstant.CLASS_CHANNEL_INTERCEPTOR);
    if (Objects.isNull(interceptorClass)) {
      return false;
    }
    final Class<?> arrayClass = Array.newInstance(interceptorClass, CommonConstant.ZERO).getClass();
    final Method interceptorsMethod = ReflectionMetadataCacheUtil.resolveMethod(
        channelRegistration.getClass(), WebSocketStompConstant.METHOD_INTERCEPTORS, arrayClass);
    if (Objects.isNull(interceptorsMethod)) {
      log.error(WebSocketStompConstant.LOG_ERROR_STOMP_INTERCEPTOR, WebSocketStompConstant.METHOD_INTERCEPTORS);
      throw new InvalidConfigurationException(SecurityConstant.ERR_INVALID_CONFIGURATION, WebSocketStompConstant.MSG_STOMP_INTERCEPTOR_FAILED);
    }
    try {
      final Object proxy = Proxy.newProxyInstance(
          interceptorClass.getClassLoader(), new Class<?>[] {interceptorClass},
          (p, method, args) -> handleChannelInterceptorCall(WebSocketHandshakeProxyRequestDto.builder()
              .proxy(p).method(method).args(args).properties(authContext.getProperties())
              .jwtHelper(authContext.getJwtHelper()).entityResolver(authContext.getEntityResolver()).build()));
      final Object typedArray = Array.newInstance(interceptorClass, CommonConstant.ONE);
      Array.set(typedArray, CommonConstant.ZERO, proxy);
      interceptorsMethod.invoke(channelRegistration, typedArray);
      return true;
    } catch (final Exception ex) {
      log.error(WebSocketStompConstant.LOG_ERROR_STOMP_INTERCEPTOR, ex.getMessage(), ex);
      throw new InvalidConfigurationException(SecurityConstant.ERR_INVALID_CONFIGURATION, WebSocketStompConstant.MSG_STOMP_INTERCEPTOR_FAILED);
    }
  }

  /** Dispatches {@code ChannelInterceptor} proxy method invocations safely. */
  public static Object handleChannelInterceptorCall(final WebSocketHandshakeProxyRequestDto request) {
    if (Objects.isNull(request)) {
      return null;
    }
    final Method method = request.getMethod();
    if (Objects.isNull(method)) {
      return null;
    }
    if (ControllerProxyObjectUtil.isObjectStandardMethod(method.getName())) {
      return WebSocketStompConfigProxyUtil.handleProxyObjectMethod(request, WebSocketStompConstant.CLASS_CHANNEL_INTERCEPTOR);
    }
    if (Objects.equals(method.getName(), WebSocketStompConstant.METHOD_PRE_SEND)) {
      final Object message = WebSocketStompConfigProxyUtil.extractFirstArgument(request.getArgs());
      validateStompFrame(message, request);
      return message;
    }
    return null;
  }
  /** Backward-compatible 3-arg STOMP frame authorization check without entity resolver. */
  public static void validateStompFrame(
      final Object message, final ControllerToApiProperties properties, final JwtTokenProviderHelper jwtHelper) {
    validateStompFrame(message, WebSocketHandshakeProxyRequestDto.builder().properties(properties).jwtHelper(jwtHelper).build());
  }
  /** Validates STOMP {@code CONNECT}, {@code SUBSCRIBE}, and {@code SEND} authorization rules. */
  public static void validateStompFrame(final Object message, final WebSocketHandshakeProxyRequestDto context) {
    if (Objects.isNull(message)) {
      return;
    }
    if (Objects.isNull(context)) {
      return;
    }
    if (!isSecurityEnabled(context.getProperties())) {
      return;
    }
    final Object accessor = wrapStompHeaderAccessor(message);
    if (Objects.isNull(accessor)) {
      return;
    }
    final String command = readAccessorCommand(accessor);
    if (!isProtectedStompCommand(command)) {
      return;
    }
    if (Objects.equals(command, WebSocketStompConstant.CMD_CONNECT)) {
      persistConnectBearerSessionIfPresent(accessor, context.getJwtHelper());
    }
    if (!isCallerAuthorizedForFrame(accessor, context.getJwtHelper())) {
      throw new AccessDeniedBusinessException(WebSocketStompConstant.OP_STOMP_FRAME_AUTH, command);
    }
    assertClientSendForbiddenOnTopic(accessor, command);
    assertTenantTopicAllowed(accessor, command);
    assertSubscribedEntityTopicAllowed(accessor, command, context.getEntityResolver());
  }

  /** Persists Bearer JWT principal, roles, and tenant ID during STOMP {@code CONNECT}. */
  public static void persistConnectBearerSessionIfPresent(
      final Object accessor, final JwtTokenProviderHelper jwtHelper) {
    final String jwt = extractBearerTokenFromFrame(accessor);
    if (Objects.isNull(jwt)) {
      return;
    }
    if (Objects.isNull(jwtHelper)) {
      return;
    }
    final EnterpriseUserPrincipal principal = jwtHelper.extractPrincipalIfValid(jwt);
    if (Objects.isNull(principal)) {
      return;
    }
    final Map<String, Object> attrs = WebSocketStompSessionUtil.readSessionAttributes(accessor);
    if (Objects.nonNull(attrs)) {
      WebSocketStompSessionUtil.applyPrincipalAttributes(attrs, principal);
    }
  }

  /** Blocks direct client {@code SEND} frames targeting broker {@code /topic/**} destinations. */
  public static void assertClientSendForbiddenOnTopic(
      final Object accessor, final String command) {
    WebSocketStompDestinationGuardUtil.assertClientSendForbiddenOnTopic(accessor, command);
  }

  /** Returns {@code true} when security enforcement is enabled on framework properties. */
  public static boolean isSecurityEnabled(final ControllerToApiProperties properties) {
    if (Objects.isNull(properties)) {
      return false;
    }
    final SecurityPolicyProperties security = properties.getSecurity();
    if (Objects.isNull(security)) {
      return false;
    }
    return security.isEnabled();
  }

  /** Returns {@code true} for STOMP commands requiring caller authentication checks. */
  public static boolean isProtectedStompCommand(final String command) {
    if (Objects.equals(command, WebSocketStompConstant.CMD_CONNECT)) {
      return true;
    }
    if (Objects.equals(command, WebSocketStompConstant.CMD_SUBSCRIBE)) {
      return true;
    }
    return Objects.equals(command, WebSocketStompConstant.CMD_SEND);
  }
  /** Evaluates frame caller authentication via context, STOMP user, session, or Bearer JWT. */
  public static boolean isCallerAuthorizedForFrame(final Object accessor, final JwtTokenProviderHelper jwtHelper) {
    if (SecurityRuntimeBridge.isAuthenticated()) {
      return true;
    }
    if (Objects.nonNull(invokeNoArg(accessor, WebSocketStompConstant.METHOD_GET_USER))) {
      return true;
    }
    if (WebSocketStompSessionUtil.hasSessionPrincipal(accessor)) {
      return true;
    }
    final String jwt = extractBearerTokenFromFrame(accessor);
    if (Objects.isNull(jwt)) {
      return false;
    }
    if (Objects.isNull(jwtHelper)) {
      return false;
    }
    return jwtHelper.validateToken(jwt);
  }
  /** Extracts raw Bearer JWT from STOMP native {@code Authorization} header or {@code null}. */
  public static String extractBearerTokenFromFrame(final Object accessor) {
    final String authHeader = readNativeHeader(accessor, HttpHeaderConstant.HEADER_AUTHORIZATION);
    if (Objects.isNull(authHeader)) {
      return null;
    }
    if (!authHeader.startsWith(SecurityConstant.TOKEN_PREFIX_BEARER)) {
      return null;
    }
    return authHeader.substring(SecurityConstant.TOKEN_PREFIX_BEARER.length()).trim();
  }

  /** Rejects wildcards, traversal tokens, un-tenanted 2-segment topics, and cross-tenant access. */
  public static void assertTenantTopicAllowed(final Object accessor, final String command) {
    WebSocketStompDestinationGuardUtil.assertTenantTopicAllowed(accessor, command);
  }

  /** Enforces {@code @MultiTenant} and {@code @EntitySecurity} read roles on SUBSCRIBE frames. */
  public static void assertSubscribedEntityTopicAllowed(
      final Object accessor, final String command,
      final java.util.function.Function<String, Class<?>> entityResolver) {
    WebSocketStompDestinationGuardUtil.assertSubscribedEntityTopicAllowed(
        accessor, command, entityResolver);
  }

  /** Reads destination string safely from {@code StompHeaderAccessor}. */
  public static String readDestination(final Object accessor) {
    return Objects.toString(
        invokeNoArg(accessor, WebSocketStompConstant.METHOD_GET_DESTINATION),
        CommonConstant.EMPTY_STRING);
  }

  /** Wraps a raw Spring {@code Message} into a {@code StompHeaderAccessor} reflectively. */
  public static Object wrapStompHeaderAccessor(final Object message) {
    try {
      final Class<?> accessorClass =
          ReflectionMetadataCacheUtil.resolveClass(
              WebSocketStompConstant.CLASS_STOMP_HEADER_ACCESSOR);
    if (Objects.isNull(accessorClass)) {
      return null;
    }
    final Class<?> messageClass = message.getClass();
    for (final Method method : accessorClass.getMethods()) {
      if (!Objects.equals(method.getName(), WebSocketStompConstant.METHOD_WRAP)) {
        continue;
      }
      if (method.getParameterCount() != CommonConstant.ONE) {
        continue;
      }
      if (method.getParameterTypes()[CommonConstant.ZERO].isAssignableFrom(messageClass)) {
        return method.invoke(null, message);
      }
    }
    return null;
    } catch (final Exception ignored) {
      return null;
    }
  }

  /** Reads string command name from {@code StompHeaderAccessor#getCommand()}. */
  public static String readAccessorCommand(final Object accessor) {
    final Object cmd = invokeNoArg(accessor, WebSocketStompConstant.METHOD_GET_COMMAND);
    if (Objects.isNull(cmd)) {
      return CommonConstant.EMPTY_STRING;
    }
    return String.valueOf(cmd);
  }

  /** Reads native header value reflectively. */
  public static String readNativeHeader(final Object accessor, final String headerName) {
    try {
      final Method method = ReflectionMetadataCacheUtil.resolveMethod(
          accessor.getClass(), WebSocketStompConstant.METHOD_GET_FIRST_NATIVE_HEADER, String.class);
      if (Objects.isNull(method)) {
        return null;
      }
      final Object value = method.invoke(accessor, headerName);
      if (value instanceof String text) {
        return text;
      }
      return null;
    } catch (final Exception ignored) {
      return null;
    }
  }
  /** Invokes a zero-argument getter reflectively and returns {@code null} on failure. */
  public static Object invokeNoArg(final Object target, final String methodName) {
    try {
      final Method method = ReflectionMetadataCacheUtil.resolveMethod(target.getClass(), methodName);
      if (Objects.isNull(method)) {
        return null;
      }
      return method.invoke(target);
    } catch (final Exception ignored) {
      return null;
    }
  }
}
