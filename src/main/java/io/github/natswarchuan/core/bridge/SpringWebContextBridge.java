package io.github.natswarchuan.core.bridge;

import io.github.natswarchuan.common.constant.BridgeConstant;
import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.common.constant.HttpHeaderConstant;
import io.github.natswarchuan.common.context.DynamicHttpRequest;
import io.github.natswarchuan.common.context.DynamicHttpResponse;
import io.github.natswarchuan.common.util.ReflectionMetadataCacheUtil;
import java.lang.reflect.Constructor;
import java.lang.reflect.Method;
import java.util.HashMap;
import java.util.Map;
import java.util.Objects;
import lombok.extern.slf4j.Slf4j;

/**
 * Pure Java reflection bridge resolving Spring Web {@code RequestContextHolder} attributes and
 * constructing host {@code ResponseEntity} instances without compile-time Spring imports.
 *
 * @author NatswarChuan
 * @version 0.0.1
 * @since 2026-11-15
 */
@Slf4j
public final class SpringWebContextBridge {

  private SpringWebContextBridge() {
    throw new UnsupportedOperationException(CommonConstant.MSG_UTILITY_CLASS);
  }

  /**
   * Resolves active HTTP servlet request from host RequestContextHolder via reflection.
   *
   * @return wrapped DynamicHttpRequest or {@code null} if outside HTTP request context
   */
  public static DynamicHttpRequest getCurrentHttpRequest() {
    final Object attrs = getCurrentRequestAttributes();
    if (Objects.isNull(attrs)) {
      return null;
    }
    try {
      final Method getReqMethod =
          ReflectionMetadataCacheUtil.resolveMethod(attrs.getClass(), CommonConstant.STR_GET_REQUEST);
      if (Objects.isNull(getReqMethod)) {
        return null;
      }
      final Object req = getReqMethod.invoke(attrs);
      if (Objects.nonNull(req)) {
        return DynamicServletFilterBridge.wrapRequest(req);
      }
    } catch (final Exception ex) {
      log.debug(CommonConstant.STR_REFLECTIVE_GET_REQUEST_FAILED, ex.getMessage(), ex);
    }
    return null;
  }

  /**
   * Resolves active HTTP servlet response from host RequestContextHolder via reflection.
   *
   * @return wrapped DynamicHttpResponse or {@code null} if outside HTTP request context
   */
  public static DynamicHttpResponse getCurrentHttpResponse() {
    final Object attrs = getCurrentRequestAttributes();
    if (Objects.isNull(attrs)) {
      return null;
    }
    try {
      final Method getRespMethod =
          ReflectionMetadataCacheUtil.resolveMethod(attrs.getClass(), CommonConstant.STR_GET_RESPONSE);
      if (Objects.isNull(getRespMethod)) {
        return null;
      }
      final Object resp = getRespMethod.invoke(attrs);
      if (Objects.nonNull(resp)) {
        return DynamicServletFilterBridge.wrapResponse(resp);
      }
    } catch (final Exception ex) {
      log.debug(CommonConstant.STR_REFLECTIVE_GET_RESPONSE_FAILED, ex.getMessage(), ex);
    }
    return null;
  }

  /**
   * Reflectively resolves RequestContextHolder.getRequestAttributes() using O(1) cached metadata.
   *
   * @return RequestAttributes object or {@code null}
   */
  public static Object getCurrentRequestAttributes() {
    try {
      final Class<?> holderClass =
          ReflectionMetadataCacheUtil.resolveClass(BridgeConstant.CLASS_REQUEST_CONTEXT_HOLDER);
      if (Objects.isNull(holderClass)) {
        return null;
      }
      final Method getAttrsMethod = ReflectionMetadataCacheUtil.resolveMethod(
          holderClass, CommonConstant.STR_GET_REQUEST_ATTRIBUTES);
      if (Objects.isNull(getAttrsMethod)) {
        return null;
      }
      return getAttrsMethod.invoke(null);
    } catch (final Exception ignored) {
      return null;
    }
  }

  /**
   * Reflectively creates a host {@code ResponseEntity} instance without compile-time imports.
   *
   * @param statusCode HTTP status code integer
   * @param traceId request trace identifier (optional)
   * @param body response body payload
   * @return ResponseEntity instance or raw body if host container is absent
   */
  public static Object createResponseEntity(
      final int statusCode, final String traceId, final Object body) {
    final Map<String, String> headers = new HashMap<>();
    if (Objects.nonNull(traceId)) {
      headers.put(HttpHeaderConstant.HEADER_TRACE_ID, traceId);
    }
    return createResponseEntityWithHeaders(statusCode, headers, body);
  }

  /**
   * Reflectively creates a host {@code ResponseEntity} instance with custom headers using O(1)
   * cached reflection handles.
   *
   * @param statusCode HTTP status code integer
   * @param headers HTTP header map
   * @param body response body payload
   * @return ResponseEntity instance or raw body if host container is absent
   */
  public static Object createResponseEntityWithHeaders(
      final int statusCode, final Map<String, String> headers, final Object body) {
    try {
      final Class<?> responseEntityClass =
          ReflectionMetadataCacheUtil.resolveClass(BridgeConstant.CLASS_RESPONSE_ENTITY);
      final Class<?> httpHeadersClass =
          ReflectionMetadataCacheUtil.resolveClass(BridgeConstant.CLASS_HTTP_HEADERS);
      final Constructor<?> headersCtor =
          ReflectionMetadataCacheUtil.resolveConstructor(httpHeadersClass);
      final Object springHeaders = headersCtor.newInstance();
      final Method addHeader = ReflectionMetadataCacheUtil.resolveMethod(
          httpHeadersClass, CommonConstant.OP_ADD, String.class, String.class);
      if (Objects.nonNull(headers)) {
        for (final Map.Entry<String, String> entry : headers.entrySet()) {
          addHeader.invoke(springHeaders, entry.getKey(), entry.getValue());
        }
      }
      final Class<?> httpStatusCodeClass =
          ReflectionMetadataCacheUtil.resolveClass(BridgeConstant.CLASS_HTTP_STATUS_CODE);
      final Method valueOfMethod = ReflectionMetadataCacheUtil.resolveMethod(
          httpStatusCodeClass, CommonConstant.STR_VALUE_OF, int.class);
      final Object httpStatus = valueOfMethod.invoke(null, statusCode);
      final Class<?> multiValueMapClass =
          ReflectionMetadataCacheUtil.resolveClass(BridgeConstant.CLASS_MULTI_VALUE_MAP);
      final Constructor<?> ctor = ReflectionMetadataCacheUtil.resolveConstructor(
          responseEntityClass, Object.class, multiValueMapClass, httpStatusCodeClass);
      return ctor.newInstance(body, springHeaders, httpStatus);
    } catch (final Exception ex) {
      log.debug(CommonConstant.STR_REFLECTIVE_CREATE_RESPONSE_ENTITY_FA, ex.getMessage(), ex);
      return body;
    }
  }
}

