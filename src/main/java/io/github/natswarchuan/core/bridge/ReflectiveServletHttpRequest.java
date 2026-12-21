package io.github.natswarchuan.core.bridge;


import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.common.context.DynamicHttpRequest;
import io.github.natswarchuan.common.util.ReflectionMetadataCacheUtil;
import java.lang.reflect.Method;
import java.util.Collections;
import java.util.Enumeration;
import java.util.Objects;
import lombok.extern.slf4j.Slf4j;

/**
 * Pure Java reflective wrapper around native servlet request (jakarta or javax) backed by O(1)
 * reflection metadata cache.
 *
 * @author NatswarChuan
 * @version 0.0.1
 * @since 2026-11-07
 */
@Slf4j
public class ReflectiveServletHttpRequest implements DynamicHttpRequest {

  private final Object nativeRequest;

  /**
   * Initializes wrapper around raw servlet request.
   *
   * @param nativeRequest jakarta or javax HttpServletRequest
   */
  public ReflectiveServletHttpRequest(final Object nativeRequest) {
    this.nativeRequest = Objects.requireNonNull(nativeRequest, CommonConstant.STR_NATIVE_REQUEST_CANNOT_BE_NULL);
  }

  @Override
  public String getHeader(final String name) {
    if (Objects.isNull(name)) {
      return null;
    }
    try {
      final Method method =
          ReflectionMetadataCacheUtil.resolveMethod(
              this.nativeRequest.getClass(), CommonConstant.STR_GET_HEADER, String.class);
      if (Objects.isNull(method)) {
        return null;
      }
      final Object result = method.invoke(this.nativeRequest, name);
      if (Objects.nonNull(result)) {
        return result.toString();
      }
    } catch (final Exception ex) {
      log.debug(CommonConstant.STR_REFLECTIVE_GET_HEADER_FAILED_FOR, name, ex.getMessage(), ex);
    }
    return null;
  }

  @Override
  @SuppressWarnings(CommonConstant.SUPPRESS_UNCHECKED)
  public Enumeration<String> getHeaders(final String name) {
    if (Objects.isNull(name)) {
      return Collections.emptyEnumeration();
    }
    try {
      final Method method =
          ReflectionMetadataCacheUtil.resolveMethod(
              this.nativeRequest.getClass(), CommonConstant.STR_GET_HEADERS, String.class);
      if (Objects.isNull(method)) {
        return Collections.emptyEnumeration();
      }
      final Object result = method.invoke(this.nativeRequest, name);
      if (result instanceof Enumeration<?> enumResult) {
        return (Enumeration<String>) enumResult;
      }
    } catch (final Exception ex) {
      log.debug(CommonConstant.STR_REFLECTIVE_GET_HEADERS_FAILED, ex.getMessage(), ex);
    }
    return Collections.emptyEnumeration();
  }

  @Override
  @SuppressWarnings(CommonConstant.SUPPRESS_UNCHECKED)
  public Enumeration<String> getHeaderNames() {
    try {
      final Method method =
          ReflectionMetadataCacheUtil.resolveMethod(this.nativeRequest.getClass(), CommonConstant.STR_GET_HEADER_NAMES);
      if (Objects.isNull(method)) {
        return Collections.emptyEnumeration();
      }
      final Object result = method.invoke(this.nativeRequest);
      if (result instanceof Enumeration<?> enumResult) {
        return (Enumeration<String>) enumResult;
      }
    } catch (final Exception ex) {
      log.debug(CommonConstant.STR_REFLECTIVE_GET_HEADER_NAMES_FAILED, ex.getMessage(), ex);
    }
    return Collections.emptyEnumeration();
  }

  @Override
  public String getMethod() {
    try {
      final Method method =
          ReflectionMetadataCacheUtil.resolveMethod(this.nativeRequest.getClass(), CommonConstant.STR_GET_METHOD);
      if (Objects.isNull(method)) {
        return CommonConstant.HTTP_METHOD_GET;
      }
      final Object result = method.invoke(this.nativeRequest);
      if (Objects.nonNull(result)) {
        return result.toString();
      }
    } catch (final Exception ex) {
      log.debug(CommonConstant.STR_REFLECTIVE_GET_METHOD_FAILED, ex.getMessage(), ex);
    }
    return CommonConstant.HTTP_METHOD_GET;
  }

  @Override
  public String getRequestURI() {
    try {
      final Method method =
          ReflectionMetadataCacheUtil.resolveMethod(this.nativeRequest.getClass(), CommonConstant.STR_GET_REQUEST_URI);
      if (Objects.isNull(method)) {
        return CommonConstant.SLASH_SEPARATOR;
      }
      final Object result = method.invoke(this.nativeRequest);
      if (Objects.nonNull(result)) {
        return result.toString();
      }
    } catch (final Exception ex) {
      log.debug(CommonConstant.STR_REFLECTIVE_GET_REQUEST_URI_FAILED, ex.getMessage(), ex);
    }
    return CommonConstant.SLASH_SEPARATOR;
  }

  @Override
  public String getQueryString() {
    try {
      final Method method =
          ReflectionMetadataCacheUtil.resolveMethod(
              this.nativeRequest.getClass(), CommonConstant.STR_GET_QUERY_STRING);
      if (Objects.isNull(method)) {
        return null;
      }
      final Object result = method.invoke(this.nativeRequest);
      if (Objects.nonNull(result)) {
        return result.toString();
      }
    } catch (final Exception ex) {
      log.debug(CommonConstant.STR_REFLECTIVE_GET_QUERY_STRING_FAILED, ex.getMessage(), ex);
    }
    return null;
  }

  @Override
  public String getRemoteAddr() {
    try {
      final Method method =
          ReflectionMetadataCacheUtil.resolveMethod(this.nativeRequest.getClass(), CommonConstant.STR_GET_REMOTE_ADDR);
      if (Objects.isNull(method)) {
        return CommonConstant.STR_127_0_0_1;
      }
      final Object result = method.invoke(this.nativeRequest);
      if (Objects.nonNull(result)) {
        return result.toString();
      }
    } catch (final Exception ex) {
      log.debug(CommonConstant.STR_REFLECTIVE_GET_REMOTE_ADDR_FAILED, ex.getMessage(), ex);
    }
    return CommonConstant.STR_127_0_0_1;
  }

  @Override
  public String getParameter(final String name) {
    if (Objects.isNull(name)) {
      return null;
    }
    try {
      final Method method =
          ReflectionMetadataCacheUtil.resolveMethod(
              this.nativeRequest.getClass(), CommonConstant.STR_GET_PARAMETER, String.class);
      if (Objects.isNull(method)) {
        return null;
      }
      final Object result = method.invoke(this.nativeRequest, name);
      if (Objects.nonNull(result)) {
        return result.toString();
      }
    } catch (final Exception ex) {
      log.debug(CommonConstant.STR_REFLECTIVE_GET_PARAMETER_FAILED, ex.getMessage(), ex);
    }
    return null;
  }

  @Override
  public Object getNativeRequest() {
    return this.nativeRequest;
  }
}
