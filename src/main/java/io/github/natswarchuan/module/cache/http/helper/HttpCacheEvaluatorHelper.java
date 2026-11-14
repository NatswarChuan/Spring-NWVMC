package io.github.natswarchuan.module.cache.http.helper;

import com.fasterxml.jackson.databind.ObjectMapper;
import io.github.natswarchuan.common.constant.BridgeConstant;
import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.common.constant.StandardHttpStatus;
import io.github.natswarchuan.core.annotation.AutoComponent;
import io.github.natswarchuan.core.bridge.SpringRuntimeBridge;
import io.github.natswarchuan.module.cache.http.annotation.HttpCacheable;
import io.github.natswarchuan.module.cache.http.constant.HttpCacheConstant;
import io.github.natswarchuan.module.cache.http.dto.HttpCacheEvaluationResultDto;
import java.lang.reflect.Method;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.Map;
import java.util.Objects;
import lombok.RequiredArgsConstructor;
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
@RequiredArgsConstructor
public final class HttpCacheEvaluatorHelper {

  private final ObjectMapper objectMapper;

  /**
   * Computes an RFC 7232 weak ETag based on payload SHA-256 digest.
   *
   * @param payload response body object
   * @return weak ETag string (e.g. W/"a1b2c3d4...")
   */
  public String computePayloadHash(final Object payload) {
    if (Objects.isNull(payload)) {
      return HttpCacheConstant.PREFIX_WEAK_ETAG + "null" + HttpCacheConstant.SUFFIX_ETAG;
    }
    try {
      final byte[] serializedBytes = serializePayload(payload);
      final MessageDigest digest = MessageDigest.getInstance(HttpCacheConstant.HASH_ALGORITHM);
      final byte[] hashBytes = digest.digest(serializedBytes);
      final String hex = HexFormat.of().formatHex(hashBytes);
      final String eTag = HttpCacheConstant.PREFIX_WEAK_ETAG + hex + HttpCacheConstant.SUFFIX_ETAG;
      log.debug(HttpCacheConstant.LOG_HASH_COMPUTED, eTag, payload.getClass().getSimpleName());
      return eTag;
    } catch (final NoSuchAlgorithmException ex) {
      log.error("Failed to compute ETag hash", ex);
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
    if (Objects.equals(trimmedIncoming, "*")) {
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
    if (tag.startsWith("W/\"")) {
      tag = tag.substring(CommonConstant.THREE);
    }
    if (tag.startsWith("\"")) {
      tag = tag.substring(CommonConstant.ONE);
    }
    if (tag.endsWith("\"")) {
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
    final Object body = extractPayloadFromBody(originalResponse);
    final String ifNoneMatch = resolveIfNoneMatchHeader();
    final HttpCacheEvaluationResultDto result = evaluateCache(cacheable, ifNoneMatch, body);

    if (result.isNotModified()) {
      log.info(HttpCacheConstant.LOG_CACHE_HIT, result.getETag(), resolveRequestUri());
      return (T) buildNotModifiedResponse(result.getETag(), result.getCacheControl());
    }

    log.info(HttpCacheConstant.LOG_CACHE_ATTACHED, result.getETag(), result.getCacheControl(), resolveRequestUri());
    return (T) buildEnrichedResponse(originalResponse, result.getETag(), result.getCacheControl());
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
    if (!result.getClass().getName().contains("ResponseEntity")) {
      return result;
    }
    final HttpCacheable cacheable = resolveEffectiveHttpCacheable(controllerInterface, method);
    if (Objects.isNull(cacheable)) {
      return result;
    }
    return applyHttpCaching(cacheable, result);
  }

  /**
   * Extracts response body payload from response object reflectively.
   *
   * @param response response instance
   * @return extracted payload body
   */
  public Object extractPayloadFromBody(final Object response) {
    if (Objects.isNull(response)) {
      return null;
    }
    try {
      final Method getBody = response.getClass().getMethod("getBody");
      return getBody.invoke(response);
    } catch (final Exception ex) {
      return response;
    }
  }

  /**
   * Resolves incoming If-None-Match header value via reflection.
   *
   * @return header value or null
   */
  public String resolveIfNoneMatchHeader() {
    final Object attrs = SpringRuntimeBridge.getCurrentRequestAttributes();
    if (Objects.isNull(attrs)) {
      return null;
    }
    try {
      final Method getReq = attrs.getClass().getMethod("getRequest");
      final Object req = getReq.invoke(attrs);
      if (Objects.nonNull(req)) {
        final Method getHeader = req.getClass().getMethod("getHeader", String.class);
        return (String) getHeader.invoke(req, HttpCacheConstant.HEADER_IF_NONE_MATCH);
      }
    } catch (final Exception ex) {
      log.debug("Failed to resolve If-None-Match header: {}", ex.getMessage());
    }
    return null;
  }

  /**
   * Resolves current request URI path via reflection.
   *
   * @return URI path or empty
   */
  public String resolveRequestUri() {
    final Object attrs = SpringRuntimeBridge.getCurrentRequestAttributes();
    if (Objects.isNull(attrs)) {
      return "";
    }
    try {
      final Method getReq = attrs.getClass().getMethod("getRequest");
      final Object req = getReq.invoke(attrs);
      if (Objects.nonNull(req)) {
        final Method getUri = req.getClass().getMethod("getRequestURI");
        return (String) getUri.invoke(req);
      }
    } catch (final Exception ex) {
      return "";
    }
    return "";
  }

  /**
   * Reflectively builds HTTP 304 Not Modified ResponseEntity.
   *
   * @param eTag computed ETag
   * @param cacheControl Cache-Control header
   * @return ResponseEntity instance
   */
  public Object buildNotModifiedResponse(final String eTag, final String cacheControl) {
    final java.util.Map<String, String> headers = new java.util.HashMap<>();
    headers.put(HttpCacheConstant.HEADER_ETAG, eTag);
    headers.put(HttpCacheConstant.HEADER_CACHE_CONTROL, cacheControl);
    return SpringRuntimeBridge.createResponseEntityWithHeaders(
        StandardHttpStatus.NOT_MODIFIED.getCode(),
        headers,
        null);
  }

  /**
   * Reflectively builds enriched ResponseEntity with caching headers.
   *
   * @param originalResponse original response
   * @param eTag computed ETag
   * @param cacheControl Cache-Control header
   * @return enriched response object
   */
  public Object buildEnrichedResponse(final Object originalResponse, final String eTag, final String cacheControl) {
    try {
      final Method getBody = originalResponse.getClass().getMethod("getBody");
      final Object body = getBody.invoke(originalResponse);

      final Method getStatus = originalResponse.getClass().getMethod("getStatusCode");
      final Object status = getStatus.invoke(originalResponse);

      final Method getHeaders = originalResponse.getClass().getMethod("getHeaders");
      final Object originalHeaders = getHeaders.invoke(originalResponse);

      final Class<?> headersClass = Class.forName(BridgeConstant.CLASS_HTTP_HEADERS);
      final Object headers = headersClass.getConstructor().newInstance();
      final Method putAll = headersClass.getMethod("putAll", Map.class);
      putAll.invoke(headers, originalHeaders);

      final Method setMethod = headersClass.getMethod("set", String.class, String.class);
      setMethod.invoke(headers, HttpCacheConstant.HEADER_ETAG, eTag);
      setMethod.invoke(headers, HttpCacheConstant.HEADER_CACHE_CONTROL, cacheControl);

      final Class<?> entityClass = Class.forName(BridgeConstant.CLASS_RESPONSE_ENTITY);
      final Class<?> multiValuedMapClass = Class.forName(BridgeConstant.CLASS_MULTI_VALUE_MAP);
      final Class<?> httpStatusCodeClass = Class.forName(BridgeConstant.CLASS_HTTP_STATUS_CODE);

      return entityClass.getConstructor(Object.class, multiValuedMapClass, httpStatusCodeClass)
          .newInstance(body, headers, status);
    } catch (final Exception ex) {
      log.debug("ResponseEntity cache headers attachment failed: {}", ex.getMessage());
      return originalResponse;
    }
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
