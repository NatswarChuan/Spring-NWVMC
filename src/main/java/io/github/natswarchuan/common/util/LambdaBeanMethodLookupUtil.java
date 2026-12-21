package io.github.natswarchuan.common.util;

import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.common.constant.MethodHandleConstant;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.util.Locale;
import java.util.Objects;

/**
 * Pure Java utility resolving getter/setter methods, boxing primitives, and capitalizing JavaBean
 * property names for {@link LambdaAccessorUtil}.
 *
 * @author NatswarChuan
 * @version 0.1.4
 * @since 2026-12-21
 */
public final class LambdaBeanMethodLookupUtil {

  private LambdaBeanMethodLookupUtil() {
    throw new UnsupportedOperationException(CommonConstant.MSG_UTILITY_CLASS);
  }

  /** Resolves a zero-argument getter {@link Method} using {@code getX}, {@code isX}, or record naming. */
  public static Method resolveBeanGetterMethod(
      final Class<?> targetClass, final String propertyName) {
    final String capitalized = capitalizePropertyName(propertyName);
    final Method standardGetter =
        ReflectionMetadataCacheUtil.resolveMethod(
            targetClass, MethodHandleConstant.PREFIX_GET + capitalized);
    if (Objects.nonNull(standardGetter)) {
      return standardGetter;
    }
    final Method booleanGetter =
        ReflectionMetadataCacheUtil.resolveMethod(
            targetClass, MethodHandleConstant.PREFIX_IS + capitalized);
    if (Objects.nonNull(booleanGetter)) {
      return booleanGetter;
    }
    return ReflectionMetadataCacheUtil.resolveMethod(targetClass, propertyName);
  }

  /** Resolves a single-argument setter {@link Method} matching field type or public overload. */
  public static Method resolveBeanSetterMethod(
      final Class<?> targetClass, final String propertyName) {
    final String setterName = MethodHandleConstant.PREFIX_SET + capitalizePropertyName(propertyName);
    final Field field = ReflectionMetadataCacheUtil.resolveFieldByName(targetClass, propertyName);
    if (Objects.isNull(field)) {
      return findSingleArgPublicMethod(targetClass, setterName);
    }
    final Method typedSetter =
        ReflectionMetadataCacheUtil.resolveMethod(targetClass, setterName, field.getType());
    if (Objects.nonNull(typedSetter)) {
      return typedSetter;
    }
    return findSingleArgPublicMethod(targetClass, setterName);
  }

  /** Finds the first public non-static single-argument method matching the target name. */
  public static Method findSingleArgPublicMethod(
      final Class<?> targetClass, final String methodName) {
    for (final Method candidate : targetClass.getMethods()) {
      if (isMatchingSingleArgSetter(candidate, methodName)) {
        return candidate;
      }
    }
    return null;
  }

  /** Validates whether a candidate method is a non-static single-argument setter. */
  public static boolean isMatchingSingleArgSetter(
      final Method candidate, final String methodName) {
    if (Modifier.isStatic(candidate.getModifiers())) {
      return false;
    }
    if (candidate.getParameterCount() != MethodHandleConstant.SETTER_PARAM_COUNT) {
      return false;
    }
    return Objects.equals(candidate.getName(), methodName);
  }

  /** Resolves wrapper class for primitive types during {@code LambdaMetafactory} compilation. */
  public static Class<?> boxType(final Class<?> candidateType) {
    if (Objects.isNull(candidateType)) {
      return null;
    }
    final Class<?> boxed = MethodHandleConstant.PRIMITIVE_WRAPPER_TYPES.get(candidateType);
    if (Objects.nonNull(boxed)) {
      return boxed;
    }
    return candidateType;
  }

  /** Capitalizes the first character of a JavaBean property name using root locale rules. */
  public static String capitalizePropertyName(final String propertyName) {
    if (Objects.isNull(propertyName)) {
      return CommonConstant.EMPTY_STRING;
    }
    if (propertyName.isEmpty()) {
      return CommonConstant.EMPTY_STRING;
    }
    final String firstUpper =
        propertyName.substring(CommonConstant.ZERO, CommonConstant.ONE).toUpperCase(Locale.ROOT);
    return firstUpper + propertyName.substring(CommonConstant.ONE);
  }
}
