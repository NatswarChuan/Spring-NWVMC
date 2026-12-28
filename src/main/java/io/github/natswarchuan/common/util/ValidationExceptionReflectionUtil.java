package io.github.natswarchuan.common.util;

import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.common.constant.ReflectionBridgeConstant;
import io.github.natswarchuan.common.dto.ReflectionTypeResolutionDto;
import java.lang.reflect.Constructor;
import java.util.Objects;

/**
 * Pure Java reflection utility constructing host {@code MethodArgumentNotValidException}
 * instances when Spring Validation is present on the classpath.
 *
 * @author NatswarChuan
 * @version 0.0.1
 * @since 2026-11-15
 */
public final class ValidationExceptionReflectionUtil {

  private ValidationExceptionReflectionUtil() {
    throw new UnsupportedOperationException(CommonConstant.MSG_UTILITY_CLASS);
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
    final Class<?> bindingResultImplClass = ReflectionMetadataCacheUtil.resolveClass(
        ReflectionBridgeConstant.CLASS_BEAN_PROPERTY_BINDING_RESULT);
    final Class<?> exceptionClass = ReflectionMetadataCacheUtil.resolveClass(
        ReflectionBridgeConstant.CLASS_METHOD_ARGUMENT_NOT_VALID_EXCEPTION);
    final Class<?> methodParamClass =
        ReflectionMetadataCacheUtil.resolveClass(ReflectionBridgeConstant.CLASS_METHOD_PARAMETER);
    final Class<?> bindingResultClass =
        ReflectionMetadataCacheUtil.resolveClass(ReflectionBridgeConstant.CLASS_BINDING_RESULT);
    if (Objects.isNull(bindingResultImplClass)) {
      return null;
    }
    if (Objects.isNull(exceptionClass)) {
      return null;
    }
    return instantiateValidationException(
        ReflectionTypeResolutionDto.builder()
            .bindingResultImplClass(bindingResultImplClass)
            .exceptionClass(exceptionClass)
            .ctorTypes(resolveExceptionCtorTypes(methodParamClass, bindingResultClass))
            .parameter(parameter)
            .build());
  }

  /**
   * Resolves constructor parameter classes used when building MethodArgumentNotValidException.
   *
   * @param methodParamClass Spring MethodParameter class
   * @param bindingResultClass Spring BindingResult class
   * @return two-element parameter type array or empty array if unavailable
   */
  public static Class<?>[] resolveExceptionCtorTypes(
      final Class<?> methodParamClass, final Class<?> bindingResultClass) {
    if (Objects.isNull(methodParamClass)) {
      return new Class<?>[CommonConstant.ZERO];
    }
    if (Objects.isNull(bindingResultClass)) {
      return new Class<?>[CommonConstant.ZERO];
    }
    return new Class<?>[] {methodParamClass, bindingResultClass};
  }

  /**
   * Reflectively constructs BeanPropertyBindingResult and wraps it into validation exception.
   *
   * @param ctx descriptor holding binding result class, exception class, ctor types, and parameter
   * @return constructed exception or {@code null}
   */
  public static Exception instantiateValidationException(final ReflectionTypeResolutionDto ctx) {
    final Class<?>[] ctorTypes = ctx.getCtorTypes();
    if (ctorTypes.length < CommonConstant.TWO) {
      return null;
    }
    final Constructor<?> bindingCtor = ReflectionMetadataCacheUtil.resolveConstructor(
        ctx.getBindingResultImplClass(), Object.class, String.class);
    final Constructor<?> exCtor =
        ReflectionMetadataCacheUtil.resolveConstructor(ctx.getExceptionClass(), ctorTypes);
    if (Objects.isNull(bindingCtor)) {
      return null;
    }
    if (Objects.isNull(exCtor)) {
      return null;
    }
    try {
      final Object bindingResult =
          bindingCtor.newInstance(CommonConstant.EMPTY_STRING, CommonConstant.METHOD_CREATE);
      final Object built = exCtor.newInstance(ctx.getParameter(), bindingResult);
      if (built instanceof Exception createdException) {
        return createdException;
      }
      return null;
    } catch (final Exception ex) {
      return null;
    }
  }
}

