package io.github.natswarchuan.common.util;

import io.github.natswarchuan.common.constant.CommonConstant;
import java.lang.reflect.Method;
import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.Objects;

/**
 * Pure Java reflection utility extracting query parameters and parameter maps from native Spring
 * {@code NativeWebRequest} objects via {@link ReflectionMetadataCacheUtil}.
 *
 * @author NatswarChuan
 * @version 0.0.1
 * @since 2026-11-15
 */
public final class WebRequestParameterUtil {

  private WebRequestParameterUtil() {
    throw new UnsupportedOperationException(CommonConstant.MSG_UTILITY_CLASS);
  }

  /**
   * Collects all query parameter names and values from the active web request into a Map.
   *
   * @param webRequest native web request
   * @return map of parameter name to value string
   */
  @SuppressWarnings(CommonConstant.SUPPRESS_UNCHECKED)
  public static Map<String, String> resolveQueryParameterMap(final Object webRequest) {
    final Map<String, String> result = new HashMap<>();
    if (Objects.isNull(webRequest)) {
      return result;
    }
    try {
      final Method method = ReflectionMetadataCacheUtil.resolveMethod(
          webRequest.getClass(), CommonConstant.STR_GET_PARAMETER_NAMES);
      if (Objects.isNull(method)) {
        return result;
      }
      final Iterator<String> paramNames = (Iterator<String>) method.invoke(webRequest);
      while (paramNames.hasNext()) {
        final String name = paramNames.next();
        final String value = extractQueryParameter(webRequest, name);
        if (Objects.nonNull(value)) {
          result.put(name, value);
        }
      }
    } catch (final Exception ignored) {
      return result;
    }
    return result;
  }

  /**
   * Reads a single named query parameter value from a {@code NativeWebRequest}.
   *
   * @param webRequest native web request
   * @param paramName query parameter name
   * @return parameter value string or {@code null}
   */
  public static String extractQueryParameter(final Object webRequest, final String paramName) {
    if (Objects.isNull(webRequest)) {
      return null;
    }
    try {
      final Method method = ReflectionMetadataCacheUtil.resolveMethod(
          webRequest.getClass(), CommonConstant.STR_GET_PARAMETER, String.class);
      if (Objects.isNull(method)) {
        return null;
      }
      return (String) method.invoke(webRequest, paramName);
    } catch (final Exception ex) {
      return null;
    }
  }
}

