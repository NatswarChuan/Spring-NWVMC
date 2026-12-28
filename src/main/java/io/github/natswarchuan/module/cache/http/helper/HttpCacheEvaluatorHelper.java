package io.github.natswarchuan.module.cache.http.helper;

import com.fasterxml.jackson.databind.ObjectMapper;
import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.common.util.DynamicResponseUtil;
import io.github.natswarchuan.core.annotation.AutoComponent;
import io.github.natswarchuan.core.bridge.SecurityRuntimeBridge;
import io.github.natswarchuan.core.proxy.util.ControllerProxyObjectUtil;
import io.github.natswarchuan.module.security.context.TenantContextHolder;
import io.github.natswarchuan.module.cache.http.annotation.HttpCacheable;
import io.github.natswarchuan.module.cache.http.constant.HttpCacheConstant;
import io.github.natswarchuan.module.cache.http.dto.HttpCacheEvaluationResultDto;
import io.github.natswarchuan.module.cache.http.util.HttpCacheResponseReflectionUtil;
import io.github.natswarchuan.module.cache.http.util.HttpEtagUtil;
import io.github.natswarchuan.module.metrics.helper.DynamicEntityMetricsHelper;
import java.lang.reflect.Method;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.Objects;
import lombok.extern.slf4j.Slf4j;

/**
 * Enterprise Helper managing HTTP caching directives, SHA-256 ETag generation, and conditional request evaluation.
 *
 * <p>Contains zero compile-time Spring Web imports, dynamically constructing responses via reflection.
 *
 * @author NatswarChuan
 * @version 0.0.1
 * @since 2026-11-07
 */
@Slf4j
@AutoComponent
public final class HttpCacheEvaluatorHelper {

  private final ObjectMapper objectMapper;
  private final DynamicEntityMetricsHelper metricsHelper;

  /** Initializes helper without metrics tracking for isolated unit tests. */
  public HttpCacheEvaluatorHelper(final ObjectMapper objectMapper) {
    this(objectMapper, null);
  }
  /** Initializes helper with Jackson mapper and Micrometer metrics tracking. */
  public HttpCacheEvaluatorHelper(
      final ObjectMapper objectMapper, final DynamicEntityMetricsHelper metricsHelper) {
    this.objectMapper = objectMapper;
    this.metricsHelper = metricsHelper;
  }
  /** Computes an RFC 7232 weak ETag based on payload SHA-256 digest. */
  public String computePayloadHash(final Object payload) {
    if (Objects.isNull(payload)) {
      return HttpCacheConstant.PREFIX_WEAK_ETAG + CommonConstant.STR_NULL + HttpCacheConstant.SUFFIX_ETAG;
    }
    try {
      final byte[] serializedBytes = serializePayload(payload);
      if (Objects.isNull(serializedBytes)) {
        return null;
      }
      final String identitySalt = resolveIdentityCacheSalt();
      final MessageDigest digest = MessageDigest.getInstance(HttpCacheConstant.HASH_ALGORITHM);
      digest.update(identitySalt.getBytes(StandardCharsets.UTF_8));
      final byte[] hashBytes = digest.digest(serializedBytes);
      final String hex = HttpCacheConstant.HEX_FORMATTER.formatHex(hashBytes);
      final String eTag = HttpCacheConstant.PREFIX_WEAK_ETAG + hex + HttpCacheConstant.SUFFIX_ETAG;
      log.debug(HttpCacheConstant.LOG_HASH_COMPUTED, eTag, payload.getClass().getSimpleName());
      return eTag;
    } catch (final NoSuchAlgorithmException ex) {
      log.error(CommonConstant.STR_FAILED_TO_COMPUTE_ETAG_HASH, ex);
      return HttpCacheConstant.PREFIX_WEAK_ETAG + payload.hashCode() + HttpCacheConstant.SUFFIX_ETAG;
    }
  }

  /** Resolves caller tenant, authority, roles, and Accept-Language salt mixed into ETags. */
  public String resolveIdentityCacheSalt() {
    final String tenant =
        Objects.requireNonNullElse(TenantContextHolder.getTenantId(), CommonConstant.EMPTY_STRING);
    final String principal =
        Objects.requireNonNullElse(
            SecurityRuntimeBridge.getCurrentPrincipal(), CommonConstant.EMPTY_STRING);
    final String roles =
        String.join(CommonConstant.COMMA_SEPARATOR, SecurityRuntimeBridge.getCurrentAuthorities());
    final String langHeader =
        HttpCacheResponseReflectionUtil.resolveRequestHeader(HttpCacheConstant.HEADER_ACCEPT_LANGUAGE);
    final String locale = resolveEffectiveLocaleSalt(langHeader);
    return tenant + CommonConstant.COLON_SEPARATOR + principal + CommonConstant.COLON_SEPARATOR
        + roles + CommonConstant.COLON_SEPARATOR + locale + CommonConstant.COLON_SEPARATOR;
  }

  /** Returns trimmed {@code Accept-Language} header or JVM default locale tag when absent. */
  public String resolveEffectiveLocaleSalt(final String acceptLanguageHeader) {
    if (Objects.isNull(acceptLanguageHeader)) {
      return java.util.Locale.getDefault().toLanguageTag();
    }
    final String trimmed = acceptLanguageHeader.trim();
    if (trimmed.isEmpty()) {
      return java.util.Locale.getDefault().toLanguageTag();
    }
    return trimmed;
  }

  /** Serializes payload safely into UTF-8 bytes for hashing, or {@code null} on failure. */
  public byte[] serializePayload(final Object payload) {
    try {
      if (payload instanceof String stringPayload) {
        return stringPayload.getBytes(StandardCharsets.UTF_8);
      }
      return objectMapper.writeValueAsBytes(payload);
    } catch (final Exception ex) {
      log.warn(CommonConstant.STR_FAILED_TO_COMPUTE_ETAG_HASH, ex);
      return null;
    }
  }

  /** Formats the Cache-Control directive header string via {@link HttpEtagUtil}. */
  public String buildCacheControlDirective(final HttpCacheable cacheable) {
    return HttpEtagUtil.buildCacheControlDirective(cacheable);
  }

  /** Evaluates comma-separated, wildcard, or weak {@code If-None-Match} tags cleanly. */
  public boolean isIfNoneMatchMatching(final String incomingHeader, final String computedETag) {
    return HttpEtagUtil.isIfNoneMatchMatching(incomingHeader, computedETag);
  }

  /** Strips weak ETag prefix and enclosing quotes for comparison via {@link HttpEtagUtil}. */
  public String stripWeakPrefix(final String rawTag) {
    return HttpEtagUtil.stripWeakPrefix(rawTag);
  }

  /** Evaluates the full caching logic for an endpoint execution. */
  public HttpCacheEvaluationResultDto evaluateCache(
      final HttpCacheable cacheable, final String incomingIfNoneMatch, final Object payload) {
    final String cacheControl = buildCacheControlDirective(cacheable);
    if (!cacheable.generateETag()) {
      return HttpCacheEvaluationResultDto.builder()
          .eTag(null)
          .cacheControl(cacheControl)
          .notModified(false)
          .build();
    }
    final String eTag = computePayloadHash(payload);
    final boolean notModified = isIfNoneMatchMatching(incomingIfNoneMatch, eTag);

    return HttpCacheEvaluationResultDto.builder()
        .eTag(eTag)
        .cacheControl(cacheControl)
        .notModified(notModified)
        .build();
  }

  /** Enriches response with HTTP caching headers or converts to 304 Not Modified. */
  @SuppressWarnings(CommonConstant.SUPPRESS_UNCHECKED)
  public <T> T applyHttpCaching(final HttpCacheable cacheable, final T originalResponse) {
    if (Objects.isNull(cacheable)) {
      return originalResponse;
    }
    if (Objects.isNull(originalResponse)) {
      return null;
    }
    final Object body = HttpCacheResponseReflectionUtil.extractPayloadFromBody(originalResponse);
    final String ifNoneMatch = HttpCacheResponseReflectionUtil.resolveIfNoneMatchHeader();
    final HttpCacheEvaluationResultDto result = evaluateCache(cacheable, ifNoneMatch, body);

    if (result.isNotModified()) {
      recordCacheOutcomeMetric(true);
      log.debug(
          HttpCacheConstant.LOG_CACHE_HIT,
          result.getETag(),
          HttpCacheResponseReflectionUtil.resolveRequestUri());
      return (T)
          HttpCacheResponseReflectionUtil.buildNotModifiedResponse(
              result.getETag(), result.getCacheControl());
    }
    recordCacheOutcomeMetric(false);
    log.debug(
        HttpCacheConstant.LOG_CACHE_ATTACHED,
        result.getETag(),
        result.getCacheControl(),
        HttpCacheResponseReflectionUtil.resolveRequestUri());
    return (T)
        HttpCacheResponseReflectionUtil.buildEnrichedResponse(
            originalResponse, result.getETag(), result.getCacheControl());
  }

  /**
   * Records HTTP ETag cache evaluation outcome when metrics tracking is active.
   *
   * @param hit {@code true} on 304 cache hit, {@code false} on miss
   */
  public void recordCacheOutcomeMetric(final boolean hit) {
    if (Objects.nonNull(metricsHelper)) {
      metricsHelper.recordHttpCacheOutcome(hit);
    }
  }

  /**
   * Resolves effective HttpCacheable and applies caching evaluation if present.
   *
   * @param controllerInterface interface class
   * @param method target method
   * @param result raw execution result
   * @return cached or enriched result
   */
  public Object applyHttpCacheIfConfigured(
      final Class<?> controllerInterface,
      final Method method,
      final Object result) {
    if (Objects.isNull(result)) {
      return null;
    }
    final HttpCacheable cacheable = resolveEffectiveHttpCacheable(controllerInterface, method);
    if (Objects.isNull(cacheable)) {
      return result;
    }
    if (result.getClass().getName().contains(CommonConstant.STR_RESPONSE_ENTITY)) {
      return applyHttpCacheIfNonError(cacheable, result);
    }
    if (!isCacheableReadOperation(method)) {
      return result;
    }
    final Object wrapped = DynamicResponseUtil.wrapInResponseEntityIfPresent(result);
    if (!wrapped.getClass().getName().contains(CommonConstant.STR_RESPONSE_ENTITY)) {
      return result;
    }
    return applyHttpCaching(cacheable, wrapped);
  }

  /** Applies HTTP cache headers only when {@code responseEntity} represents a non-error status. */
  public Object applyHttpCacheIfNonError(final HttpCacheable cacheable, final Object result) {
    if (isErrorHttpResponse(result)) {
      return result;
    }
    return applyHttpCaching(cacheable, result);
  }

  /**
   * Checks whether an endpoint method qualifies for HTTP ETag caching (explicitly annotated or a
   * standard read operation).
   *
   * @param method target controller method
   * @return {@code true} if HTTP caching should wrap the response
   */
  public boolean isCacheableReadOperation(final Method method) {
    if (Objects.isNull(method)) {
      return false;
    }
    if (method.isAnnotationPresent(HttpCacheable.class)) {
      return true;
    }
    return ControllerProxyObjectUtil.isReadMethod(method.getName());
  }

  /** Skips ETag/Cache-Control headers on 4xx/5xx responses so errors are never cached. */
  public boolean isErrorHttpResponse(final Object responseEntity) {
    return HttpCacheResponseReflectionUtil.isErrorHttpResponse(responseEntity);
  }

  /**
   * Resolves HttpCacheable annotation from method or interface level.
   *
   * @param controllerInterface controller interface
   * @param method target method
   * @return HttpCacheable instance or null
   */
  public HttpCacheable resolveEffectiveHttpCacheable(
      final Class<?> controllerInterface,
      final Method method) {
    if (method.isAnnotationPresent(HttpCacheable.class)) {
      return method.getAnnotation(HttpCacheable.class);
    }
    if (controllerInterface.isAnnotationPresent(HttpCacheable.class)) {
      return controllerInterface.getAnnotation(HttpCacheable.class);
    }
    return null;
  }
}
