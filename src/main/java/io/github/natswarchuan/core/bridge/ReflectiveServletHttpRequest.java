package io.github.natswarchuan.core.bridge;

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
    this.nativeRequest = Objects.requireNonNull(nativeRequest, "Native request cannot be null");
  }

  @Override
  public String getHeader(final String name) {
    if (Objects.isNull(name)) {
      return null;
    }
    try {
      final Method method =
          ReflectionMetadataCacheUtil.resolveMethod(
              this.nativeRequest.getClass(), "getHeader", String.class);
      if (Objects.isNull(method)) {
        return null;
      }
      final Object result = method.invoke(this.nativeRequest, name);
      if (Objects.nonNull(result)) {
        return result.toString();
      }
    } catch (final Exception ex) {
      log.debug("Reflective getHeader failed for {}: {}", name, ex.getMessage());
    }
    return null;
  }

  @Override
  @SuppressWarnings("unchecked")
  public Enumeration<String> getHeaders(final String name) {
    if (Objects.isNull(name)) {
      return Collections.emptyEnumeration();
    }
    try {
      final Method method =
          ReflectionMetadataCacheUtil.resolveMethod(
              this.nativeRequest.getClass(), "getHeaders", String.class);
      if (Objects.isNull(method)) {
        return Collections.emptyEnumeration();
      }
      final Object result = method.invoke(this.nativeRequest, name);
      if (result instanceof Enumeration<?> enumResult) {
        return (Enumeration<String>) enumResult;
      }
    } catch (final Exception ex) {
      log.debug("Reflective getHeaders failed: {}", ex.getMessage());
    }
    return Collections.emptyEnumeration();
  }

  @Override
  @SuppressWarnings("unchecked")
  public Enumeration<String> getHeaderNames() {
    try {
      final Method method =
          ReflectionMetadataCacheUtil.resolveMethod(this.nativeRequest.getClass(), "getHeaderNames");
      if (Objects.isNull(method)) {
        return Collections.emptyEnumeration();
      }
      final Object result = method.invoke(this.nativeRequest);
      if (result instanceof Enumeration<?> enumResult) {
        return (Enumeration<String>) enumResult;
      }
    } catch (final Exception ex) {
      log.debug("Reflective getHeaderNames failed: {}", ex.getMessage());
    }
    return Collections.emptyEnumeration();
  }

  @Override
  public String getMethod() {
    try {
      final Method method =
          ReflectionMetadataCacheUtil.resolveMethod(this.nativeRequest.getClass(), "getMethod");
      if (Objects.isNull(method)) {
        return "GET";
      }
      final Object result = method.invoke(this.nativeRequest);
      if (Objects.nonNull(result)) {
        return result.toString();
      }
    } catch (final Exception ex) {
      log.debug("Reflective getMethod failed: {}", ex.getMessage());
    }
    return "GET";
  }

  @Override
  public String getRequestURI() {
    try {
      final Method method =
          ReflectionMetadataCacheUtil.resolveMethod(this.nativeRequest.getClass(), "getRequestURI");
      if (Objects.isNull(method)) {
        return "/";
      }
      final Object result = method.invoke(this.nativeRequest);
      if (Objects.nonNull(result)) {
        return result.toString();
      }
    } catch (final Exception ex) {
      log.debug("Reflective getRequestURI failed: {}", ex.getMessage());
    }
    return "/";
  }

  @Override
  public String getQueryString() {
    try {
      final Method method =
          ReflectionMetadataCacheUtil.resolveMethod(
              this.nativeRequest.getClass(), "getQueryString");
      if (Objects.isNull(method)) {
        return null;
      }
      final Object result = method.invoke(this.nativeRequest);
      if (Objects.nonNull(result)) {
        return result.toString();
      }
    } catch (final Exception ex) {
      log.debug("Reflective getQueryString failed: {}", ex.getMessage());
    }
    return null;
  }

  @Override
  public String getRemoteAddr() {
    try {
      final Method method =
          ReflectionMetadataCacheUtil.resolveMethod(this.nativeRequest.getClass(), "getRemoteAddr");
      if (Objects.isNull(method)) {
        return "127.0.0.1";
      }
      final Object result = method.invoke(this.nativeRequest);
      if (Objects.nonNull(result)) {
        return result.toString();
      }
    } catch (final Exception ex) {
      log.debug("Reflective getRemoteAddr failed: {}", ex.getMessage());
    }
    return "127.0.0.1";
  }

  @Override
  public String getParameter(final String name) {
    if (Objects.isNull(name)) {
      return null;
    }
    try {
      final Method method =
          ReflectionMetadataCacheUtil.resolveMethod(
              this.nativeRequest.getClass(), "getParameter", String.class);
      if (Objects.isNull(method)) {
        return null;
      }
      final Object result = method.invoke(this.nativeRequest, name);
      if (Objects.nonNull(result)) {
        return result.toString();
      }
    } catch (final Exception ex) {
      log.debug("Reflective getParameter failed: {}", ex.getMessage());
    }
    return null;
  }

  @Override
  public Object getNativeRequest() {
    return this.nativeRequest;
  }
}
