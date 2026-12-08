package io.github.natswarchuan.module.realtime.websocket.util;

import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.common.constant.HttpHeaderConstant;
import io.github.natswarchuan.common.constant.SecurityConstant;
import io.github.natswarchuan.common.util.ReflectionMetadataCacheUtil;
import io.github.natswarchuan.config.properties.ControllerToApiProperties;
import io.github.natswarchuan.config.properties.SecurityPolicyProperties;
import io.github.natswarchuan.core.bridge.SecurityRuntimeBridge;
import io.github.natswarchuan.module.realtime.websocket.constant.WebSocketStompConstant;
import io.github.natswarchuan.module.security.helper.JwtTokenProviderHelper;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * Pure Java WebSocket STOMP security helper resolving non-wildcard allowed origins and enforcing
 * authenticated JWT/Origin handshake validation when Spring WebSocket APIs are present.
 *
 * @author NatswarChuan
 * @version 0.1.2
 * @since 2026-12-08
 */
public final class WebSocketSecurityUtil {

  private WebSocketSecurityUtil() {
    throw new UnsupportedOperationException(CommonConstant.MSG_UTILITY_CLASS);
  }

  /**
   * Resolves configured allowed origin patterns for STOMP WebSocket handshakes, avoiding blind
   * {@code *} wildcards when explicit patterns or CORS allowlists are available.
   *
   * @param properties framework configuration properties
   * @return non-empty allowed origin pattern array
   */
  public static String[] resolveAllowedOriginPatterns(final ControllerToApiProperties properties) {
    if (Objects.nonNull(properties)) {
      final SecurityPolicyProperties sec = properties.getSecurity();
      if (Objects.nonNull(sec)) {
        final String[] configured = splitOriginsCsv(sec.getWebsocketAllowedOriginPatterns());
        if (configured.length > CommonConstant.ZERO) {
          return configured;
        }
      }
    }
    return new String[] {
      WebSocketStompConstant.DEFAULT_LOCALHOST_ORIGIN,
      WebSocketStompConstant.DEFAULT_LOOPBACK_ORIGIN
    };
  }

  /** Splits comma-delimited origin patterns trimming blank segments cleanly. */
  public static String[] splitOriginsCsv(final String csv) {
    if (Objects.isNull(csv)) {
      return new String[CommonConstant.ZERO];
    }
    if (csv.isBlank()) {
      return new String[CommonConstant.ZERO];
    }
    final List<String> parsed = new ArrayList<>();
    for (final String token : csv.split(CommonConstant.COMMA_SEPARATOR)) {
      final String trimmed = token.trim();
      if (!trimmed.isEmpty()) {
        parsed.add(trimmed);
      }
    }
    return parsed.toArray(new String[CommonConstant.ZERO]);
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
    if (Objects.isNull(properties)) {
      return true;
    }
    final SecurityPolicyProperties sec = properties.getSecurity();
    if (Objects.isNull(sec)) {
      return true;
    }
    if (!sec.isEnabled()) {
      return true;
    }
    if (SecurityRuntimeBridge.isAuthenticated()) {
      return true;
    }
    final String token = extractHandshakeJwt(request);
    if (Objects.isNull(token)) {
      return false;
    }
    if (Objects.isNull(jwtHelper)) {
      return false;
    }
    return jwtHelper.validateToken(token);
  }

  /** Extracts Bearer JWT token from HTTP upgrade headers or query parameters reflectively. */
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

  /** Reads {@code Authorization: Bearer ...} from Spring {@code ServerHttpRequest#getHeaders()}. */
  public static String extractBearerFromUpgradeHeaders(final Object request) {
    try {
      final Method getHeaders =
          ReflectionMetadataCacheUtil.resolveMethod(
              request.getClass(), WebSocketStompConstant.METHOD_GET_HEADERS);
      if (Objects.isNull(getHeaders)) {
        return null;
      }
      final Object headers = getHeaders.invoke(request);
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

  /** Extracts {@code token=} query parameter from {@code ServerHttpRequest#getURI()}. */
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
    final Class<?> interceptorClass =
        ReflectionMetadataCacheUtil.resolveClass(WebSocketStompConstant.CLASS_HANDSHAKE_INTERCEPTOR);
    if (Objects.isNull(interceptorClass)) {
      return;
    }
    final Class<?> arrayClass = java.lang.reflect.Array.newInstance(interceptorClass, 0).getClass();
    final Method addInterceptors =
        ReflectionMetadataCacheUtil.resolveMethod(
            registration.getClass(), WebSocketStompConstant.METHOD_ADD_INTERCEPTORS, arrayClass);
    if (Objects.isNull(addInterceptors)) {
      return;
    }
    try {
      final Object proxy =
          Proxy.newProxyInstance(
              interceptorClass.getClassLoader(),
              new Class<?>[] {interceptorClass},
              (p, method, args) -> handleInterceptorInvocation(method, args, properties, jwtHelper));
      final Object typedArray = java.lang.reflect.Array.newInstance(interceptorClass, 1);
      java.lang.reflect.Array.set(typedArray, CommonConstant.ZERO, proxy);
      addInterceptors.invoke(registration, typedArray);
    } catch (final Exception ignored) {
      return;
    }
  }

  /** Handles dynamic proxy invocations on {@code HandshakeInterceptor}. */
  public static Object handleInterceptorInvocation(
      final Method method,
      final Object[] args,
      final ControllerToApiProperties properties,
      final JwtTokenProviderHelper jwtHelper) {
    if (Objects.equals(method.getName(), WebSocketStompConstant.METHOD_BEFORE_HANDSHAKE)) {
      final Object req = args.length > CommonConstant.ZERO ? args[CommonConstant.ZERO] : null;
      return Boolean.valueOf(isHandshakeAuthorized(req, properties, jwtHelper));
    }
    return null;
  }
}
