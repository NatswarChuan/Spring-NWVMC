package io.github.natswarchuan.module.cache.http.helper;

import com.fasterxml.jackson.databind.ObjectMapper;
import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.common.util.DynamicResponseUtil;
import io.github.natswarchuan.core.annotation.AutoComponent;
import io.github.natswarchuan.core.proxy.util.ControllerProxyObjectUtil;
import io.github.natswarchuan.module.cache.http.annotation.HttpCacheable;
import io.github.natswarchuan.module.cache.http.constant.HttpCacheConstant;
import io.github.natswarchuan.module.cache.http.dto.HttpCacheEvaluationResultDto;
import io.github.natswarchuan.module.cache.http.util.HttpCacheResponseReflectionUtil;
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

  /**
   * Initializes helper without metrics tracking for isolated unit tests.
   *
   * @param objectMapper Jackson JSON mapper
   */
  public HttpCacheEvaluatorHelper(final ObjectMapper objectMapper) {
    this(objectMapper, null);
  }

  /**
   * Initializes helper with Jackson mapper and Micrometer metrics tracking.
   *
   * @param objectMapper Jackson JSON mapper
   * @param metricsHelper observability metrics helper
   */
  public HttpCacheEvaluatorHelper(
      final ObjectMapper objectMapper, final DynamicEntityMetricsHelper metricsHelper) {
    this.objectMapper = objectMapper;
    this.metricsHelper = metricsHelper;
  }

  /**
   * Computes an RFC 7232 weak ETag based on payload SHA-256 digest.
   *
   * @param payload response body object
   * @return weak ETag string (e.g. W/"a1b2c3d4...")
   */
  public String computePayloadHash(final Object payload) {
    if (Objects.isNull(payload)) {
      return HttpCacheConstant.PREFIX_WEAK_ETAG + CommonConstant.STR_NULL + HttpCacheConstant.SUFFIX_ETAG;
    }
    try {
      final byte[] serializedBytes = serializePayload(payload);
      final MessageDigest digest = MessageDigest.getInstance(HttpCacheConstant.HASH_ALGORITHM);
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

  /**
   * Serializes the payload safely into UTF-8 bytes for hashing.
   *
   * @param payload response body
   * @return byte array representation
   */
  public byte[] serializePayload(final Object payload) {
    try {
      if (payload instanceof String stringPayload) {
        return stringPayload.getBytes(StandardCharsets.UTF_8);
      }
      return objectMapper.writeValueAsBytes(payload);
    } catch (final Exception ex) {
      return payload.toString().getBytes(StandardCharsets.UTF_8);
    }
  }

  /**
   * Formats the Cache-Control directive header string.
   *
   * @param cacheable annotation configuration
   * @return Cache-Control header value
   */
  public String buildCacheControlDirective(final HttpCacheable cacheable) {
    final StringBuilder builder = new StringBuilder();
    if (cacheable.isPrivate()) {
      builder.append(HttpCacheConstant.DIRECTIVE_PRIVATE);
    } else {
      builder.append(HttpCacheConstant.DIRECTIVE_PUBLIC);
    }
    builder.append(cacheable.maxAgeSeconds());
    if (cacheable.mustRevalidate()) {
      builder.append(HttpCacheConstant.DIRECTIVE_MUST_REVALIDATE);
    }
    return builder.toString();
  }

  /**
   * Evaluates if the incoming If-None-Match header matches the computed ETag.
   *
   * @param incomingHeader client header value
   * @param computedETag server computed entity tag
   * @return true if client cache is still fresh (HTTP 304)
   */
  public boolean isIfNoneMatchMatching(final String incomingHeader, final String computedETag) {
    if (Objects.isNull(incomingHeader)) {
      return false;
    }
    if (Objects.isNull(computedETag)) {
      return false;
    }
    final String trimmedIncoming = incomingHeader.trim();
    if (Objects.equals(trimmedIncoming, CommonConstant.STR_SYMBOL_15)) {
      return true;
    }
    if (Objects.equals(trimmedIncoming, computedETag)) {
      return true;
    }
    final String cleanIncoming = stripWeakPrefix(trimmedIncoming);
    final String cleanComputed = stripWeakPrefix(computedETag);
    return Objects.equals(cleanIncoming, cleanComputed);
  }

  /**
   * Strips weak ETag prefix and enclosing quotes for comparison.
   *
   * @param rawTag raw ETag
   * @return normalized hash string
   */
  public String stripWeakPrefix(final String rawTag) {
    String tag = rawTag;
    if (tag.startsWith(CommonConstant.STR_W)) {
      tag = tag.substring(CommonConstant.THREE);
    }
    if (tag.startsWith(CommonConstant.STR_SYMBOL_8)) {
      tag = tag.substring(CommonConstant.ONE);
    }
    if (tag.endsWith(CommonConstant.STR_SYMBOL_8)) {
      tag = tag.substring(CommonConstant.ZERO, tag.length() - CommonConstant.ONE);
    }
    return tag;
  }

  /**
   * Evaluates the full caching logic for an endpoint execution.
   *
   * @param cacheable annotation descriptor
   * @param incomingIfNoneMatch client header value
   * @param payload response body
   * @return evaluation result
   */
  public HttpCacheEvaluationResultDto evaluateCache(
      final HttpCacheable cacheable,
      final String incomingIfNoneMatch,
      final Object payload) {

    final String eTag = computePayloadHash(payload);
    final String cacheControl = buildCacheControlDirective(cacheable);
    final boolean notModified = isIfNoneMatchMatching(incomingIfNoneMatch, eTag);

    return HttpCacheEvaluationResultDto.builder()
        .eTag(eTag)
        .cacheControl(cacheControl)
        .notModified(notModified)
        .build();
  }

  /**
   * Enriches an existing response with HTTP caching headers or converts to 304 Not Modified.
   *
   * @param <T> response type
   * @param cacheable annotation descriptor
   * @param originalResponse original response entity
   * @return enriched response or HTTP 304
   */
  @SuppressWarnings("unchecked")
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
      return applyHttpCaching(cacheable, result);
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
