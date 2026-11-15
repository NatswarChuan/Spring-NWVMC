package io.github.natswarchuan.common.util;

import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.common.constant.ReflectionBridgeConstant;
import java.lang.annotation.Annotation;
import java.lang.reflect.Method;
import java.lang.reflect.Type;
import java.util.Objects;

/**
 * Pure Java reflection adapter for host {@code MethodParameter}, {@code NativeWebRequest}, and
 * Servlet request/response handles backed by {@link ReflectionMetadataCacheUtil}.
 *
 * <p>Eliminates per-request uncached {@code Class.getMethod} / {@code Class.forName} allocations
 * across dynamic argument resolvers, return value handlers, and exception handlers.
 *
 * @author NatswarChuan
 * @version 0.0.1
 * @since 2026-11-14
 */
public final class MethodParameterReflectionUtil {

  private MethodParameterReflectionUtil() {
    throw new UnsupportedOperationException(CommonConstant.MSG_UTILITY_CLASS);
  }

  /**
   * Resolves all runtime annotations attached to the given parameter descriptor.
   *
   * @param parameter host MethodParameter instance
   * @return array of annotations, empty if unavailable
   */
  public static Annotation[] resolveParameterAnnotations(final Object parameter) {
    final Object result =
        invokeZeroArg(parameter, ReflectionBridgeConstant.METHOD_GET_PARAMETER_ANNOTATIONS);
    if (result instanceof Annotation[] annotations) {
      return annotations;
    }
    return new Annotation[CommonConstant.ZERO];
  }

  /**
   * Searches parameter annotations for an annotation whose simple class name matches the target.
   *
   * @param parameter host MethodParameter instance
   * @param simpleName expected annotation simple class name
   * @return matching annotation or {@code null}
   */
  public static Annotation findAnnotationBySimpleName(
      final Object parameter, final String simpleName) {
    if (Objects.isNull(simpleName)) {
      return null;
    }
    final Annotation[] annotations = resolveParameterAnnotations(parameter);
    for (final Annotation annotation : annotations) {
      if (Objects.equals(annotation.annotationType().getSimpleName(), simpleName)) {
        return annotation;
      }
    }
    return null;
  }

  /**
   * Evaluates whether a parameter carries an annotation matching the given simple name.
   *
   * @param parameter host MethodParameter instance
   * @param simpleName expected annotation simple class name
   * @return {@code true} if matching annotation is present
   */
  public static boolean hasAnnotationSimpleName(final Object parameter, final String simpleName) {
    return Objects.nonNull(findAnnotationBySimpleName(parameter, simpleName));
  }

  /**
   * Resolves the declared Java class of the target method parameter.
   *
   * @param parameter host MethodParameter instance
   * @return declared parameter Class or {@code null}
   */
  public static Class<?> resolveParameterType(final Object parameter) {
    final Object result =
        invokeZeroArg(parameter, ReflectionBridgeConstant.METHOD_GET_PARAMETER_TYPE);
    if (result instanceof Class<?> parameterClass) {
      return parameterClass;
    }
    return null;
  }

  /**
   * Resolves the declared generic {@link Type} of the target method parameter.
   *
   * @param parameter host MethodParameter instance
   * @return declared generic Type or {@code null}
   */
  public static Type resolveGenericParameterType(final Object parameter) {
    final Object result =
        invokeZeroArg(parameter, ReflectionBridgeConstant.METHOD_GET_GENERIC_PARAMETER_TYPE);
    if (result instanceof Type genericType) {
      return genericType;
    }
    return null;
  }

  /**
   * Resolves the parameter name declared on the host {@code MethodParameter}.
   *
   * @param parameter host MethodParameter instance
   * @return parameter name or {@code null}
   */
  public static String resolveParameterName(final Object parameter) {
    final Object result =
        invokeZeroArg(parameter, ReflectionBridgeConstant.METHOD_GET_PARAMETER_NAME);
    if (result instanceof String paramName) {
      return paramName;
    }
    return null;
  }

  /**
   * Resolves the containing controller class declared on a {@code MethodParameter}.
   *
   * @param parameter host MethodParameter instance
   * @return containing class or {@code Object.class} when unavailable
   */
  public static Class<?> resolveContainingClass(final Object parameter) {
    final Object result =
        invokeZeroArg(parameter, ReflectionBridgeConstant.METHOD_GET_CONTAINING_CLASS);
    if (result instanceof Class<?> containingClass) {
      return containingClass;
    }
    return Object.class;
  }

  /**
   * Evaluates reflectively whether the underlying controller method carries an annotation class.
   *
   * @param parameter host MethodParameter instance
   * @param annotationClass target annotation class
   * @return {@code true} if the annotation is present on the method
   */
  public static boolean hasMethodAnnotation(
      final Object parameter, final Class<? extends Annotation> annotationClass) {
    if (Objects.isNull(parameter)) {
      return false;
    }
    if (Objects.isNull(annotationClass)) {
      return false;
    }
    final Method method =
        ReflectionMetadataCacheUtil.resolveMethod(
            parameter.getClass(),
            ReflectionBridgeConstant.METHOD_HAS_METHOD_ANNOTATION,
            Class.class);
    if (Objects.isNull(method)) {
      return false;
    }
    try {
      final Object result = method.invoke(parameter, annotationClass);
      return Boolean.TRUE.equals(result);
    } catch (final Exception ex) {
      return false;
    }
  }

  /**
   * Marks the Spring {@code ModelAndViewContainer} as handled reflectively.
   *
   * @param mavContainer host ModelAndViewContainer instance
   * @param handled handled flag
   */
  public static void setRequestHandled(final Object mavContainer, final boolean handled) {
    if (Objects.isNull(mavContainer)) {
      return;
    }
    final Method method =
        ReflectionMetadataCacheUtil.resolveMethod(
            mavContainer.getClass(),
            ReflectionBridgeConstant.METHOD_SET_REQUEST_HANDLED,
            boolean.class);
    if (Objects.isNull(method)) {
      return;
    }
    try {
      method.invoke(mavContainer, handled);
    } catch (final Exception ignored) {
      // Standalone invocation without ModelAndViewContainer
    }
  }

  /**
   * Invokes a cached zero-argument method on a non-null target handle.
   *
   * @param target target instance
   * @param methodName method name
   * @return invocation result or {@code null}
   */
  public static Object invokeZeroArg(final Object target, final String methodName) {
    if (Objects.isNull(target)) {
      return null;
    }
    final Method method =
        ReflectionMetadataCacheUtil.resolveMethod(target.getClass(), methodName);
    if (Objects.isNull(method)) {
      return null;
    }
    try {
      return method.invoke(target);
    } catch (final Exception ex) {
      return null;
    }
  }

  /**
   * Invokes a cached single-String-argument method on a non-null target handle.
   *
   * @param target target instance
   * @param methodName method name
   * @param arg single String argument
   * @return invocation result or {@code null}
   */
  public static Object invokeSingleStringArg(
      final Object target, final String methodName, final String arg) {
    if (Objects.isNull(target)) {
      return null;
    }
    if (Objects.isNull(arg)) {
      return null;
    }
    final Method method =
        ReflectionMetadataCacheUtil.resolveMethod(target.getClass(), methodName, String.class);
    if (Objects.isNull(method)) {
      return null;
    }
    try {
      return method.invoke(target, arg);
    } catch (final Exception ex) {
      return null;
    }
  }
}
