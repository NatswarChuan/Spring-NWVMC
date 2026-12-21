package io.github.natswarchuan.common.util;

import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.common.constant.MethodHandleConstant;
import java.lang.invoke.CallSite;
import java.lang.invoke.LambdaMetafactory;
import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.invoke.MethodType;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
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
  @SuppressWarnings(CommonConstant.SUPPRESS_UNCHECKED)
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
  @SuppressWarnings(CommonConstant.SUPPRESS_UNCHECKED)
  public static <T, R> Function<T, R> compileLambdaGetter(
      final Class<T> targetClass, final Method getterMethod, final String cacheKey) {
    if (Objects.isNull(getterMethod)) {
      return null;
    }
    if (Modifier.isStatic(getterMethod.getModifiers())) {
      return null;
    }
    if (Objects.nonNull(System.getProperty(MethodHandleConstant.PROPERTY_NATIVE_IMAGE_CODE))) {
      log.debug(MethodHandleConstant.LOG_NATIVE_IMAGE_LAMBDA_SKIP, cacheKey);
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
  @SuppressWarnings(CommonConstant.SUPPRESS_UNCHECKED)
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
  @SuppressWarnings(CommonConstant.SUPPRESS_UNCHECKED)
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
    if (Objects.nonNull(System.getProperty(MethodHandleConstant.PROPERTY_NATIVE_IMAGE_CODE))) {
      log.debug(MethodHandleConstant.LOG_NATIVE_IMAGE_LAMBDA_SKIP, cacheKey);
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

  /** Resolves a zero-argument getter {@link Method} using {@code getX}, {@code isX}, or record naming. */
  public static Method resolveBeanGetterMethod(
      final Class<?> targetClass, final String propertyName) {
    return LambdaBeanMethodLookupUtil.resolveBeanGetterMethod(targetClass, propertyName);
  }

  /** Resolves a single-argument setter {@link Method} matching field type or public overload. */
  public static Method resolveBeanSetterMethod(
      final Class<?> targetClass, final String propertyName) {
    return LambdaBeanMethodLookupUtil.resolveBeanSetterMethod(targetClass, propertyName);
  }

  /** Finds the first public non-static single-argument method matching the target name. */
  public static Method findSingleArgPublicMethod(
      final Class<?> targetClass, final String methodName) {
    return LambdaBeanMethodLookupUtil.findSingleArgPublicMethod(targetClass, methodName);
  }

  /** Validates whether a candidate method is a non-static single-argument setter. */
  public static boolean isMatchingSingleArgSetter(
      final Method candidate, final String methodName) {
    return LambdaBeanMethodLookupUtil.isMatchingSingleArgSetter(candidate, methodName);
  }

  /** Resolves wrapper class for primitive types during {@code LambdaMetafactory} compilation. */
  public static Class<?> boxType(final Class<?> candidateType) {
    return LambdaBeanMethodLookupUtil.boxType(candidateType);
  }

  /** Capitalizes the first character of a JavaBean property name using root locale rules. */
  public static String capitalizePropertyName(final String propertyName) {
    return LambdaBeanMethodLookupUtil.capitalizePropertyName(propertyName);
  }
}
