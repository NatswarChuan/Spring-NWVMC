package io.github.natswarchuan.common.util;

import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.common.constant.MethodHandleConstant;
import java.lang.invoke.CallSite;
import java.lang.invoke.LambdaMetafactory;
import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.invoke.MethodType;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.util.Locale;
import java.util.Objects;
import java.util.function.BiConsumer;
import java.util.function.Function;
import lombok.extern.slf4j.Slf4j;

/**
 * Pure Java utility compiling and caching zero-overhead {@link LambdaMetafactory} getters and
 * setters for JavaBean and record properties.
 *
 * <p>Compiled {@link Function} and {@link BiConsumer} instances execute at near-native JIT speed
 * and fall back safely to cached {@link MethodHandle} dispatch if module encapsulation prevents
 * metafactory binding.
 *
 * @author NatswarChuan
 * @version 0.0.3
 * @since 2026-11-15
 */
@Slf4j
public final class LambdaAccessorUtil {

  private LambdaAccessorUtil() {
    throw new UnsupportedOperationException(CommonConstant.MSG_UTILITY_CLASS);
  }

  /**
   * Resolves or compiles a cached {@link LambdaMetafactory} property getter {@link Function}.
   *
   * @param targetClass concrete bean class
   * @param propertyName JavaBean property name
   * @param <T> target bean type
   * @param <R> property return type
   * @return compiled {@link Function} getter, or {@code null} when fallback is required
   */
  @SuppressWarnings("unchecked")
  public static <T, R> Function<T, R> resolveLambdaGetter(
      final Class<T> targetClass, final String propertyName) {
    if (Objects.isNull(targetClass)) {
      return null;
    }
    if (Objects.isNull(propertyName)) {
      return null;
    }
    final String cacheKey =
        PropertyDescriptorCacheUtil.buildSignatureKey(
            targetClass, MethodHandleConstant.KEY_PREFIX_LAMBDA_GET + propertyName, null);
    final Function<?, ?> cached = MethodHandleConstant.LAMBDA_GETTER_CACHE.get(cacheKey);
    if (Objects.nonNull(cached)) {
      return (Function<T, R>) cached;
    }
    final Method getterMethod = resolveBeanGetterMethod(targetClass, propertyName);
    return compileLambdaGetter(targetClass, getterMethod, cacheKey);
  }

  /**
   * Compiles and caches a {@link LambdaMetafactory} {@link Function} bound to a getter method.
   *
   * @param targetClass target bean class
   * @param getterMethod zero-argument non-static getter method
   * @param cacheKey precomputed cache key
   * @param <T> target bean type
   * @param <R> boxed return type
   * @return compiled {@link Function}, or {@code null} on metafactory fallback
   */
  @SuppressWarnings("unchecked")
  public static <T, R> Function<T, R> compileLambdaGetter(
      final Class<T> targetClass, final Method getterMethod, final String cacheKey) {
    if (Objects.isNull(getterMethod)) {
      return null;
    }
    if (Modifier.isStatic(getterMethod.getModifiers())) {
      return null;
    }
    try {
      final MethodHandles.Lookup lookup =
          MethodHandles.privateLookupIn(getterMethod.getDeclaringClass(), MethodHandles.lookup());
      final MethodHandle implHandle = lookup.unreflect(getterMethod);
      final Class<?> boxedReturn = boxType(getterMethod.getReturnType());
      final CallSite site =
          LambdaMetafactory.metafactory(
              lookup,
              MethodHandleConstant.METHOD_APPLY,
              MethodHandleConstant.INVOKED_FUNCTION_TYPE,
              MethodHandleConstant.SAM_FUNCTION_TYPE,
              implHandle,
              MethodType.methodType(boxedReturn, targetClass));
      final Function<T, R> function = (Function<T, R>) site.getTarget().invokeExact();
      MethodHandleConstant.LAMBDA_GETTER_CACHE.putIfAbsent(cacheKey, function);
      return function;
    } catch (final Throwable ex) {
      log.debug(MethodHandleConstant.LOG_LAMBDA_METAFACTORY_FALLBACK, cacheKey, ex.getMessage(), ex);
      return null;
    }
  }

  /**
   * Resolves or compiles a cached {@link LambdaMetafactory} property setter {@link BiConsumer}.
   *
   * @param targetClass concrete bean class
   * @param propertyName JavaBean property name
   * @param <T> target bean type
   * @param <V> property value type
   * @return compiled {@link BiConsumer} setter, or {@code null} when fallback is required
   */
  @SuppressWarnings("unchecked")
  public static <T, V> BiConsumer<T, V> resolveLambdaSetter(
      final Class<T> targetClass, final String propertyName) {
    if (Objects.isNull(targetClass)) {
      return null;
    }
    if (Objects.isNull(propertyName)) {
      return null;
    }
    final String cacheKey =
        PropertyDescriptorCacheUtil.buildSignatureKey(
            targetClass, MethodHandleConstant.KEY_PREFIX_LAMBDA_SET + propertyName, null);
    final BiConsumer<?, ?> cached = MethodHandleConstant.LAMBDA_SETTER_CACHE.get(cacheKey);
    if (Objects.nonNull(cached)) {
      return (BiConsumer<T, V>) cached;
    }
    final Method setterMethod = resolveBeanSetterMethod(targetClass, propertyName);
    return compileLambdaSetter(targetClass, setterMethod, cacheKey);
  }

  /**
   * Compiles and caches a {@link LambdaMetafactory} {@link BiConsumer} bound to a setter method.
   *
   * @param targetClass target bean class
   * @param setterMethod single-argument non-static setter method
   * @param cacheKey precomputed cache key
   * @param <T> target bean type
   * @param <V> property value type
   * @return compiled {@link BiConsumer}, or {@code null} on metafactory fallback
   */
  @SuppressWarnings("unchecked")
  public static <T, V> BiConsumer<T, V> compileLambdaSetter(
      final Class<T> targetClass, final Method setterMethod, final String cacheKey) {
    if (Objects.isNull(setterMethod)) {
      return null;
    }
    if (Modifier.isStatic(setterMethod.getModifiers())) {
      return null;
    }
    if (setterMethod.getParameterCount() != MethodHandleConstant.SETTER_PARAM_COUNT) {
      return null;
    }
    try {
      final MethodHandles.Lookup lookup =
          MethodHandles.privateLookupIn(setterMethod.getDeclaringClass(), MethodHandles.lookup());
      final MethodHandle implHandle = lookup.unreflect(setterMethod);
      final Class<?> boxedParam =
          boxType(setterMethod.getParameterTypes()[CommonConstant.ZERO]);
      final CallSite site =
          LambdaMetafactory.metafactory(
              lookup,
              MethodHandleConstant.METHOD_ACCEPT,
              MethodHandleConstant.INVOKED_BI_CONSUMER_TYPE,
              MethodHandleConstant.SAM_BI_CONSUMER_TYPE,
              implHandle,
              MethodType.methodType(void.class, targetClass, boxedParam));
      final BiConsumer<T, V> consumer = (BiConsumer<T, V>) site.getTarget().invokeExact();
      MethodHandleConstant.LAMBDA_SETTER_CACHE.putIfAbsent(cacheKey, consumer);
      return consumer;
    } catch (final Throwable ex) {
      log.debug(MethodHandleConstant.LOG_LAMBDA_METAFACTORY_FALLBACK, cacheKey, ex.getMessage(), ex);
      return null;
    }
  }

  /**
   * Resolves a zero-argument getter {@link Method} using {@code getX}, {@code isX}, or record naming.
   *
   * @param targetClass target class
   * @param propertyName property identifier
   * @return resolved getter {@link Method}, or {@code null} if not found
   */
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

  /**
   * Resolves a single-argument setter {@link Method} matching field type or public overload.
   *
   * @param targetClass target class
   * @param propertyName property identifier
   * @return resolved setter {@link Method}, or {@code null} if not found
   */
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

  /**
   * Finds the first public non-static single-argument method matching the target name.
   *
   * @param targetClass target class
   * @param methodName exact setter method name
   * @return matching {@link Method}, or {@code null} if absent
   */
  public static Method findSingleArgPublicMethod(
      final Class<?> targetClass, final String methodName) {
    for (final Method candidate : targetClass.getMethods()) {
      if (isMatchingSingleArgSetter(candidate, methodName)) {
        return candidate;
      }
    }
    return null;
  }

  /**
   * Validates whether a candidate method is a non-static single-argument method with matching name.
   *
   * @param candidate candidate public method
   * @param methodName expected method name
   * @return {@code true} if candidate qualifies as a JavaBean setter
   */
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

  /**
   * Resolves wrapper class for primitive types during {@link LambdaMetafactory} compilation.
   *
   * @param candidateType primitive or reference class
   * @return boxed reference class when primitive, otherwise {@code candidateType}
   */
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

  /**
   * Capitalizes the first character of a JavaBean property name using root locale rules.
   *
   * @param propertyName raw property name
   * @return capitalized property suffix
   */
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
