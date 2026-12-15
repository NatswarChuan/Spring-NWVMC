package io.github.natswarchuan.core.bridge;

import io.github.natswarchuan.common.constant.BridgeConstant;
import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.common.constant.HttpHeaderConstant;
import io.github.natswarchuan.common.constant.SecurityConstant;
import io.github.natswarchuan.common.util.MethodHandleCacheUtil;
import io.github.natswarchuan.common.util.ReflectionMetadataCacheUtil;
import io.github.natswarchuan.config.properties.ControllerToApiProperties;
import io.github.natswarchuan.config.properties.SecurityPolicyProperties;
import io.github.natswarchuan.exception.InvalidConfigurationException;
import io.github.natswarchuan.module.realtime.websocket.util.WebSocketSecurityUtil;
import java.util.List;
import java.util.Objects;
import lombok.extern.slf4j.Slf4j;

/**
 * Pure Java reflection bridge dedicated to constructing CORS configuration beans from framework
 * properties without adding Spring Web imports.
 *
 * @author NatswarChuan
 * @version 0.1.3
 * @since 2026-12-15
 */
@Slf4j
public final class SecurityCorsConfigBridge {

  private SecurityCorsConfigBridge() {
    throw new UnsupportedOperationException(CommonConstant.MSG_UTILITY_CLASS);
  }

  /**
   * Reflectively initializes the Cross-Origin Resource Sharing (CORS) configuration source using
   * configured origin patterns from {@link ControllerToApiProperties}.
   *
   * @param properties bound framework properties (nullable; falls back to wildcard pattern)
   * @return configured CorsConfigurationSource instance
   */
  public static Object createCorsConfigurationSource(final ControllerToApiProperties properties) {
    try {
      final Class<?> corsConfigClass =
          ReflectionMetadataCacheUtil.resolveClass(BridgeConstant.CLASS_CORS_CONFIGURATION);
      final Object config = MethodHandleCacheUtil.resolveConstructorHandle(corsConfigClass).invoke();
      applyCorsPolicyHeadersAndMethods(corsConfigClass, config, properties);
      return registerCorsConfigurationSource(corsConfigClass, config);
    } catch (final Throwable ex) {
      log.error(CommonConstant.STR_REFLECTIVE_CREATE_CORS_CONFIGURATION, ex.getMessage(), ex);
      throw new InvalidConfigurationException(
          SecurityConstant.ERR_INVALID_CONFIGURATION, ex.getMessage());
    }
  }

  /**
   * Populates allowed origin patterns, HTTP methods, headers, and preflight max-age on {@code
   * CorsConfiguration}.
   *
   * @param corsConfigClass resolved {@code CorsConfiguration} class
   * @param config instantiated {@code CorsConfiguration} instance
   * @param properties bound framework configuration properties
   * @throws Throwable if reflective method handle invocation fails
   */
  public static void applyCorsPolicyHeadersAndMethods(
      final Class<?> corsConfigClass,
      final Object config,
      final ControllerToApiProperties properties)
      throws Throwable {
    MethodHandleCacheUtil.resolveMethodHandle(
            corsConfigClass, CommonConstant.STR_SET_ALLOWED_ORIGIN_PATTERNS, List.class)
        .invoke(config, resolveCorsOriginPatterns(properties));
    MethodHandleCacheUtil.resolveMethodHandle(
            corsConfigClass, CommonConstant.STR_SET_ALLOWED_METHODS, List.class)
        .invoke(
            config,
            List.of(
                CommonConstant.HTTP_METHOD_GET,
                CommonConstant.HTTP_METHOD_POST,
                CommonConstant.HTTP_METHOD_PUT,
                CommonConstant.HTTP_METHOD_PATCH,
                CommonConstant.HTTP_METHOD_DELETE,
                CommonConstant.HTTP_METHOD_OPTIONS));
    applyCorsAllowedAndExposedHeaders(corsConfigClass, config);
    MethodHandleCacheUtil.resolveMethodHandle(
            corsConfigClass, CommonConstant.STR_SET_MAX_AGE, Long.class)
        .invoke(config, SecurityConstant.CORS_MAX_AGE_SECONDS);
  }

  /**
   * Configures allowed request headers and exposed response headers on {@code CorsConfiguration}.
   *
   * @param corsConfigClass resolved {@code CorsConfiguration} class
   * @param config instantiated {@code CorsConfiguration} instance
   * @throws Throwable if reflective method handle invocation fails
   */
  public static void applyCorsAllowedAndExposedHeaders(
      final Class<?> corsConfigClass, final Object config) throws Throwable {
    MethodHandleCacheUtil.resolveMethodHandle(
            corsConfigClass, CommonConstant.STR_SET_ALLOWED_HEADERS, List.class)
        .invoke(
            config,
            List.of(
                HttpHeaderConstant.HEADER_TRACE_ID,
                HttpHeaderConstant.HEADER_FORWARDED_FOR,
                HttpHeaderConstant.HEADER_USER_AGENT,
                SecurityConstant.HEADER_RETRY_AFTER,
                HttpHeaderConstant.HEADER_CONTENT_TYPE,
                HttpHeaderConstant.HEADER_AUTHORIZATION,
                HttpHeaderConstant.HEADER_ACCEPT,
                HttpHeaderConstant.HEADER_ACCEPT_LANGUAGE,
                HttpHeaderConstant.HEADER_CUSTOM_LANGUAGE,
                HttpHeaderConstant.HEADER_ORIGIN,
                HttpHeaderConstant.HEADER_REQUESTED_WITH,
                HttpHeaderConstant.HEADER_IDEMPOTENCY_KEY,
                HttpHeaderConstant.HEADER_X_IDEMPOTENCY_KEY,
                HttpHeaderConstant.HEADER_TENANT_ID,
                HttpHeaderConstant.HEADER_W3C_TRACEPARENT,
                HttpHeaderConstant.HEADER_W3C_TRACESTATE));
    MethodHandleCacheUtil.resolveMethodHandle(
            corsConfigClass, CommonConstant.STR_SET_EXPOSED_HEADERS, List.class)
        .invoke(
            config,
            List.of(
                HttpHeaderConstant.HEADER_TRACE_ID,
                SecurityConstant.HEADER_RETRY_AFTER,
                HttpHeaderConstant.HEADER_W3C_TRACEPARENT));
  }

  /**
   * Registers the populated {@code CorsConfiguration} against all paths in {@code
   * UrlBasedCorsConfigurationSource}.
   *
   * @param corsConfigClass resolved {@code CorsConfiguration} class
   * @param config populated {@code CorsConfiguration} instance
   * @return configured {@code UrlBasedCorsConfigurationSource} instance
   * @throws Throwable if reflective method handle invocation fails
   */
  public static Object registerCorsConfigurationSource(
      final Class<?> corsConfigClass, final Object config) throws Throwable {
    final Class<?> sourceClass =
        ReflectionMetadataCacheUtil.resolveClass(BridgeConstant.CLASS_URL_BASED_CORS_SOURCE);
    final Object source = MethodHandleCacheUtil.resolveConstructorHandle(sourceClass).invoke();
    MethodHandleCacheUtil.resolveMethodHandle(
            sourceClass,
            CommonConstant.STR_REGISTER_CORS_CONFIGURATION,
            String.class,
            corsConfigClass)
        .invoke(source, SecurityConstant.CORS_PATH_ALL, config);
    return source;
  }

  /**
   * Resolves configured CORS allowed origin patterns from properties or defaults to wildcard.
   *
   * @param properties framework configuration properties (nullable)
   * @return non-empty immutable list of origin patterns
   */
  public static List<String> resolveCorsOriginPatterns(final ControllerToApiProperties properties) {
    if (Objects.isNull(properties)) {
      return List.of(SecurityConstant.CORS_ALLOWED_ORIGIN_PATTERN_ALL);
    }
    final SecurityPolicyProperties security = properties.getSecurity();
    if (Objects.isNull(security)) {
      return List.of(SecurityConstant.CORS_ALLOWED_ORIGIN_PATTERN_ALL);
    }
    final String[] configured =
        WebSocketSecurityUtil.splitOriginsCsv(security.getCorsAllowedOriginPatterns());
    if (configured.length > CommonConstant.ZERO) {
      return List.of(configured);
    }
    return List.of(SecurityConstant.CORS_ALLOWED_ORIGIN_PATTERN_ALL);
  }
}
