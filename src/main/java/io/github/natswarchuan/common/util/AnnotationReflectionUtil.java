package io.github.natswarchuan.common.util;

import io.github.natswarchuan.common.constant.CommonConstant;
import java.lang.annotation.Annotation;
import java.lang.reflect.AnnotatedElement;
import java.lang.reflect.Method;
import java.util.Objects;
import lombok.extern.slf4j.Slf4j;

/**
 * Pure Java annotation inspection utility replacing host {@code AnnotationUtils}.
 *
 * <p>Enables string-based and type-safe annotation scanning without compile-time Spring imports.
 *
 * @author NatswarChuan
 * @version 0.0.1
 * @since 2026-11-07
 */
@Slf4j
public final class AnnotationReflectionUtil {

  private AnnotationReflectionUtil() {
    throw new UnsupportedOperationException(CommonConstant.MSG_UTILITY_CLASS);
  }

  /**
   * Checks if an element has an annotation matching the given simple name or fully qualified name.
   *
   * @param element class, method, or field to inspect
   * @param annotationName simple name (e.g. "RestController") or FQCN
   * @return true if annotation matches
   */
  public static boolean hasAnnotation(final AnnotatedElement element, final String annotationName) {
    if (Objects.isNull(element)) {
      return false;
    }
    if (Objects.isNull(annotationName)) {
      return false;
    }
    final Annotation[] annotations = element.getAnnotations();
    for (final Annotation annotation : annotations) {
      final Class<? extends Annotation> type = annotation.annotationType();
      if (Objects.equals(type.getSimpleName(), annotationName)) {
        return true;
      }
      if (Objects.equals(type.getName(), annotationName)) {
        return true;
      }
      // Check meta-annotations (1-level depth)
      for (final Annotation meta : type.getAnnotations()) {
        final Class<? extends Annotation> metaType = meta.annotationType();
        if (Objects.equals(metaType.getSimpleName(), annotationName)) {
          return true;
        }
      }
    }
    return false;
  }

  /**
   * Finds an annotation by class type on an element.
   *
   * @param <A> annotation type
   * @param element annotated element
   * @param annotationClass annotation class
   * @return annotation instance or null
   */
  public static <A extends Annotation> A findAnnotation(final AnnotatedElement element, final Class<A> annotationClass) {
    if (Objects.isNull(element)) {
      return null;
    }
    if (Objects.isNull(annotationClass)) {
      return null;
    }
    return element.getAnnotation(annotationClass);
  }

  /**
   * Reflectively extracts a String attribute value from an annotation.
   *
   * @param annotation annotation instance
   * @param attributeName attribute method name
   * @param defaultValue fallback value
   * @return extracted string or fallback
   */
  public static String getStringAttribute(
      final Annotation annotation,
      final String attributeName,
      final String defaultValue) {
    if (Objects.isNull(annotation)) {
      return defaultValue;
    }
    if (Objects.isNull(attributeName)) {
      return defaultValue;
    }
    try {
      final Method method =
          ReflectionMetadataCacheUtil.resolveMethod(annotation.annotationType(), attributeName);
      if (Objects.isNull(method)) {
        return defaultValue;
      }
      final Object result = method.invoke(annotation);
      return extractStringFromResult(result, defaultValue);
    } catch (final Exception ex) {
      log.debug(CommonConstant.STR_ATTRIBUTE_READ_FAILED_ON, attributeName, annotation.annotationType().getSimpleName(), ex.getMessage());
    }
    return defaultValue;
  }

  /**
   * Extracts a String from an annotation attribute invocation result.
   *
   * @param result raw attribute invocation result
   * @param defaultValue fallback value
   * @return resolved String value
   */
  public static String extractStringFromResult(final Object result, final String defaultValue) {
    if (Objects.isNull(result)) {
      return defaultValue;
    }
    if (result instanceof String[] array) {
      return extractFirstArrayString(array, defaultValue);
    }
    return result.toString();
  }

  /**
   * Returns first array element or fallback when array is empty.
   *
   * @param array candidate string array
   * @param defaultValue fallback value
   * @return resolved string element
   */
  public static String extractFirstArrayString(
      final String[] array, final String defaultValue) {
    if (array.length > CommonConstant.ZERO) {
      return array[CommonConstant.ZERO];
    }
    return defaultValue;
  }

  /**
   * Reflectively extracts a String array attribute value from an annotation.
   *
   * @param annotation annotation instance
   * @param attributeName attribute method name
   * @return array of strings or empty array
   */
  public static String[] getStringArrayAttribute(final Annotation annotation, final String attributeName) {
    if (Objects.isNull(annotation)) {
      return new String[0];
    }
    if (Objects.isNull(attributeName)) {
      return new String[0];
    }
    try {
      final Method method =
          ReflectionMetadataCacheUtil.resolveMethod(annotation.annotationType(), attributeName);
      if (Objects.isNull(method)) {
        return new String[0];
      }
      final Object result = method.invoke(annotation);
      if (result instanceof String[] array) {
        return array;
      }
      if (result instanceof String single) {
        return new String[]{single};
      }
    } catch (final Exception ex) {
      log.debug(CommonConstant.STR_ARRAY_ATTRIBUTE_READ_FAILED, attributeName, ex.getMessage());
    }
    return new String[0];
  }

  /**
   * Reflectively extracts a boolean attribute value from an annotation.
   *
   * @param annotation annotation instance
   * @param attributeName attribute method name
   * @param defaultValue fallback boolean value
   * @return extracted boolean or fallback
   */
  public static boolean getBooleanAttribute(
      final Annotation annotation,
      final String attributeName,
      final boolean defaultValue) {
    if (Objects.isNull(annotation)) {
      return defaultValue;
    }
    if (Objects.isNull(attributeName)) {
      return defaultValue;
    }
    try {
      final Method method =
          ReflectionMetadataCacheUtil.resolveMethod(annotation.annotationType(), attributeName);
      if (Objects.isNull(method)) {
        return defaultValue;
      }
      final Object result = method.invoke(annotation);
      if (result instanceof Boolean boolVal) {
        return boolVal;
      }
    } catch (final Exception ex) {
      log.debug(CommonConstant.STR_BOOLEAN_ATTRIBUTE_READ_FAILED_ON, attributeName, annotation.annotationType().getSimpleName(), ex.getMessage());
    }
    return defaultValue;
  }
}
