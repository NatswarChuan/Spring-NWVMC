package io.github.natswarchuan.common.util;

import io.github.natswarchuan.common.constant.CommonConstant;
import java.lang.annotation.Annotation;
import java.lang.reflect.AnnotatedElement;
import java.lang.reflect.Method;
import java.util.HashSet;
import java.util.Objects;
import java.util.Set;
import lombok.extern.slf4j.Slf4j;

/**
 * Pure Java annotation inspection utility replacing host {@code AnnotationUtils}.
 *
 * <p>Supports recursive cycle-safe composed Meta-Annotation resolution and string/boolean
 * attribute extraction without compile-time Spring imports.
 *
 * @author NatswarChuan
 * @version 0.0.3
 * @since 2026-11-07
 */
@Slf4j
public final class AnnotationReflectionUtil {

  private AnnotationReflectionUtil() {
    throw new UnsupportedOperationException(CommonConstant.MSG_UTILITY_CLASS);
  }

  /**
   * Checks if an element carries a direct or recursively composed Meta-Annotation matching name.
   *
   * @param element class, method, or field to inspect
   * @param annotationName simple name or FQCN
   * @return {@code true} if annotation matches directly or via composed meta-annotations
   */
  public static boolean hasAnnotation(final AnnotatedElement element, final String annotationName) {
    if (Objects.isNull(element)) {
      return false;
    }
    if (Objects.isNull(annotationName)) {
      return false;
    }
    return hasAnnotationRecursive(element, annotationName, new HashSet<>());
  }

  /**
   * Recursively walks meta-annotations with cycle protection, skipping {@code java.lang.annotation}.
   *
   * @param element annotated element or annotation type
   * @param targetName target simple or FQCN name
   * @param visited visited annotation types preventing cycles
   * @return {@code true} when target annotation is discovered
   */
  public static boolean hasAnnotationRecursive(
      final AnnotatedElement element,
      final String targetName,
      final Set<Class<? extends Annotation>> visited) {
    for (final Annotation annotation : element.getAnnotations()) {
      final Class<? extends Annotation> type = annotation.annotationType();
      if (matchesAnnotationName(type, targetName)) {
        return true;
      }
      if (!shouldTraverseMetaAnnotation(type, visited)) {
        continue;
      }
      if (hasAnnotationRecursive(type, targetName, visited)) {
        return true;
      }
    }
    return false;
  }

  /**
   * Finds a direct or recursively composed Meta-Annotation instance by annotation type.
   *
   * @param <A> annotation type
   * @param element annotated element
   * @param annotationClass target annotation class
   * @return direct or composed annotation instance, or {@code null}
   */
  public static <A extends Annotation> A findAnnotation(
      final AnnotatedElement element, final Class<A> annotationClass) {
    if (Objects.isNull(element)) {
      return null;
    }
    if (Objects.isNull(annotationClass)) {
      return null;
    }
    final A direct = element.getAnnotation(annotationClass);
    if (Objects.nonNull(direct)) {
      return direct;
    }
    return findMetaAnnotationRecursive(element, annotationClass, new HashSet<>());
  }

  /**
   * Recursively searches composed meta-annotations for the requested annotation class.
   *
   * @param <A> target annotation type
   * @param element current annotated element or annotation class
   * @param targetClass target annotation class
   * @param visited visited annotation types preventing infinite recursion
   * @return resolved annotation instance or {@code null}
   */
  public static <A extends Annotation> A findMetaAnnotationRecursive(
      final AnnotatedElement element,
      final Class<A> targetClass,
      final Set<Class<? extends Annotation>> visited) {
    for (final Annotation annotation : element.getAnnotations()) {
      final Class<? extends Annotation> type = annotation.annotationType();
      if (!shouldTraverseMetaAnnotation(type, visited)) {
        continue;
      }
      final A direct = type.getAnnotation(targetClass);
      if (Objects.nonNull(direct)) {
        return direct;
      }
      final A nested = findMetaAnnotationRecursive(type, targetClass, visited);
      if (Objects.nonNull(nested)) {
        return nested;
      }
    }
    return null;
  }

  /**
   * Checks whether an annotation simple name or FQCN matches the target string.
   *
   * @param type annotation type
   * @param targetName expected simple name or FQCN
   * @return {@code true} if matched
   */
  public static boolean matchesAnnotationName(
      final Class<? extends Annotation> type, final String targetName) {
    if (Objects.equals(type.getSimpleName(), targetName)) {
      return true;
    }
    return Objects.equals(type.getName(), targetName);
  }

  /**
   * Marks unvisited non-JDK annotation types for recursive meta-annotation traversal.
   *
   * @param type annotation class
   * @param visited cycle detection set
   * @return {@code true} if eligible for recursion
   */
  public static boolean shouldTraverseMetaAnnotation(
      final Class<? extends Annotation> type, final Set<Class<? extends Annotation>> visited) {
    if (Objects.equals(type.getPackageName(), Annotation.class.getPackageName())) {
      return false;
    }
    return visited.add(type);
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
      final Annotation annotation, final String attributeName, final String defaultValue) {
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
      return extractStringFromResult(method.invoke(annotation), defaultValue);
    } catch (final Exception ex) {
      log.debug(
          CommonConstant.STR_ATTRIBUTE_READ_FAILED_ON,
          attributeName,
          annotation.annotationType().getSimpleName(),
          ex.getMessage(),
          ex);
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
  public static String extractFirstArrayString(final String[] array, final String defaultValue) {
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
  public static String[] getStringArrayAttribute(
      final Annotation annotation, final String attributeName) {
    if (Objects.isNull(annotation)) {
      return new String[CommonConstant.ZERO];
    }
    if (Objects.isNull(attributeName)) {
      return new String[CommonConstant.ZERO];
    }
    try {
      final Method method =
          ReflectionMetadataCacheUtil.resolveMethod(annotation.annotationType(), attributeName);
      if (Objects.isNull(method)) {
        return new String[CommonConstant.ZERO];
      }
      final Object result = method.invoke(annotation);
      if (result instanceof String[] array) {
        return array;
      }
      if (result instanceof String single) {
        return new String[] {single};
      }
    } catch (final Exception ex) {
      log.debug(CommonConstant.STR_ARRAY_ATTRIBUTE_READ_FAILED, attributeName, ex.getMessage(), ex);
    }
    return new String[CommonConstant.ZERO];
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
      final Annotation annotation, final String attributeName, final boolean defaultValue) {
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
      log.debug(
          CommonConstant.STR_BOOLEAN_ATTRIBUTE_READ_FAILED_ON,
          attributeName,
          annotation.annotationType().getSimpleName(),
          ex.getMessage(),
          ex);
    }
    return defaultValue;
  }
}
