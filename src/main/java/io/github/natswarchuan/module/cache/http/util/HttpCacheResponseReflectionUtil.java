package io.github.natswarchuan.module.cache.http.util;

import io.github.natswarchuan.common.constant.BridgeConstant;
import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.common.constant.StandardHttpStatus;
import io.github.natswarchuan.common.response.ApiResponse;
import io.github.natswarchuan.common.util.MethodHandleCacheUtil;
import io.github.natswarchuan.common.util.ReflectionMetadataCacheUtil;
import io.github.natswarchuan.core.bridge.SpringRuntimeBridge;
import io.github.natswarchuan.module.cache.http.constant.HttpCacheConstant;
import java.lang.invoke.MethodHandle;
import java.lang.reflect.Constructor;
import java.lang.reflect.Method;
import java.util.HashMap;
import java.util.Map;
import java.util.Objects;
import lombok.extern.slf4j.Slf4j;

/**
 * Pure Java O(1) cached reflection utility for inspecting and enriching HTTP response objects with
 * caching headers ({@code ETag} and {@code Cache-Control}).
 *
 * @author NatswarChuan
 * @version 0.0.1
 * @since 2026-11-14
 */
@Slf4j
public final class HttpCacheResponseReflectionUtil {

  private HttpCacheResponseReflectionUtil() {
    throw new UnsupportedOperationException(CommonConstant.MSG_UTILITY_CLASS);
  }

  /**
   * Extracts the response body payload from a response entity reflectively using cached metadata.
   *
   * @param response response instance
   * @return extracted payload body, or the original response object if extraction fails
   */
  public static Object extractPayloadFromBody(final Object response) {
    if (Objects.isNull(response)) {
      return null;
    }
    final MethodHandle getBody =
        MethodHandleCacheUtil.resolveMethodHandle(response.getClass(), CommonConstant.STR_GET_BODY);
    if (Objects.isNull(getBody)) {
      return response;
    }
    try {
      return extractDeterministicHashTarget(getBody.invoke(response));
    } catch (final Throwable ex) {
      return extractDeterministicHashTarget(response);
    }
  }

  /**
   * Unwraps {@link ApiResponse} envelopes to their deterministic {@code data} payload so
   * per-request random {@code traceId} and {@code timestamp} metadata never invalidate weak ETags.
   *
   * @param body extracted response body
   * @return deterministic hash target
   */
  public static Object extractDeterministicHashTarget(final Object body) {
    if (body instanceof ApiResponse<?> apiResponse) {
      return apiResponse.getData();
    }
    return body;
  }

  /** Resolves the incoming {@code If-None-Match} HTTP header value using cached reflection lookups. */
  public static String resolveIfNoneMatchHeader() {
    return resolveRequestHeader(HttpCacheConstant.HEADER_IF_NONE_MATCH);
  }

  /** Resolves any named HTTP request header via cached reflection lookups, or {@code null}. */
  public static String resolveRequestHeader(final String headerName) {
    final Object attrs = SpringRuntimeBridge.getCurrentRequestAttributes();
    if (Objects.isNull(attrs)) {
      return null;
    }
    final MethodHandle getReq =
        MethodHandleCacheUtil.resolveMethodHandle(attrs.getClass(), CommonConstant.STR_GET_REQUEST);
    if (Objects.isNull(getReq)) {
      return null;
    }
    try {
      final Object req = getReq.invoke(attrs);
      if (Objects.isNull(req)) {
        return null;
      }
      final MethodHandle getHeader =
          MethodHandleCacheUtil.resolveMethodHandle(
              req.getClass(), CommonConstant.STR_GET_HEADER, String.class);
      if (Objects.isNull(getHeader)) {
        return null;
      }
      return (String) getHeader.invoke(req, headerName);
    } catch (final Throwable ex) {
      log.debug(CommonConstant.STR_FAILED_TO_RESOLVE_IF_NONE_MATCH_HEAD, ex.getMessage(), ex);
      return null;
    }
  }

  /**
   * Resolves the current request URI path reflectively using cached method metadata.
   *
   * @return URI path or empty string
   */
  public static String resolveRequestUri() {
    final Object attrs = SpringRuntimeBridge.getCurrentRequestAttributes();
    if (Objects.isNull(attrs)) {
      return CommonConstant.EMPTY_STRING;
    }
    final MethodHandle getReq =
        MethodHandleCacheUtil.resolveMethodHandle(attrs.getClass(), CommonConstant.STR_GET_REQUEST);
    if (Objects.isNull(getReq)) {
      return CommonConstant.EMPTY_STRING;
    }
    try {
      final Object req = getReq.invoke(attrs);
      if (Objects.isNull(req)) {
        return CommonConstant.EMPTY_STRING;
      }
      final MethodHandle getUri =
          MethodHandleCacheUtil.resolveMethodHandle(
              req.getClass(), CommonConstant.STR_GET_REQUEST_URI);
      if (Objects.isNull(getUri)) {
        return CommonConstant.EMPTY_STRING;
      }
      return (String) getUri.invoke(req);
    } catch (final Throwable ex) {
      return CommonConstant.EMPTY_STRING;
    }
  }

  /**
   * Reflectively constructs an HTTP 304 Not Modified response carrying {@code ETag} and
   * {@code Cache-Control} headers.
   *
   * @param eTag computed entity tag
   * @param cacheControl formatted Cache-Control directive
   * @return ResponseEntity instance
   */
  public static Object buildNotModifiedResponse(final String eTag, final String cacheControl) {
    final Map<String, String> headers = new HashMap<>(4);
    if (Objects.nonNull(eTag)) {
      headers.put(HttpCacheConstant.HEADER_ETAG, eTag);
    }
    headers.put(HttpCacheConstant.HEADER_CACHE_CONTROL, cacheControl);
    headers.put(
        HttpCacheConstant.HEADER_VARY,
        HttpCacheConstant.VALUE_VARY_AUTH_TENANT);
    return SpringRuntimeBridge.createResponseEntityWithHeaders(
        StandardHttpStatus.NOT_MODIFIED.getCode(), headers, null);
  }

  /**
   * Reflectively constructs an enriched ResponseEntity attaching {@code ETag} and
   * {@code Cache-Control} headers via L1 cached class/method/constructor lookups.
   *
   * @param originalResponse original response entity
   * @param eTag computed entity tag
   * @param cacheControl formatted Cache-Control directive
   * @return enriched response object, or original response on fallback
   */
  public static Object buildEnrichedResponse(
      final Object originalResponse, final String eTag, final String cacheControl) {
    try {
      final Class<?> respClass = originalResponse.getClass();
      final Object body =
          MethodHandleCacheUtil.resolveMethodHandle(respClass, CommonConstant.STR_GET_BODY)
              .invoke(originalResponse);
      final Object status =
          MethodHandleCacheUtil.resolveMethodHandle(respClass, CommonConstant.STR_GET_STATUS_CODE)
              .invoke(originalResponse);
      final Object originalHeaders =
          MethodHandleCacheUtil.resolveMethodHandle(respClass, CommonConstant.STR_GET_HEADERS)
              .invoke(originalResponse);
      final Object headers = buildEnrichedHeaders(originalHeaders, eTag, cacheControl);
      final MethodHandle entityCtorHandle = resolveResponseEntityConstructorHandle();
      if (Objects.isNull(entityCtorHandle)) {
        return originalResponse;
      }
      return entityCtorHandle.invoke(body, headers, status);
    } catch (final Throwable ex) {
      log.debug(CommonConstant.STR_RESPONSE_ENTITY_CACHE_HEADERS_ATTACH, ex.getMessage(), ex);
      return originalResponse;
    }
  }

  /**
   * Clones original HTTP headers and attaches {@code ETag} and {@code Cache-Control} headers.
   *
   * @param originalHeaders source HTTP headers instance
   * @param eTag entity tag value
   * @param cacheControl cache control directive
   * @return new HTTP headers object
   * @throws Throwable when reflective header construction fails
   */
  public static Object buildEnrichedHeaders(
      final Object originalHeaders, final String eTag, final String cacheControl)
      throws Throwable {
    final Class<?> headersClass =
        ReflectionMetadataCacheUtil.resolveClass(BridgeConstant.CLASS_HTTP_HEADERS);
    final Object headers =
        MethodHandleCacheUtil.resolveConstructorHandle(headersClass).invoke();
    MethodHandleCacheUtil.resolveMethodHandle(
            headersClass, CommonConstant.STR_PUT_ALL, Map.class)
        .invoke(headers, originalHeaders);
    final MethodHandle setHandle =
        MethodHandleCacheUtil.resolveMethodHandle(
            headersClass, CommonConstant.SETTER_PREFIX, String.class, String.class);
    if (Objects.nonNull(eTag)) {
      setHandle.invoke(headers, HttpCacheConstant.HEADER_ETAG, eTag);
    }
    setHandle.invoke(headers, HttpCacheConstant.HEADER_CACHE_CONTROL, cacheControl);
    final String mergedVary =
        HttpVaryHeaderUtil.mergeVaryHeaderPreservingExisting(headersClass, headers);
    setHandle.invoke(headers, HttpCacheConstant.HEADER_VARY, mergedVary);
    return headers;
  }

  /**
   * Resolves the 3-argument constructor {@link MethodHandle} for {@code ResponseEntity(body,
   * headers, statusCode)}.
   *
   * @return cached constructor {@link MethodHandle} or {@code null}
   */
  public static MethodHandle resolveResponseEntityConstructorHandle() {
    final Class<?> entityClass =
        ReflectionMetadataCacheUtil.resolveClass(BridgeConstant.CLASS_RESPONSE_ENTITY);
    final Class<?> multiValueMapClass =
        ReflectionMetadataCacheUtil.resolveClass(BridgeConstant.CLASS_MULTI_VALUE_MAP);
    final Class<?> httpStatusCodeClass =
        ReflectionMetadataCacheUtil.resolveClass(BridgeConstant.CLASS_HTTP_STATUS_CODE);
    return MethodHandleCacheUtil.resolveConstructorHandle(
        entityClass, Object.class, multiValueMapClass, httpStatusCodeClass);
  }

  /**
   * Resolves the 3-argument constructor for {@code ResponseEntity(body, headers, statusCode)}.
   *
   * @return cached constructor or null
   */
  public static Constructor<?> resolveResponseEntityConstructor() {
    final Class<?> entityClass =
        ReflectionMetadataCacheUtil.resolveClass(BridgeConstant.CLASS_RESPONSE_ENTITY);
    final Class<?> multiValueMapClass =
        ReflectionMetadataCacheUtil.resolveClass(BridgeConstant.CLASS_MULTI_VALUE_MAP);
    final Class<?> httpStatusCodeClass =
        ReflectionMetadataCacheUtil.resolveClass(BridgeConstant.CLASS_HTTP_STATUS_CODE);
    return ReflectionMetadataCacheUtil.resolveConstructor(
        entityClass, Object.class, multiValueMapClass, httpStatusCodeClass);
  }

  /** Returns {@code true} when {@code responseEntity} carries an HTTP 4xx or 5xx status code. */
  public static boolean isErrorHttpResponse(final Object responseEntity) {
    final MethodHandle getCode =
        MethodHandleCacheUtil.resolveMethodHandle(
            responseEntity.getClass(), CommonConstant.STR_GET_STATUS_CODE);
    if (Objects.isNull(getCode)) {
      return false;
    }
    try {
      final Object statusObj = getCode.invoke(responseEntity);
      if (Objects.isNull(statusObj)) {
        return false;
      }
      final MethodHandle valueHandle =
          MethodHandleCacheUtil.resolveMethodHandle(statusObj.getClass(), CommonConstant.STR_VALUE);
      if (Objects.isNull(valueHandle)) {
        return false;
      }
      final Object code = valueHandle.invoke(statusObj);
      if (code instanceof Integer intCode) {
        return intCode >= StandardHttpStatus.BAD_REQUEST.value();
      }
      return false;
    } catch (final Throwable ignored) {
      return false;
    }
  }
}

