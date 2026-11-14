package io.github.natswarchuan.core.bridge;

import io.github.natswarchuan.common.context.DynamicHttpResponse;
import io.github.natswarchuan.common.util.ReflectionMetadataCacheUtil;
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
    this.nativeResponse = Objects.requireNonNull(nativeResponse, "Native response cannot be null");
  }

  @Override
  public void setStatus(final int statusCode) {
    try {
      final Method method =
          ReflectionMetadataCacheUtil.resolveMethod(
              this.nativeResponse.getClass(), "setStatus", int.class);
      if (Objects.nonNull(method)) {
        method.invoke(this.nativeResponse, statusCode);
      }
    } catch (final Exception ex) {
      log.debug("Reflective setStatus failed: {}", ex.getMessage());
    }
  }

  @Override
  public int getStatus() {
    try {
      final Method method =
          ReflectionMetadataCacheUtil.resolveMethod(this.nativeResponse.getClass(), "getStatus");
      if (Objects.isNull(method)) {
        return 200;
      }
      final Object result = method.invoke(this.nativeResponse);
      if (result instanceof Integer intResult) {
        return intResult;
      }
    } catch (final Exception ex) {
      log.debug("Reflective getStatus failed: {}", ex.getMessage());
    }
    return 200;
  }

  @Override
  public void setHeader(final String name, final String value) {
    if (Objects.isNull(name)) {
      return;
    }
    try {
      final Method method =
          ReflectionMetadataCacheUtil.resolveMethod(
              this.nativeResponse.getClass(), "setHeader", String.class, String.class);
      if (Objects.nonNull(method)) {
        method.invoke(this.nativeResponse, name, value);
      }
    } catch (final Exception ex) {
      log.debug("Reflective setHeader failed: {}", ex.getMessage());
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
              this.nativeResponse.getClass(), "addHeader", String.class, String.class);
      if (Objects.nonNull(method)) {
        method.invoke(this.nativeResponse, name, value);
      }
    } catch (final Exception ex) {
      log.debug("Reflective addHeader failed: {}", ex.getMessage());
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
              this.nativeResponse.getClass(), "getHeader", String.class);
      if (Objects.isNull(method)) {
        return null;
      }
      final Object result = method.invoke(this.nativeResponse, name);
      if (Objects.nonNull(result)) {
        return result.toString();
      }
    } catch (final Exception ex) {
      log.debug("Reflective getHeader failed: {}", ex.getMessage());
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
              this.nativeResponse.getClass(), "setContentType", String.class);
      if (Objects.nonNull(method)) {
        method.invoke(this.nativeResponse, contentType);
      }
    } catch (final Exception ex) {
      log.debug("Reflective setContentType failed: {}", ex.getMessage());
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
              this.nativeResponse.getClass(), "setCharacterEncoding", String.class);
      if (Objects.nonNull(method)) {
        method.invoke(this.nativeResponse, charset);
      }
    } catch (final Exception ex) {
      log.debug("Reflective setCharacterEncoding failed: {}", ex.getMessage());
    }
  }

  @Override
  public PrintWriter getWriter() throws Exception {
    final Method method =
        ReflectionMetadataCacheUtil.resolveMethod(this.nativeResponse.getClass(), "getWriter");
    if (Objects.isNull(method)) {
      throw new IllegalStateException("ServletResponse.getWriter() not found");
    }
    return (PrintWriter) method.invoke(this.nativeResponse);
  }

  @Override
  public Object getNativeResponse() {
    return this.nativeResponse;
  }
}
