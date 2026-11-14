package io.github.natswarchuan.config.resolver;

import io.github.natswarchuan.common.constant.BridgeConstant;
import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.common.constant.ResolverConstant;
import io.github.natswarchuan.common.util.AnnotationReflectionHelper;
import io.github.natswarchuan.core.annotation.AutoVariable;
import java.lang.annotation.Annotation;
import java.lang.reflect.Method;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import lombok.extern.slf4j.Slf4j;

/**
 * Method argument resolver resolving method parameters annotated with {@link AutoVariable}.
 *
 * <p>Extracts URI template path variables (e.g. {@code /api/v1/products/{id}}) and binds them
 * into strongly-typed parameter types such as {@link UUID}, {@link Long}, or {@link String}.
 *
 * <p>Pure Java component declaring zero compile-time Spring WebMVC imports.
 *
 * @author NatswarChuan
 * @version 0.0.1
 * @since 2026-11-08
 */
@Slf4j
public class AutoVariableMethodArgumentResolver {

  /**
   * Checks whether parameter is annotated with @AutoVariable.
   *
   * @param parameter parameter descriptor
   * @return true if supported
   */
  public boolean supportsParameter(final Object parameter) {
    if (Objects.isNull(parameter)) {
      return false;
    }
    final Annotation[] annotations = extractParameterAnnotations(parameter);
    for (final Annotation annotation : annotations) {
      final String simpleName = annotation.annotationType().getSimpleName();
      if (Objects.equals(simpleName, ResolverConstant.ANNOTATION_AUTO_VARIABLE)) {
        return true;
      }
      if (Objects.equals(simpleName, ResolverConstant.ANNOTATION_FRAMEWORK_VARIABLE)) {
        return true;
      }
    }
    return false;
  }

  /**
   * Resolves path variable from URI template variables attribute.
   *
   * @param parameter method parameter metadata
   * @param mavContainer model container
   * @param webRequest native web request
   * @param binderFactory binder factory
   * @return converted typed path variable value
   */
  public Object resolveArgument(
      final Object parameter,
      final Object mavContainer,
      final Object webRequest,
      final Object binderFactory) {
    final Annotation autoVar = resolveAutoVariableAnnotation(parameter);
    final String varName = resolveVariableName(parameter, autoVar);

    final Map<String, String> uriVariables = extractUriTemplateVariables(webRequest);
    if (Objects.isNull(uriVariables)) {
      return null;
    }

    final String rawValue = uriVariables.get(varName);
    if (Objects.isNull(rawValue)) {
      return null;
    }
    if (rawValue.trim().isEmpty()) {
      return null;
    }

    final Class<?> paramType = extractParameterType(parameter);
    return convertPathValue(rawValue, paramType);
  }

  /**
   * Extracts URI template variables map from web request attribute reflectively.
   *
   * @param webRequest native request
   * @return map of URI variables or null
   */
  @SuppressWarnings("unchecked")
  public Map<String, String> extractUriTemplateVariables(final Object webRequest) {
    if (Objects.isNull(webRequest)) {
      return null;
    }
    try {
      final Method method = webRequest.getClass().getMethod("getAttribute", String.class, int.class);
      return (Map<String, String>) method.invoke(
          webRequest,
          BridgeConstant.ATTR_URI_TEMPLATE_VARIABLES,
          CommonConstant.ZERO
      );
    } catch (final Exception ex) {
      return null;
    }
  }

  /**
   * Finds the AutoVariable or FrameworkVariable annotation on parameter.
   *
   * @param parameter method parameter descriptor
   * @return annotation instance or null
   */
  public Annotation resolveAutoVariableAnnotation(final Object parameter) {
    final Annotation[] annotations = extractParameterAnnotations(parameter);
    for (final Annotation annotation : annotations) {
      final String simpleName = annotation.annotationType().getSimpleName();
      if (Objects.equals(simpleName, ResolverConstant.ANNOTATION_AUTO_VARIABLE)) {
        return annotation;
      }
      if (Objects.equals(simpleName, ResolverConstant.ANNOTATION_FRAMEWORK_VARIABLE)) {
        return annotation;
      }
    }
    return null;
  }

  /**
   * Determines variable name from annotation or parameter metadata.
   *
   * @param parameter method parameter
   * @param autoVar annotation instance
   * @return variable identifier string
   */
  public String resolveVariableName(final Object parameter, final Annotation autoVar) {
    if (Objects.nonNull(autoVar)) {
      final String nameAttr = AnnotationReflectionHelper.getStringAttribute(autoVar, "name", ResolverConstant.EMPTY_STRING);
      if (!nameAttr.isEmpty()) {
        return nameAttr;
      }
      final String valueAttr = AnnotationReflectionHelper.getStringAttribute(autoVar, "value", ResolverConstant.EMPTY_STRING);
      if (!valueAttr.isEmpty()) {
        return valueAttr;
      }
    }
    return extractParameterName(parameter);
  }

  /**
   * Converts raw string value to parameter type safely.
   *
   * @param rawValue string value
   * @param targetType target Class
   * @return typed instance
   */
  public Object convertPathValue(final String rawValue, final Class<?> targetType) {
    if (String.class.isAssignableFrom(targetType)) {
      return rawValue;
    }
    if (UUID.class.isAssignableFrom(targetType)) {
      return UUID.fromString(rawValue.trim());
    }
    if (Long.TYPE.equals(targetType)) {
      return Long.parseLong(rawValue.trim());
    }
    if (Long.class.isAssignableFrom(targetType)) {
      return Long.valueOf(rawValue.trim());
    }
    if (Integer.TYPE.equals(targetType)) {
      return Integer.parseInt(rawValue.trim());
    }
    if (Integer.class.isAssignableFrom(targetType)) {
      return Integer.valueOf(rawValue.trim());
    }
    if (Boolean.TYPE.equals(targetType)) {
      return Boolean.parseBoolean(rawValue.trim());
    }
    if (Boolean.class.isAssignableFrom(targetType)) {
      return Boolean.valueOf(rawValue.trim());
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
