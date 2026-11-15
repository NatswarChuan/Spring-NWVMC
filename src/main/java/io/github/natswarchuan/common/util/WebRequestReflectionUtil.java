package io.github.natswarchuan.common.util;

import io.github.natswarchuan.common.constant.BridgeConstant;
import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.common.constant.ReflectionBridgeConstant;
import io.github.natswarchuan.exception.ProxyInvocationException;
import java.lang.reflect.Constructor;
import java.lang.reflect.Method;
import java.util.Objects;

/**
 * Pure Java reflection adapter for host {@code NativeWebRequest}, Servlet request/response
 * handles, and validation exception construction backed by {@link ReflectionMetadataCacheUtil}.
 *
 * @author NatswarChuan
 * @version 0.0.1
 * @since 2026-11-14
 */
public final class WebRequestReflectionUtil {

  private WebRequestReflectionUtil() {
    throw new UnsupportedOperationException(CommonConstant.MSG_UTILITY_CLASS);
  }

  /**
   * Reads a named attribute from a Spring {@code NativeWebRequest} using scope 0.
   *
   * @param webRequest host NativeWebRequest instance
   * @param attributeName attribute key
   * @return attribute value or {@code null}
   */
  public static Object resolveScopedRequestAttribute(
      final Object webRequest, final String attributeName) {
    if (Objects.isNull(webRequest)) {
      return null;
    }
    if (Objects.isNull(attributeName)) {
      return null;
    }
    final Method method = ReflectionMetadataCacheUtil.resolveMethod(
        webRequest.getClass(),
        ReflectionBridgeConstant.METHOD_GET_ATTRIBUTE,
        String.class,
        int.class);
    if (Objects.isNull(method)) {
      return null;
    }
    try {
      return method.invoke(webRequest, attributeName, CommonConstant.ZERO);
    } catch (final Exception ex) {
      return null;
    }
  }

  /**
   * Sets HTTP status code on the active servlet response via cached {@code RequestContextHolder}
   * reflection when executing inside a web request context.
   *
   * @param statusCode HTTP status code to assign
   */
  public static void setCurrentContextResponseStatus(final int statusCode) {
    final Class<?> holderClass =
        ReflectionMetadataCacheUtil.resolveClass(BridgeConstant.CLASS_REQUEST_CONTEXT_HOLDER);
    if (Objects.isNull(holderClass)) {
      return;
    }
    final Method getAttrs = ReflectionMetadataCacheUtil.resolveMethod(
        holderClass, ReflectionBridgeConstant.METHOD_GET_REQUEST_ATTRIBUTES);
    if (Objects.isNull(getAttrs)) {
      return;
    }
    try {
      final Object attrs = getAttrs.invoke(null);
      if (Objects.isNull(attrs)) {
        return;
      }
      final Object response =
          MethodParameterReflectionUtil.invokeZeroArg(
              attrs, ReflectionBridgeConstant.METHOD_GET_RESPONSE);
      setStatusOnNativeResponse(response, statusCode);
    } catch (final Exception ignored) {
      // Standalone non-web invocation
    }
  }

  /**
   * Applies an HTTP status code directly on a native servlet response object.
   *
   * @param response native HttpServletResponse instance
   * @param statusCode numeric HTTP status code
   */
  public static void setStatusOnNativeResponse(final Object response, final int statusCode) {
    if (Objects.isNull(response)) {
      return;
    }
    final Method setStatus = ReflectionMetadataCacheUtil.resolveMethod(
        response.getClass(), ReflectionBridgeConstant.METHOD_SET_STATUS, int.class);
    if (Objects.isNull(setStatus)) {
      return;
    }
    try {
      setStatus.invoke(response, statusCode);
    } catch (final Exception ignored) {
      // Ignored on closed response wrappers
    }
  }

  /**
   * Extracts the native Servlet {@code HttpServletRequest} from a Spring {@code NativeWebRequest}.
   *
   * @param webRequest host NativeWebRequest instance
   * @return native HttpServletRequest or {@code null}
   */
  public static Object resolveNativeHttpServletRequest(final Object webRequest) {
    return resolveNativeServletObject(
        webRequest,
        ReflectionBridgeConstant.METHOD_GET_NATIVE_REQUEST,
        ReflectionBridgeConstant.CLASS_HTTP_SERVLET_REQUEST);
  }

  /**
   * Extracts the native Servlet {@code HttpServletResponse} from a Spring {@code NativeWebRequest}.
   *
   * @param webRequest host NativeWebRequest instance
   * @return native HttpServletResponse or {@code null}
   */
  public static Object resolveNativeHttpServletResponse(final Object webRequest) {
    return resolveNativeServletObject(
        webRequest,
        ReflectionBridgeConstant.METHOD_GET_NATIVE_RESPONSE,
        ReflectionBridgeConstant.CLASS_HTTP_SERVLET_RESPONSE);
  }

  /**
   * Sets the HTTP status code on a native Servlet response extracted from {@code webRequest}.
   *
   * @param webRequest host NativeWebRequest or native response object
   * @param statusCode numeric HTTP status code
   */
  public static void setHttpServletResponseStatus(final Object webRequest, final int statusCode) {
    final Object nativeResponse = resolveNativeHttpServletResponse(webRequest);
    final Object target = Objects.requireNonNullElse(nativeResponse, webRequest);
    if (Objects.isNull(target)) {
      return;
    }
    final Method method = ReflectionMetadataCacheUtil.resolveMethod(
        target.getClass(), ReflectionBridgeConstant.METHOD_SET_STATUS, int.class);
    if (Objects.isNull(method)) {
      return;
    }
    try {
      method.invoke(target, statusCode);
    } catch (final Exception ex) {
      throw new ProxyInvocationException(
          ReflectionBridgeConstant.METHOD_SET_STATUS, String.valueOf(ex.getMessage()));
    }
  }

  /**
   * Reads an attribute stored on a native {@code HttpServletRequest}.
   *
   * @param request native HttpServletRequest
   * @param attributeName attribute key
   * @return attribute value or {@code null}
   */
  public static Object resolveRequestAttribute(final Object request, final String attributeName) {
    return MethodParameterReflectionUtil.invokeSingleStringArg(
        request, ReflectionBridgeConstant.METHOD_GET_ATTRIBUTE, attributeName);
  }

  /**
   * Reads a single string query or form parameter from a native {@code HttpServletRequest}.
   *
   * @param request native HttpServletRequest
   * @param parameterName query/form parameter key
   * @return parameter string value or {@code null}
   */
  public static String resolveRequestParameter(final Object request, final String parameterName) {
    final Object result = MethodParameterReflectionUtil.invokeSingleStringArg(
        request, ReflectionBridgeConstant.METHOD_GET_PARAMETER, parameterName);
    if (result instanceof String value) {
      return value;
    }
    return null;
  }

  /**
   * Instantiates host {@code MethodArgumentNotValidException} when Spring Validation classes exist.
   *
   * @param parameter host MethodParameter instance
   * @param targetBody validated request payload
   * @param parameterName target parameter name
   * @return synthesized exception instance, or {@code null} when unavailable
   */
  public static Exception createValidationException(
      final Object parameter, final Object targetBody, final String parameterName) {
    return ValidationExceptionReflectionUtil.createValidationException(
        parameter, targetBody, parameterName);
  }

  /**
   * Extracts a typed Servlet native request or response via cached {@code getNativeRequest(Class)}.
   *
   * @param webRequest host NativeWebRequest
   * @param methodName {@code getNativeRequest} or {@code getNativeResponse}
   * @param targetClassName target Servlet interface FQCN
   * @return resolved native Servlet object or {@code null}
   */
  public static Object resolveNativeServletObject(
      final Object webRequest, final String methodName, final String targetClassName) {
    if (Objects.isNull(webRequest)) {
      return null;
    }
    final Class<?> targetClass = ReflectionMetadataCacheUtil.resolveClass(targetClassName);
    if (Objects.isNull(targetClass)) {
      return null;
    }
    final Method method =
        ReflectionMetadataCacheUtil.resolveMethod(webRequest.getClass(), methodName, Class.class);
    if (Objects.isNull(method)) {
      return null;
    }
    try {
      return method.invoke(webRequest, targetClass);
    } catch (final Exception ex) {
      return null;
    }
  }
}
