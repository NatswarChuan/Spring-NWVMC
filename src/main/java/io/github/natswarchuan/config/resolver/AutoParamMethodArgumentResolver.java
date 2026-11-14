package io.github.natswarchuan.config.resolver;

import io.github.natswarchuan.common.constant.ResolverConstant;
import io.github.natswarchuan.common.util.AnnotationReflectionHelper;
import io.github.natswarchuan.core.annotation.AutoParam;
import java.lang.annotation.Annotation;
import java.lang.reflect.Method;
import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import lombok.extern.slf4j.Slf4j;

/**
 * Method argument resolver resolving method parameters annotated with {@link AutoParam}.
 *
 * <p>Supports extracting multi-value query parameter maps ({@code Map<String, String>}) as well as
 * scalar primitives ({@code int page}, {@code int size}, {@code UUID targetId}).
 *
 * <p>Pure Java component declaring zero compile-time Spring WebMVC imports.
 *
 * @author NatswarChuan
 * @version 0.0.1
 * @since 2026-11-08
 */
@Slf4j
public class AutoParamMethodArgumentResolver {

  /**
   * Checks if parameter is annotated with @AutoParam.
   *
   * @param parameter parameter metadata descriptor
   * @return true if supported
   */
  public boolean supportsParameter(final Object parameter) {
    if (Objects.isNull(parameter)) {
      return false;
    }
    final Annotation[] annotations = extractParameterAnnotations(parameter);
    for (final Annotation annotation : annotations) {
      final String simpleName = annotation.annotationType().getSimpleName();
      if (Objects.equals(simpleName, ResolverConstant.ANNOTATION_AUTO_PARAM)) {
        return true;
      }
      if (Objects.equals(simpleName, ResolverConstant.ANNOTATION_FRAMEWORK_PARAM)) {
        return true;
      }
    }
    return false;
  }

  /**
   * Resolves query parameter value from inbound HTTP request.
   *
   * @param parameter method parameter metadata
   * @param mavContainer model container
   * @param webRequest native web request
   * @param binderFactory binder factory
   * @return converted typed parameter value or default
   */
  public Object resolveArgument(
      final Object parameter,
      final Object mavContainer,
      final Object webRequest,
      final Object binderFactory) {
    final Class<?> paramType = extractParameterType(parameter);
    if (Map.class.isAssignableFrom(paramType)) {
      return resolveQueryParameterMap(webRequest);
    }

    final Annotation autoParam = resolveAutoParamAnnotation(parameter);
    final String paramName = resolveParameterName(parameter, autoParam);
    final Object multipartFile = extractMultipartFileIfPresent(webRequest, paramName);
    if (Objects.nonNull(multipartFile)) {
      return multipartFile;
    }
    final String rawValue = extractQueryParameter(webRequest, paramName);

    if (Objects.nonNull(rawValue)) {
      if (!rawValue.trim().isEmpty()) {
        return convertScalarValue(rawValue, paramType);
      }
    }

    final String defaultValue = resolveDefaultValue(autoParam);
    if (Objects.nonNull(defaultValue)) {
      if (!defaultValue.isEmpty()) {
        return convertScalarValue(defaultValue, paramType);
      }
    }

    return null;
  }

  /**
   * Collects all query parameters from current request into a Map.
   *
   * @param webRequest native web request
   * @return parameter key-value map
   */
  @SuppressWarnings("unchecked")
  public Map<String, String> resolveQueryParameterMap(final Object webRequest) {
    final Map<String, String> result = new HashMap<>();
    if (Objects.isNull(webRequest)) {
      return result;
    }
    try {
      final Method method = webRequest.getClass().getMethod("getParameterNames");
      final Iterator<String> paramNames = (Iterator<String>) method.invoke(webRequest);
      while (paramNames.hasNext()) {
        final String name = paramNames.next();
        final String value = extractQueryParameter(webRequest, name);
        if (Objects.nonNull(value)) {
          result.put(name, value);
        }
      }
    } catch (final Exception ex) {
      log.debug("Failed to extract query parameter names: {}", ex.getMessage());
    }
    return result;
  }

  /**
   * Extracts multipart file object from MultipartHttpServletRequest reflectively if present.
   *
   * @param webRequest native web request
   * @param paramName multipart parameter name
   * @return MultipartFile instance or null
   */
  public Object extractMultipartFileIfPresent(final Object webRequest, final String paramName) {
    if (Objects.isNull(webRequest)) {
      return null;
    }
    try {
      final Method getNativeReq = webRequest.getClass().getMethod("getNativeRequest");
      Object currentReq = getNativeReq.invoke(webRequest);
      while (Objects.nonNull(currentReq)) {
        final Object file = tryExtractFileFromRequest(currentReq, paramName);
        if (Objects.nonNull(file)) {
          return file;
        }
        currentReq = unwrapServletRequestIfPresent(currentReq);
      }
    } catch (final Exception ignored) {
      return null;
    }
    return null;
  }

  /**
   * Attempts to invoke getFile(String) on a candidate request object.
   *
   * @param requestCandidate candidate request or wrapper
   * @param paramName multipart parameter name
   * @return resolved MultipartFile or null
   */
  public Object tryExtractFileFromRequest(final Object requestCandidate, final String paramName) {
    try {
      final Method getFileMethod = requestCandidate.getClass().getMethod("getFile", String.class);
      return getFileMethod.invoke(requestCandidate, paramName);
    } catch (final Exception ignored) {
      return null;
    }
  }

  /**
   * Unwraps a ServletRequestWrapper to its underlying ServletRequest if applicable.
   *
   * @param requestCandidate candidate request wrapper
   * @return inner ServletRequest or null
   */
  public Object unwrapServletRequestIfPresent(final Object requestCandidate) {
    try {
      final Method getRequestMethod = requestCandidate.getClass().getMethod("getRequest");
      final Object inner = getRequestMethod.invoke(requestCandidate);
      if (Objects.equals(inner, requestCandidate)) {
        return null;
      }
      return inner;
    } catch (final Exception ignored) {
      return null;
    }
  }

  /**
   * Extracts single query parameter value from web request.
   *
   * @param webRequest native request
   * @param paramName parameter name
   * @return parameter value string or null
   */
  public String extractQueryParameter(final Object webRequest, final String paramName) {
    if (Objects.isNull(webRequest)) {
      return null;
    }
    try {
      final Method method = webRequest.getClass().getMethod("getParameter", String.class);
      return (String) method.invoke(webRequest, paramName);
    } catch (final Exception ex) {
      return null;
    }
  }

  /**
   * Finds the AutoParam or FrameworkParam annotation on the parameter.
   *
   * @param parameter method parameter descriptor
   * @return annotation instance or null
   */
  public Annotation resolveAutoParamAnnotation(final Object parameter) {
    final Annotation[] annotations = extractParameterAnnotations(parameter);
    for (final Annotation annotation : annotations) {
      final String simpleName = annotation.annotationType().getSimpleName();
      if (Objects.equals(simpleName, ResolverConstant.ANNOTATION_AUTO_PARAM)) {
        return annotation;
      }
      if (Objects.equals(simpleName, ResolverConstant.ANNOTATION_FRAMEWORK_PARAM)) {
        return annotation;
      }
    }
    return null;
  }

  /**
   * Determines parameter name from annotation or parameter reflection.
   *
   * @param parameter method parameter
   * @param autoParam annotation descriptor
   * @return parameter name string
   */
  public String resolveParameterName(final Object parameter, final Annotation autoParam) {
    if (Objects.nonNull(autoParam)) {
      final String nameAttr = AnnotationReflectionHelper.getStringAttribute(autoParam, "name", ResolverConstant.EMPTY_STRING);
      if (!nameAttr.isEmpty()) {
        return nameAttr;
      }
      final String valueAttr = AnnotationReflectionHelper.getStringAttribute(autoParam, "value", ResolverConstant.EMPTY_STRING);
      if (!valueAttr.isEmpty()) {
        return valueAttr;
      }
    }
    return extractParameterName(parameter);
  }

  /**
   * Resolves default value declared on annotation.
   *
   * @param autoParam annotation instance
   * @return default value or null
   */
  public String resolveDefaultValue(final Annotation autoParam) {
    if (Objects.isNull(autoParam)) {
      return null;
    }
    final String defaultValue = AnnotationReflectionHelper.getStringAttribute(autoParam, "defaultValue", ResolverConstant.EMPTY_STRING);
    if (defaultValue.isEmpty()) {
      return null;
    }
    if (Objects.equals(defaultValue, "\n\t\t\n\t\t\n\uE000\uE001\uE002\n\t\t\t\t\n")) {
      return null;
    }
    return defaultValue;
  }

  /**
   * Converts a raw string value into target scalar type.
   *
   * @param rawValue raw input string
   * @param targetType target parameter type class
   * @return converted typed instance
   */
  public Object convertScalarValue(final String rawValue, final Class<?> targetType) {
    if (String.class.isAssignableFrom(targetType)) {
      return rawValue;
    }
    if (Integer.TYPE.equals(targetType)) {
      return Integer.parseInt(rawValue.trim());
    }
    if (Integer.class.isAssignableFrom(targetType)) {
      return Integer.valueOf(rawValue.trim());
    }
    if (Long.TYPE.equals(targetType)) {
      return Long.parseLong(rawValue.trim());
    }
    if (Long.class.isAssignableFrom(targetType)) {
      return Long.valueOf(rawValue.trim());
    }
    if (Boolean.TYPE.equals(targetType)) {
      return Boolean.parseBoolean(rawValue.trim());
    }
    if (Boolean.class.isAssignableFrom(targetType)) {
      return Boolean.valueOf(rawValue.trim());
    }
    if (UUID.class.isAssignableFrom(targetType)) {
      return UUID.fromString(rawValue.trim());
    }
    return rawValue;
  }

  /**
   * Reflectively extracts parameter annotations.
   *
   * @param parameter parameter metadata
   * @return array of annotations
   */
  public Annotation[] extractParameterAnnotations(final Object parameter) {
    if (Objects.isNull(parameter)) {
      return new Annotation[0];
    }
    try {
      final Method method = parameter.getClass().getMethod("getParameterAnnotations");
      return (Annotation[]) method.invoke(parameter);
    } catch (final Exception ex) {
      return new Annotation[0];
    }
  }

  /**
   * Reflectively extracts parameter type class.
   *
   * @param parameter parameter metadata
   * @return parameter type
   */
  public Class<?> extractParameterType(final Object parameter) {
    if (Objects.isNull(parameter)) {
      return Object.class;
    }
    try {
      final Method method = parameter.getClass().getMethod("getParameterType");
      return (Class<?>) method.invoke(parameter);
    } catch (final Exception ex) {
      return Object.class;
    }
  }

  /**
   * Reflectively extracts parameter name.
   *
   * @param parameter parameter metadata
   * @return parameter name string
   */
  public String extractParameterName(final Object parameter) {
    if (Objects.isNull(parameter)) {
      return ResolverConstant.EMPTY_STRING;
    }
    try {
      final Method method = parameter.getClass().getMethod("getParameterName");
      final Object name = method.invoke(parameter);
      if (Objects.nonNull(name)) {
        return name.toString();
      }
    } catch (final Exception ex) {
      // Ignored
    }
    return ResolverConstant.EMPTY_STRING;
  }
}
