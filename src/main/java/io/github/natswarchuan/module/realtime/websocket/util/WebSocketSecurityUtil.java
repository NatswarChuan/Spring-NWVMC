package io.github.natswarchuan.module.realtime.websocket.util;

import io.github.natswarchuan.common.constant.BridgeConstant;
import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.common.constant.HttpHeaderConstant;
import io.github.natswarchuan.common.constant.SecurityConstant;
import io.github.natswarchuan.common.util.OriginPatternUtil;
import io.github.natswarchuan.common.util.ReflectionMetadataCacheUtil;
import io.github.natswarchuan.config.properties.ControllerToApiProperties;
import io.github.natswarchuan.config.properties.SecurityPolicyProperties;
import io.github.natswarchuan.core.bridge.SecurityRuntimeBridge;
import io.github.natswarchuan.module.realtime.websocket.config.WebSocketStompConfig;
import io.github.natswarchuan.module.realtime.websocket.constant.WebSocketStompConstant;
import io.github.natswarchuan.module.realtime.websocket.dto.WebSocketHandshakeProxyRequestDto;
import io.github.natswarchuan.module.security.helper.JwtTokenProviderHelper;
import java.lang.reflect.Method;
import java.util.Objects;
import lombok.extern.slf4j.Slf4j;

/**
 * Pure Java WebSocket STOMP security helper resolving non-wildcard allowed origins and enforcing
 * authenticated JWT/Origin handshake validation when Spring WebSocket APIs are present.
 *
 * @author NatswarChuan
 * @version 0.1.3
 * @since 2026-12-08
 */
@Slf4j
public final class WebSocketSecurityUtil {

  private WebSocketSecurityUtil() {
    throw new UnsupportedOperationException(CommonConstant.MSG_UTILITY_CLASS);
  }

  /**
   * Resolves configured allowed origin patterns for STOMP WebSocket handshakes, avoiding blind
   * {@code *} wildcards when explicit patterns or loopback allowlists are available.
   *
   * @param properties framework configuration properties
   * @return non-empty allowed origin pattern array
   */
  public static String[] resolveAllowedOriginPatterns(final ControllerToApiProperties properties) {
    log.debug(WebSocketStompConstant.LOG_START_RESOLVE_ORIGINS);
    if (Objects.isNull(properties)) {
      final String[] defaults = buildDefaultAllowedOriginPatterns();
      log.debug(WebSocketStompConstant.LOG_FINISH_RESOLVE_ORIGINS, defaults.length);
      return defaults;
    }
    final SecurityPolicyProperties sec = properties.getSecurity();
    if (Objects.isNull(sec)) {
      final String[] defaults = buildDefaultAllowedOriginPatterns();
      log.debug(WebSocketStompConstant.LOG_FINISH_RESOLVE_ORIGINS, defaults.length);
      return defaults;
    }
    final String[] configured = splitOriginsCsv(sec.getWebsocketAllowedOriginPatterns());
    if (configured.length > CommonConstant.ZERO) {
      log.debug(WebSocketStompConstant.LOG_FINISH_RESOLVE_ORIGINS, configured.length);
      return configured;
    }
    final String[] defaults = buildDefaultAllowedOriginPatterns();
    log.debug(WebSocketStompConstant.LOG_FINISH_RESOLVE_ORIGINS, defaults.length);
    return defaults;
  }

  /**
   * Returns strict loopback-only default WebSocket allowed origin patterns.
   *
   * @return default loopback origin pattern array
   */
  public static String[] buildDefaultAllowedOriginPatterns() {
    return new String[] {
      WebSocketStompConstant.DEFAULT_LOCALHOST_ORIGIN,
      WebSocketStompConstant.DEFAULT_LOOPBACK_ORIGIN
    };
  }

  /** Splits comma-delimited origin patterns cleanly via {@link OriginPatternUtil}. */
  public static String[] splitOriginsCsv(final String csv) {
    return OriginPatternUtil.splitOriginsCsv(csv);
  }

  /**
   * Validates whether a WebSocket handshake request is authorized when framework security is
   * enabled, verifying active authentication, Bearer JWT headers, or {@code ?token=} parameter.
   *
   * @param request raw Spring {@code ServerHttpRequest} instance
   * @param properties bound framework properties
   * @param jwtHelper optional JWT validation helper
   * @return {@code true} when handshake may upgrade
   */
  public static boolean isHandshakeAuthorized(
      final Object request,
      final ControllerToApiProperties properties,
      final JwtTokenProviderHelper jwtHelper) {
    log.debug(WebSocketStompConstant.LOG_START_HANDSHAKE_AUTH);
    final boolean authorized = evaluateHandshakeAuthorization(request, properties, jwtHelper);
    log.debug(WebSocketStompConstant.LOG_FINISH_HANDSHAKE_AUTH, authorized);
    return authorized;
  }

  /**
   * Evaluates handshake authorization without emitting duplicate boundary log records.
   *
   * @param request raw Spring {@code ServerHttpRequest} instance
   * @param properties bound framework properties
   * @param jwtHelper optional JWT validation helper
   * @return {@code true} when handshake may upgrade
   */
  public static boolean evaluateHandshakeAuthorization(
      final Object request,
      final ControllerToApiProperties properties,
      final JwtTokenProviderHelper jwtHelper) {
    if (Objects.isNull(properties)) {
      return false;
    }
    final SecurityPolicyProperties sec = properties.getSecurity();
    if (Objects.isNull(sec)) {
      return false;
    }
    if (!sec.isEnabled()) {
      return true;
    }
    if (SecurityRuntimeBridge.isAuthenticated()) {
      return true;
    }
    final String headerToken = extractBearerFromUpgradeHeaders(request);
    if (Objects.nonNull(headerToken)) {
      return jwtHelper.validateToken(headerToken);
    }
    final String queryToken = extractTokenFromUpgradeQuery(request);
    if (Objects.isNull(queryToken)) {
      return false;
    }
    if (!sec.isWebsocketAllowQueryToken()) {
      log.warn(WebSocketStompConstant.LOG_WARN_WS_QUERY_TOKEN_REJECTED);
      return false;
    }
    return jwtHelper.validateToken(queryToken);
  }

  /**
   * Extracts Bearer JWT token from HTTP upgrade headers or query parameters reflectively.
   *
   * @param request raw Spring {@code ServerHttpRequest} instance
   * @return extracted JWT token or {@code null} when absent
   */
  public static String extractHandshakeJwt(final Object request) {
    if (Objects.isNull(request)) {
      return null;
    }
    final String headerToken = extractBearerFromUpgradeHeaders(request);
    if (Objects.nonNull(headerToken)) {
      return headerToken;
    }
    return extractTokenFromUpgradeQuery(request);
  }

  /**
   * Reads {@code Authorization: Bearer ...} from Spring {@code ServerHttpRequest#getHeaders()}.
   *
   * @param request raw Spring {@code ServerHttpRequest} instance
   * @return extracted Bearer token or {@code null} when absent
   */
  public static String extractBearerFromUpgradeHeaders(final Object request) {
    if (Objects.isNull(request)) {
      return null;
    }
    try {
      final Method getHeaders =
          ReflectionMetadataCacheUtil.resolveMethod(
              request.getClass(), WebSocketStompConstant.METHOD_GET_HEADERS);
      if (Objects.isNull(getHeaders)) {
        return null;
      }
      final Object headers = getHeaders.invoke(request);
      if (Objects.isNull(headers)) {
        return null;
      }
      final Method getFirst =
          ReflectionMetadataCacheUtil.resolveMethod(
              headers.getClass(), WebSocketStompConstant.METHOD_GET_FIRST, String.class);
      if (Objects.isNull(getFirst)) {
        return null;
      }
      final Object raw = getFirst.invoke(headers, HttpHeaderConstant.HEADER_AUTHORIZATION);
      if (!(raw instanceof String authHeader)) {
        return null;
      }
      if (!authHeader.startsWith(SecurityConstant.TOKEN_PREFIX_BEARER)) {
        return null;
      }
      return authHeader.substring(SecurityConstant.TOKEN_PREFIX_BEARER.length()).trim();
    } catch (final Exception ignored) {
      return null;
    }
  }

  /**
   * Extracts {@code token=} query parameter from {@code ServerHttpRequest#getURI()}.
   *
   * @param request raw Spring {@code ServerHttpRequest} instance
   * @return query token value or {@code null} when absent
   */
  public static String extractTokenFromUpgradeQuery(final Object request) {
    try {
      final Method getUri =
          ReflectionMetadataCacheUtil.resolveMethod(
              request.getClass(), WebSocketStompConstant.METHOD_GET_URI);
      if (Objects.isNull(getUri)) {
        return null;
      }
      final Object uriObj = getUri.invoke(request);
      if (!(uriObj instanceof java.net.URI uri)) {
        return null;
      }
      final String rawQuery = uri.getRawQuery();
      if (Objects.isNull(rawQuery)) {
        return null;
      }
      for (final String pair : rawQuery.split(CommonConstant.STR_SYMBOL_19)) {
        if (pair.startsWith(WebSocketStompConstant.QUERY_TOKEN_PREFIX)) {
          return pair.substring(WebSocketStompConstant.QUERY_TOKEN_PREFIX.length()).trim();
        }
      }
      return null;
    } catch (final Exception ignored) {
      return null;
    }
  }

  /** Attaches a dynamic proxy {@code HandshakeInterceptor} when spring-websocket is present. */
  public static void attachHandshakeInterceptorIfPresent(
      final Object registration,
      final ControllerToApiProperties properties,
      final JwtTokenProviderHelper jwtHelper) {
    WebSocketHandshakeInterceptorUtil.attachHandshakeInterceptorIfPresent(
        registration, properties, jwtHelper);
  }

  /** Registers a dynamic proxy {@code HandshakeInterceptor} array on STOMP. */
  public static boolean registerHandshakeInterceptorArray(
      final Object registration,
      final Method addInterceptors,
      final WebSocketHandshakeProxyRequestDto contextTemplate) {
    return WebSocketHandshakeInterceptorUtil.registerHandshakeInterceptorArray(
        registration, addInterceptors, contextTemplate);
  }

  /** Handles dynamic proxy invocations on {@code HandshakeInterceptor}. */
  public static Object handleInterceptorInvocation(final WebSocketHandshakeProxyRequestDto request) {
    return WebSocketHandshakeInterceptorUtil.handleInterceptorInvocation(request);
  }

  /**
   * Builds a pure Java dynamic proxy implementing {@code WebSocketMessageBrokerConfigurer}.
   */
  public static Object createMessageBrokerConfigurerProxy(final WebSocketStompConfig config) {
    return WebSocketStompConfigProxyUtil.createMessageBrokerConfigurerProxy(config);
  }

  /** Routes a dynamic {@code WebSocketMessageBrokerConfigurer} method call cleanly. */
  public static Object dispatchBrokerConfigurerCall(
      final WebSocketStompConfig config, final WebSocketHandshakeProxyRequestDto request) {
    return WebSocketStompConfigProxyUtil.dispatchBrokerConfigurerCall(config, request);
  }

  /** Handles standard {@link Object} methods on dynamic broker configurer proxies. */
  public static Object handleBrokerConfigurerObjectMethod(
      final Object proxy, final Method method, final Object[] args) {
    return WebSocketStompConfigProxyUtil.handleBrokerConfigurerObjectMethod(proxy, method, args);
  }

  /** Handles standard {@link Object} methods uniformly on dynamic WebSocket proxies. */
  public static Object handleProxyObjectMethod(
      final WebSocketHandshakeProxyRequestDto request, final String label) {
    return WebSocketStompConfigProxyUtil.handleProxyObjectMethod(request, label);
  }

  /** Dispatches configurer calls to {@link WebSocketStompConfig} or safe defaults. */
  public static Object handleBrokerConfigurerInvocation(
      final WebSocketStompConfig config, final Method method, final Object[] args) {
    return WebSocketStompConfigProxyUtil.handleBrokerConfigurerInvocation(config, method, args);
  }

  /** Safely extracts the first argument from a reflective proxy invocation array. */
  public static Object extractFirstArgument(final Object[] args) {
    return WebSocketStompConfigProxyUtil.extractFirstArgument(args);
  }
}
