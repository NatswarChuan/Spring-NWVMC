package io.github.natswarchuan.common.util;

import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.common.constant.ReflectionCacheConstant;
import java.beans.PropertyDescriptor;
import java.lang.annotation.Annotation;
import java.lang.invoke.MethodHandle;
import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * High-throughput lock-free reflection and JavaBean metadata caching utility.
 *
 * <p>Caches {@link Class}, {@link Method}, {@link Constructor}, {@link Field}, and {@link
 * PropertyDescriptor} lookups in memory so that Pure Java runtime bridges and entity engines
 * achieve O(1) zero-allocation lookup speed after initial warm-up.
 *
 * @author NatswarChuan
 * @version 0.0.1
 * @since 2026-11-08
 */
public final class ReflectionMetadataCacheUtil {

  private ReflectionMetadataCacheUtil() {
    throw new UnsupportedOperationException(CommonConstant.MSG_UTILITY_CLASS);
  }

  /**
   * Resolves a class by its fully qualified name using the L1 concurrent cache.
   *
   * @param className fully qualified class name
   * @return resolved Class instance, or null if not found on classpath
   */
  public static Class<?> resolveClass(final String className) {
    if (Objects.isNull(className)) {
      return null;
    }
    final Class<?> cached = ReflectionCacheConstant.CLASS_CACHE.get(className);
    if (Objects.nonNull(cached)) {
      return cached;
    }
    try {
      final Class<?> resolved =
          Class.forName(className, false, ReflectionMetadataCacheUtil.class.getClassLoader());
      ReflectionCacheConstant.CLASS_CACHE.putIfAbsent(className, resolved);
      return resolved;
    } catch (final Exception ignored) {
      return null;
    }
  }

  /**
   * Resolves a public method on a target class using the L1 concurrent cache.
   *
   * @param targetClass target class to inspect
   * @param methodName method name
   * @param paramTypes method parameter types
   * @return resolved accessible Method instance, or null if not found
   */
  public static Method resolveMethod(
      final Class<?> targetClass, final String methodName, final Class<?>... paramTypes) {
    if (Objects.isNull(targetClass)) {
      return null;
    }
    if (Objects.isNull(methodName)) {
      return null;
    }
    final String cacheKey = buildSignatureKey(targetClass, methodName, paramTypes);
    final Method cached = ReflectionCacheConstant.METHOD_CACHE.get(cacheKey);
    if (Objects.nonNull(cached)) {
      return cached;
    }
    try {
      final Method resolved = targetClass.getMethod(methodName, paramTypes);
      resolved.trySetAccessible();
      ReflectionCacheConstant.METHOD_CACHE.putIfAbsent(cacheKey, resolved);
      return resolved;
    } catch (final Exception ignored) {
      return null;
    }
  }

  /**
   * Resolves a constructor on a target class using the L1 concurrent cache.
   *
   * @param targetClass target class to inspect
   * @param paramTypes constructor parameter types
   * @return resolved accessible Constructor instance, or null if not found
   */
  public static Constructor<?> resolveConstructor(
      final Class<?> targetClass, final Class<?>... paramTypes) {
    if (Objects.isNull(targetClass)) {
      return null;
    }
    final String cacheKey = buildSignatureKey(targetClass, CommonConstant.STR_INIT, paramTypes);
    final Constructor<?> cached = ReflectionCacheConstant.CONSTRUCTOR_CACHE.get(cacheKey);
    if (Objects.nonNull(cached)) {
      return cached;
    }
    try {
      final Constructor<?> resolved = targetClass.getDeclaredConstructor(paramTypes);
      resolved.trySetAccessible();
      ReflectionCacheConstant.CONSTRUCTOR_CACHE.putIfAbsent(cacheKey, resolved);
      return resolved;
    } catch (final Exception ignored) {
      return null;
    }
  }

  /**
   * Resolves all declared fields across the class hierarchy using the L1 concurrent cache.
   *
   * @param targetClass target entity or DTO class
   * @return unmodifiable list of accessible Field instances
   */
  public static List<Field> resolveAllHierarchyFields(final Class<?> targetClass) {
    if (Objects.isNull(targetClass)) {
      return Collections.emptyList();
    }
    final List<Field> cached = ReflectionCacheConstant.DECLARED_FIELDS_CACHE.get(targetClass);
    if (Objects.nonNull(cached)) {
      return cached;
    }
    final List<Field> collected = new ArrayList<>();
    Class<?> current = targetClass;
    while (isInspectableHierarchyClass(current)) {
      for (final Field field : current.getDeclaredFields()) {
        field.trySetAccessible();
        collected.add(field);
      }
      current = current.getSuperclass();
    }
    final List<Field> immutableFields = Collections.unmodifiableList(collected);
    ReflectionCacheConstant.DECLARED_FIELDS_CACHE.putIfAbsent(targetClass, immutableFields);
    return immutableFields;
  }

  /**
   * Resolves a single field by name across the class hierarchy in O(1) time without throwing
   * {@link NoSuchFieldException}.
   *
   * @param targetClass target class to inspect
   * @param fieldName field name
   * @return accessible Field instance, or null if not found
   */
  public static Field resolveFieldByName(final Class<?> targetClass, final String fieldName) {
    if (Objects.isNull(targetClass)) {
      return null;
    }
    if (Objects.isNull(fieldName)) {
      return null;
    }
    Map<String, Field> fieldMap = ReflectionCacheConstant.FIELD_BY_NAME_CACHE.get(targetClass);
    if (Objects.isNull(fieldMap)) {
      final List<Field> allFields = resolveAllHierarchyFields(targetClass);
      final Map<String, Field> builtMap = new HashMap<>(allFields.size() * 2);
      for (final Field field : allFields) {
        builtMap.putIfAbsent(field.getName(), field);
      }
      fieldMap = Collections.unmodifiableMap(builtMap);
      ReflectionCacheConstant.FIELD_BY_NAME_CACHE.putIfAbsent(targetClass, fieldMap);
    }
    return fieldMap.get(fieldName);
  }

  /**
   * Resolves a JavaBean {@link PropertyDescriptor} by property name in O(1) time using the L1 cache.
   *
   * @param targetClass target class to inspect
   * @param propertyName property name
   * @return PropertyDescriptor instance, or null if not found
   */
  public static PropertyDescriptor resolvePropertyDescriptor(
      final Class<?> targetClass, final String propertyName) {
    return PropertyDescriptorCacheUtil.resolvePropertyDescriptor(targetClass, propertyName);
  }

  /**
   * Resolves all cached {@link PropertyDescriptor} instances for a target class in O(1) time.
   *
   * @param targetClass target class
   * @return unmodifiable collection of PropertyDescriptor instances
   */
  public static Collection<PropertyDescriptor> resolveAllPropertyDescriptors(
      final Class<?> targetClass) {
    return PropertyDescriptorCacheUtil.resolveAllPropertyDescriptors(targetClass);
  }

  /**
   * Resolves only the hierarchy fields annotated with a specific annotation in O(1) cached time.
   *
   * @param targetClass target entity or DTO class
   * @param annotationClass target annotation class
   * @return unmodifiable list of matching annotated Field instances
   */
  public static List<Field> resolveAnnotatedFields(
      final Class<?> targetClass, final Class<? extends Annotation> annotationClass) {
    if (Objects.isNull(targetClass)) {
      return Collections.emptyList();
    }
    if (Objects.isNull(annotationClass)) {
      return Collections.emptyList();
    }
    final String key =
        targetClass.getName()
            + ReflectionCacheConstant.CACHE_KEY_DELIMITER
            + annotationClass.getName();
    final List<Field> cached = ReflectionCacheConstant.ANNOTATED_FIELDS_CACHE.get(key);
    if (Objects.nonNull(cached)) {
      return cached;
    }
    final List<Field> matched = new ArrayList<>();
    for (final Field field : resolveAllHierarchyFields(targetClass)) {
      if (field.isAnnotationPresent(annotationClass)) {
        matched.add(field);
      }
    }
    final List<Field> immutable = Collections.unmodifiableList(matched);
    ReflectionCacheConstant.ANNOTATED_FIELDS_CACHE.putIfAbsent(key, immutable);
    return immutable;
  }

  /**
   * Resolves a JIT-inlineable getter {@link MethodHandle} for a property in O(1) cached time.
   *
   * @param targetClass target class
   * @param propertyName property name
   * @return cached getter MethodHandle, or null if unavailable
   */
  public static MethodHandle resolveReadMethodHandle(
      final Class<?> targetClass, final String propertyName) {
    return PropertyDescriptorCacheUtil.resolveReadMethodHandle(targetClass, propertyName);
  }

  /**
   * Resolves a class without executing static initializers via the specified class loader.
   *
   * @param className fully qualified class name
   * @param classLoader class loader used for resolution
   * @return resolved Class or {@code null} if unavailable
   */
  public static Class<?> resolveClassNoInit(
      final String className, final ClassLoader classLoader) {
    if (Objects.isNull(className)) {
      return null;
    }
    final Class<?> cached = ReflectionCacheConstant.CLASS_CACHE.get(className);
    if (Objects.nonNull(cached)) {
      return cached;
    }
    try {
      final Class<?> resolved = Class.forName(className, false, classLoader);
      ReflectionCacheConstant.CLASS_CACHE.putIfAbsent(className, resolved);
      return resolved;
    } catch (final Throwable ignored) {
      return null;
    }
  }

  /**
   * Checks whether a class in the inheritance chain is non-null and not {@link Object}.
   *
   * @param candidate class candidate
   * @return true if inspectable
   */
  public static boolean isInspectableHierarchyClass(final Class<?> candidate) {
    if (Objects.isNull(candidate)) {
      return false;
    }
    return !Objects.equals(candidate, Object.class);
  }

  /**
   * Builds a deterministic cache key for a class member signature.
   *
   * @param targetClass target class
   * @param memberName method or constructor name
   * @param paramTypes parameter types array
   * @return deterministic signature key
   */
  public static String buildSignatureKey(
      final Class<?> targetClass, final String memberName, final Class<?>[] paramTypes) {
    return PropertyDescriptorCacheUtil.buildSignatureKey(targetClass, memberName, paramTypes);
  }
}
