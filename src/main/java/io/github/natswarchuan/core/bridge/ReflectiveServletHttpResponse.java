package io.github.natswarchuan.core.bridge;


import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.common.constant.StandardHttpStatus;
import io.github.natswarchuan.common.context.DynamicHttpResponse;
import io.github.natswarchuan.common.util.ReflectionMetadataCacheUtil;
import io.github.natswarchuan.exception.ProxyInvocationException;
import java.io.PrintWriter;
import java.lang.reflect.Method;
import java.util.Objects;
import lombok.extern.slf4j.Slf4j;

/**
 * Pure Java reflective wrapper around native servlet response (jakarta or javax) backed by O(1)
 * reflection metadata cache.
 *
 * @author NatswarChuan
 * @version 0.0.1
 * @since 2026-11-07
 */
@Slf4j
public class ReflectiveServletHttpResponse implements DynamicHttpResponse {

  private final Object nativeResponse;

  /**
   * Initializes wrapper around raw servlet response.
   *
   * @param nativeResponse jakarta or javax HttpServletResponse
   */
  public ReflectiveServletHttpResponse(final Object nativeResponse) {
    this.nativeResponse = Objects.requireNonNull(nativeResponse, CommonConstant.STR_NATIVE_RESPONSE_CANNOT_BE_NULL);
  }

  @Override
  public void setStatus(final int statusCode) {
    try {
      final Method method =
          ReflectionMetadataCacheUtil.resolveMethod(
              this.nativeResponse.getClass(), CommonConstant.STR_SET_STATUS, int.class);
      if (Objects.nonNull(method)) {
        method.invoke(this.nativeResponse, statusCode);
      }
    } catch (final Exception ex) {
      log.debug(CommonConstant.STR_REFLECTIVE_SET_STATUS_FAILED, ex.getMessage(), ex);
    }
  }

  @Override
  public int getStatus() {
    try {
      final Method method =
          ReflectionMetadataCacheUtil.resolveMethod(this.nativeResponse.getClass(), CommonConstant.STR_GET_STATUS);
      if (Objects.isNull(method)) {
        return StandardHttpStatus.OK.value();
      }
      final Object result = method.invoke(this.nativeResponse);
      if (result instanceof Integer intResult) {
        return intResult;
      }
    } catch (final Exception ex) {
      log.debug(CommonConstant.STR_REFLECTIVE_GET_STATUS_FAILED, ex.getMessage(), ex);
    }
    return StandardHttpStatus.OK.value();
  }

  @Override
  public void setHeader(final String name, final String value) {
    if (Objects.isNull(name)) {
      return;
    }
    try {
      final Method method =
          ReflectionMetadataCacheUtil.resolveMethod(
              this.nativeResponse.getClass(), CommonConstant.STR_SET_HEADER, String.class, String.class);
      if (Objects.nonNull(method)) {
        method.invoke(this.nativeResponse, name, value);
      }
    } catch (final Exception ex) {
      log.debug(CommonConstant.STR_REFLECTIVE_SET_HEADER_FAILED, ex.getMessage(), ex);
    }
  }

  @Override
  public void addHeader(final String name, final String value) {
    if (Objects.isNull(name)) {
      return;
    }
    try {
      final Method method =
          ReflectionMetadataCacheUtil.resolveMethod(
              this.nativeResponse.getClass(), CommonConstant.STR_ADD_HEADER, String.class, String.class);
      if (Objects.nonNull(method)) {
        method.invoke(this.nativeResponse, name, value);
      }
    } catch (final Exception ex) {
      log.debug(CommonConstant.STR_REFLECTIVE_ADD_HEADER_FAILED, ex.getMessage(), ex);
    }
  }

  @Override
  public String getHeader(final String name) {
    if (Objects.isNull(name)) {
      return null;
    }
    try {
      final Method method =
          ReflectionMetadataCacheUtil.resolveMethod(
              this.nativeResponse.getClass(), CommonConstant.STR_GET_HEADER, String.class);
      if (Objects.isNull(method)) {
        return null;
      }
      final Object result = method.invoke(this.nativeResponse, name);
      if (Objects.nonNull(result)) {
        return result.toString();
      }
    } catch (final Exception ex) {
      log.debug(CommonConstant.STR_REFLECTIVE_GET_HEADER_FAILED, ex.getMessage(), ex);
    }
    return null;
  }

  @Override
  public void setContentType(final String contentType) {
    if (Objects.isNull(contentType)) {
      return;
    }
    try {
      final Method method =
          ReflectionMetadataCacheUtil.resolveMethod(
              this.nativeResponse.getClass(), CommonConstant.STR_SET_CONTENT_TYPE, String.class);
      if (Objects.nonNull(method)) {
        method.invoke(this.nativeResponse, contentType);
      }
    } catch (final Exception ex) {
      log.debug(CommonConstant.STR_REFLECTIVE_SET_CONTENT_TYPE_FAILED, ex.getMessage(), ex);
    }
  }

  @Override
  public void setCharacterEncoding(final String charset) {
    if (Objects.isNull(charset)) {
      return;
    }
    try {
      final Method method =
          ReflectionMetadataCacheUtil.resolveMethod(
              this.nativeResponse.getClass(), CommonConstant.STR_SET_CHARACTER_ENCODING, String.class);
      if (Objects.nonNull(method)) {
        method.invoke(this.nativeResponse, charset);
      }
    } catch (final Exception ex) {
      log.debug(CommonConstant.STR_REFLECTIVE_SET_CHARACTER_ENCODING_FA, ex.getMessage(), ex);
    }
  }

  @Override
  public PrintWriter getWriter() throws Exception {
    final Method method =
        ReflectionMetadataCacheUtil.resolveMethod(this.nativeResponse.getClass(), CommonConstant.STR_GET_WRITER);
    if (Objects.isNull(method)) {
      throw new ProxyInvocationException(
        CommonConstant.STR_GET_WRITER, CommonConstant.STR_SERVLET_RESPONSE_GET_WRITER_NOT_FOUN);
    }
    return (PrintWriter) method.invoke(this.nativeResponse);
  }

  @Override
  public boolean isCommitted() {
    try {
      final Method method =
          ReflectionMetadataCacheUtil.resolveMethod(
              this.nativeResponse.getClass(), CommonConstant.STR_IS_COMMITTED);
      if (Objects.isNull(method)) {
        return false;
      }
      final Object result = method.invoke(this.nativeResponse);
      if (result instanceof Boolean committed) {
        return committed;
      }
    } catch (final Exception ex) {
      log.debug(CommonConstant.STR_IS_COMMITTED, ex);
    }
    return false;
  }

  @Override
  public Object getNativeResponse() {
    return this.nativeResponse;
  }
}
