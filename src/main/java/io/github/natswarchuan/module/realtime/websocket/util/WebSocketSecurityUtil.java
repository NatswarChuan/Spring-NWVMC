package io.github.natswarchuan.module.realtime.websocket.util;

import io.github.natswarchuan.common.constant.BridgeConstant;
import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.common.constant.HttpHeaderConstant;
import io.github.natswarchuan.common.constant.SecurityConstant;
import io.github.natswarchuan.common.util.ReflectionMetadataCacheUtil;
import io.github.natswarchuan.config.properties.ControllerToApiProperties;
import io.github.natswarchuan.config.properties.SecurityPolicyProperties;
import io.github.natswarchuan.core.bridge.SecurityRuntimeBridge;
import io.github.natswarchuan.core.proxy.util.ControllerProxyObjectUtil;
import io.github.natswarchuan.module.realtime.websocket.config.WebSocketStompConfig;
import io.github.natswarchuan.module.realtime.websocket.constant.WebSocketStompConstant;
import io.github.natswarchuan.module.realtime.websocket.dto.WebSocketHandshakeProxyRequestDto;
import io.github.natswarchuan.module.security.helper.JwtTokenProviderHelper;
import java.lang.reflect.Array;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.util.ArrayList;
import java.util.List;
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

  /**
   * Splits comma-delimited origin patterns while trimming blank segments cleanly.
   *
   * @param csv comma-separated allowed origin patterns
   * @return trimmed non-empty origin pattern array
   */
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
    final String token = extractHandshakeJwt(request);
    if (Objects.isNull(token)) {
      return false;
    }
    if (Objects.isNull(jwtHelper)) {
      return false;
    }
    return jwtHelper.validateToken(token);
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
        registerHandshakeInterceptorArray(
            registration, addInterceptors, contextTemplate);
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
    } catch (final Exception ignored) {
      return false;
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
      return handleProxyObjectMethod(request, WebSocketStompConstant.CLASS_HANDSHAKE_INTERCEPTOR);
    }
    if (Objects.equals(method.getName(), WebSocketStompConstant.METHOD_BEFORE_HANDSHAKE)) {
      final Object req = extractFirstArgument(request.getArgs());
      return Boolean.valueOf(
          isHandshakeAuthorized(req, request.getProperties(), request.getJwtHelper()));
    }
    return null;
  }

  /**
   * Builds a pure Java dynamic proxy implementing Spring's {@code WebSocketMessageBrokerConfigurer}
   * delegating STOMP endpoint registration and broker prefixes to {@link WebSocketStompConfig}.
   *
   * @param config framework WebSocket STOMP configuration component
   * @return proxy implementing {@code WebSocketMessageBrokerConfigurer}, or {@code null} if
   *     {@code spring-websocket} is absent from the classpath
   */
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

  /**
   * Routes a dynamic {@code WebSocketMessageBrokerConfigurer} method call cleanly.
   *
   * @param config target framework STOMP config
   * @param request bundled proxy, method, and arguments invocation request
   * @return method return value
   */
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

  /**
   * Handles standard {@link Object} methods ({@code hashCode}, {@code equals}, {@code toString}) on
   * dynamic {@code WebSocketMessageBrokerConfigurer} bean proxies so Spring post-processors using
   * hash-based registries do not trigger primitive unboxing {@code NullPointerException}.
   *
   * @param proxy dynamic configurer proxy instance
   * @param method invoked {@link Object} method
   * @param args invocation arguments
   * @return identity hash code, reference equality boolean, or symbolic proxy string
   */
  public static Object handleBrokerConfigurerObjectMethod(
      final Object proxy, final Method method, final Object[] args) {
    return handleProxyObjectMethod(
        WebSocketHandshakeProxyRequestDto.builder().proxy(proxy).method(method).args(args).build(),
        WebSocketStompConfig.class.getName());
  }

  /**
   * Handles standard {@link Object} methods uniformly on dynamic WebSocket proxies.
   *
   * @param request bundled proxy instance, {@link Object} method, and arguments
   * @param label string representation returned by {@code toString}
   * @return identity hash code, reference equality boolean, or symbolic proxy string
   */
  public static Object handleProxyObjectMethod(
      final WebSocketHandshakeProxyRequestDto request, final String label) {
    final Object proxy = request.getProxy();
    final String methodName = request.getMethod().getName();
    if (Objects.equals(methodName, CommonConstant.METHOD_EQUALS)) {
      return ControllerProxyObjectUtil.invokeProxyEquals(proxy, request.getArgs());
    }
    if (Objects.equals(methodName, CommonConstant.METHOD_TO_STRING)) {
      return label;
    }
    return Integer.valueOf(System.identityHashCode(proxy));
  }

  /**
   * Dispatches {@code WebSocketMessageBrokerConfigurer} proxy invocations to {@link
   * WebSocketStompConfig} or safe default interface behavior.
   *
   * @param config target framework STOMP config
   * @param method invoked configurer method
   * @param args invocation arguments
   * @return configurer return value ({@code Boolean.TRUE} for boolean defaults, else {@code null})
   */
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
    if (Objects.equals(method.getReturnType(), boolean.class)) {
      return Boolean.TRUE;
    }
    return null;
  }

  /**
   * Safely extracts the first argument from a reflective proxy invocation array.
   *
   * @param args raw argument array (nullable)
   * @return first element or {@code null} when absent
   */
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
