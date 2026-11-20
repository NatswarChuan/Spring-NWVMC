package io.github.natswarchuan.common.util;

import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.common.constant.MethodHandleConstant;
import io.github.natswarchuan.common.constant.ReflectionCacheConstant;
import java.lang.invoke.LambdaMetafactory;
import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.util.Objects;
import java.util.function.BiConsumer;
import java.util.function.Function;
import lombok.extern.slf4j.Slf4j;

/**
 * Pure Java zero-overhead dynamic dispatch cache using {@link MethodHandle} and {@link
 * LambdaMetafactory}.
 *
 * <p>Resolves and caches unreflected {@link MethodHandle} instances for methods, constructors, and
 * fields alongside compiled {@link Function}/{@link BiConsumer} accessors delegated to {@link
 * LambdaAccessorUtil}.
 *
 * @author NatswarChuan
 * @version 0.0.3
 * @since 2026-11-15
 */
@Slf4j
public final class MethodHandleCacheUtil {

  private MethodHandleCacheUtil() {
    throw new UnsupportedOperationException(CommonConstant.MSG_UTILITY_CLASS);
  }

  /**
   * Resolves and caches a {@link MethodHandle} for the target method signature.
   *
   * @param targetClass declaring or subclass runtime type
   * @param methodName exact Java method name
   * @param paramTypes exact parameter types
   * @return cached {@link MethodHandle}, or {@code null} if inaccessible or missing
   */
  public static MethodHandle resolveMethodHandle(
      final Class<?> targetClass, final String methodName, final Class<?>... paramTypes) {
    if (Objects.isNull(targetClass)) {
      return null;
    }
    if (Objects.isNull(methodName)) {
      return null;
    }
    final String cacheKey =
        PropertyDescriptorCacheUtil.buildSignatureKey(targetClass, methodName, paramTypes);
    final MethodHandle cached = ReflectionCacheConstant.METHOD_HANDLE_CACHE.get(cacheKey);
    if (Objects.nonNull(cached)) {
      return cached;
    }
    final Method method =
        ReflectionMetadataCacheUtil.resolveMethod(targetClass, methodName, paramTypes);
    return unreflectMethodAndCache(method, cacheKey);
  }

  /**
   * Unreflects a resolved {@link Method} into a {@link MethodHandle} and registers it in L1 cache.
   *
   * @param method resolved reflection method
   * @param cacheKey precomputed signature cache key
   * @return unreflected {@link MethodHandle}, or {@code null} on access failure
   */
  public static MethodHandle unreflectMethodAndCache(
      final Method method, final String cacheKey) {
    if (Objects.isNull(method)) {
      return null;
    }
    final MethodHandle handle = createUnreflectedMethodHandle(method);
    if (Objects.isNull(handle)) {
      return null;
    }
    final MethodHandle existing =
        ReflectionCacheConstant.METHOD_HANDLE_CACHE.putIfAbsent(cacheKey, handle);
    if (Objects.nonNull(existing)) {
      return existing;
    }
    return handle;
  }

  /**
   * Creates an unreflected {@link MethodHandle} preferring {@code publicLookup()} for public APIs.
   *
   * @param method target reflection method
   * @return unreflected {@link MethodHandle}, or {@code null} if unreflect fails
   */
  public static MethodHandle createUnreflectedMethodHandle(final Method method) {
    if (Objects.isNull(method)) {
      return null;
    }
    if (isPublicApiMethod(method)) {
      try {
        return MethodHandles.publicLookup().unreflect(method).asFixedArity();
      } catch (final IllegalAccessException ignored) {
        log.debug(MethodHandleConstant.LOG_METHOD_HANDLE_FALLBACK, method.getName(), ignored);
      }
    }
    try {
      method.trySetAccessible();
      return MethodHandles.lookup().unreflect(method).asFixedArity();
    } catch (final Exception ex) {
      log.debug(MethodHandleConstant.LOG_METHOD_HANDLE_FALLBACK, method.getName(), ex.getMessage(), ex);
      return null;
    }
  }

  /**
   * Checks whether both the method and its declaring class carry {@code public} visibility.
   *
   * @param method target reflection method
   * @return {@code true} if publicly visible across modules
   */
  public static boolean isPublicApiMethod(final Method method) {
    if (Objects.isNull(method)) {
      return false;
    }
    if (!Modifier.isPublic(method.getModifiers())) {
      return false;
    }
    return Modifier.isPublic(method.getDeclaringClass().getModifiers());
  }

  /**
   * Resolves and caches a constructor {@link MethodHandle} for zero-reflection instantiation.
   *
   * @param targetClass target concrete class
   * @param paramTypes constructor parameter types
   * @return cached constructor {@link MethodHandle}, or {@code null} if not found
   */
  public static MethodHandle resolveConstructorHandle(
      final Class<?> targetClass, final Class<?>... paramTypes) {
    if (Objects.isNull(targetClass)) {
      return null;
    }
    final String cacheKey =
        PropertyDescriptorCacheUtil.buildSignatureKey(
            targetClass, MethodHandleConstant.KEY_PREFIX_CONSTRUCTOR, paramTypes);
    final MethodHandle cached = ReflectionCacheConstant.CONSTRUCTOR_HANDLE_CACHE.get(cacheKey);
    if (Objects.nonNull(cached)) {
      return cached;
    }
    final Constructor<?> ctor =
        ReflectionMetadataCacheUtil.resolveConstructor(targetClass, paramTypes);
    return unreflectConstructorAndCache(ctor, cacheKey);
  }

  /**
   * Unreflects a resolved {@link Constructor} into a {@link MethodHandle} and stores it in cache.
   *
   * @param constructor resolved constructor
   * @param cacheKey precomputed cache key
   * @return cached constructor {@link MethodHandle}, or {@code null} on failure
   */
  public static MethodHandle unreflectConstructorAndCache(
      final Constructor<?> constructor, final String cacheKey) {
    if (Objects.isNull(constructor)) {
      return null;
    }
    try {
      constructor.trySetAccessible();
      final MethodHandle handle =
          MethodHandles.lookup().unreflectConstructor(constructor).asFixedArity();
      final MethodHandle existing =
          ReflectionCacheConstant.CONSTRUCTOR_HANDLE_CACHE.putIfAbsent(cacheKey, handle);
      if (Objects.nonNull(existing)) {
        return existing;
      }
      return handle;
    } catch (final Exception ex) {
      log.debug(
          MethodHandleConstant.LOG_CONSTRUCTOR_HANDLE_FAILED,
          constructor.getDeclaringClass().getName(),
          ex.getMessage(),
          ex);
      return null;
    }
  }

  /**
   * Resolves and caches an unreflected field getter {@link MethodHandle}.
   *
   * @param targetClass target class declaring or inheriting the field
   * @param fieldName exact field identifier
   * @return cached field getter {@link MethodHandle}, or {@code null} if unavailable
   */
  public static MethodHandle resolveFieldGetterHandle(
      final Class<?> targetClass, final String fieldName) {
    if (Objects.isNull(targetClass)) {
      return null;
    }
    if (Objects.isNull(fieldName)) {
      return null;
    }
    final String cacheKey =
        PropertyDescriptorCacheUtil.buildSignatureKey(
            targetClass, MethodHandleConstant.KEY_PREFIX_FIELD_GET + fieldName, null);
    final MethodHandle cached = ReflectionCacheConstant.FIELD_GETTER_HANDLE_CACHE.get(cacheKey);
    if (Objects.nonNull(cached)) {
      return cached;
    }
    final Field field = ReflectionMetadataCacheUtil.resolveFieldByName(targetClass, fieldName);
    return unreflectFieldHandle(field, cacheKey, true);
  }

  /**
   * Resolves and caches an unreflected field setter {@link MethodHandle}.
   *
   * @param targetClass target class declaring or inheriting the field
   * @param fieldName exact field identifier
   * @return cached field setter {@link MethodHandle}, or {@code null} if unavailable
   */
  public static MethodHandle resolveFieldSetterHandle(
      final Class<?> targetClass, final String fieldName) {
    if (Objects.isNull(targetClass)) {
      return null;
    }
    if (Objects.isNull(fieldName)) {
      return null;
    }
    final String cacheKey =
        PropertyDescriptorCacheUtil.buildSignatureKey(
            targetClass, MethodHandleConstant.KEY_PREFIX_FIELD_SET + fieldName, null);
    final MethodHandle cached = ReflectionCacheConstant.FIELD_SETTER_HANDLE_CACHE.get(cacheKey);
    if (Objects.nonNull(cached)) {
      return cached;
    }
    final Field field = ReflectionMetadataCacheUtil.resolveFieldByName(targetClass, fieldName);
    return unreflectFieldHandle(field, cacheKey, false);
  }

  /**
   * Unreflects a field getter or setter {@link MethodHandle} and registers it in L1 cache.
   *
   * @param field resolved reflection field
   * @param cacheKey precomputed field cache key
   * @param isGetter {@code true} for getter handle, {@code false} for setter handle
   * @return unreflected {@link MethodHandle}, or {@code null} on access failure
   */
  public static MethodHandle unreflectFieldHandle(
      final Field field, final String cacheKey, final boolean isGetter) {
    if (Objects.isNull(field)) {
      return null;
    }
    try {
      field.trySetAccessible();
      final MethodHandle handle;
      if (isGetter) {
        handle = MethodHandles.lookup().unreflectGetter(field);
        ReflectionCacheConstant.FIELD_GETTER_HANDLE_CACHE.putIfAbsent(cacheKey, handle);
      } else {
        handle = MethodHandles.lookup().unreflectSetter(field);
        ReflectionCacheConstant.FIELD_SETTER_HANDLE_CACHE.putIfAbsent(cacheKey, handle);
      }
      return handle;
    } catch (final Exception ex) {
      log.debug(
          MethodHandleConstant.LOG_FIELD_HANDLE_FAILED, field.getName(), ex.getMessage(), ex);
      return null;
    }
  }

  /**
   * Resolves a zero-overhead {@link LambdaMetafactory} getter {@link Function} via {@link
   * LambdaAccessorUtil}.
   *
   * @param targetClass concrete bean class
   * @param propertyName JavaBean property name
   * @param <T> target bean type
   * @param <R> property return type
   * @return compiled {@link Function} getter, or {@code null} when fallback is required
   */
  public static <T, R> Function<T, R> resolveLambdaGetter(
      final Class<T> targetClass, final String propertyName) {
    return LambdaAccessorUtil.resolveLambdaGetter(targetClass, propertyName);
  }

  /**
   * Resolves a zero-overhead {@link LambdaMetafactory} setter {@link BiConsumer} via {@link
   * LambdaAccessorUtil}.
   *
   * @param targetClass concrete bean class
   * @param propertyName JavaBean property name
   * @param <T> target bean type
   * @param <V> property value type
   * @return compiled {@link BiConsumer} setter, or {@code null} when fallback is required
   */
  public static <T, V> BiConsumer<T, V> resolveLambdaSetter(
      final Class<T> targetClass, final String propertyName) {
    return LambdaAccessorUtil.resolveLambdaSetter(targetClass, propertyName);
  }
}
