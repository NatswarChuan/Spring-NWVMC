package io.github.natswarchuan.common.util;

import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.common.constant.ReflectionCacheConstant;
import java.beans.BeanInfo;
import java.beans.Introspector;
import java.beans.PropertyDescriptor;
import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.reflect.Method;
import java.util.Collection;
import java.util.Collections;
import java.util.HashMap;
import java.util.Map;
import java.util.Objects;

/**
 * High-performance reflection utility caching JavaBean {@link PropertyDescriptor}s,
 * JIT-inlineable getter {@link MethodHandle}s, and signature keys in L1 caches.
 *
 * @author NatswarChuan
 * @version 0.0.1
 * @since 2026-11-14
 */
public final class PropertyDescriptorCacheUtil {

  private PropertyDescriptorCacheUtil() {
    throw new UnsupportedOperationException(CommonConstant.MSG_UTILITY_CLASS);
  }

  /**
   * Resolves a JavaBean {@link PropertyDescriptor} by property name in O(1) time.
   *
   * @param targetClass target class to inspect
   * @param propertyName property name
   * @return PropertyDescriptor instance, or {@code null} if not found
   */
  public static PropertyDescriptor resolvePropertyDescriptor(
      final Class<?> targetClass, final String propertyName) {
    if (Objects.isNull(targetClass)) {
      return null;
    }
    if (Objects.isNull(propertyName)) {
      return null;
    }
    final Map<String, PropertyDescriptor> descMap = resolveDescriptorMap(targetClass);
    return descMap.get(propertyName);
  }

  /**
   * Resolves all cached {@link PropertyDescriptor} instances for a target class in O(1) time.
   *
   * @param targetClass target class
   * @return unmodifiable collection of PropertyDescriptor instances
   */
  public static Collection<PropertyDescriptor> resolveAllPropertyDescriptors(
      final Class<?> targetClass) {
    if (Objects.isNull(targetClass)) {
      return Collections.emptyList();
    }
    return resolveDescriptorMap(targetClass).values();
  }

  /**
   * Resolves or computes the unmodifiable property descriptor map for {@code targetClass}.
   *
   * @param targetClass target class
   * @return unmodifiable map of property descriptors
   */
  public static Map<String, PropertyDescriptor> resolveDescriptorMap(final Class<?> targetClass) {
    final Map<String, PropertyDescriptor> cached =
        ReflectionCacheConstant.PROPERTY_DESCRIPTOR_CACHE.get(targetClass);
    if (Objects.nonNull(cached)) {
      return cached;
    }
    final Map<String, PropertyDescriptor> built = buildPropertyDescriptorMap(targetClass);
    ReflectionCacheConstant.PROPERTY_DESCRIPTOR_CACHE.putIfAbsent(targetClass, built);
    return built;
  }

  /**
   * Resolves a JIT-inlineable getter {@link MethodHandle} for a property in O(1) cached time.
   *
   * @param targetClass target class
   * @param propertyName property name
   * @return cached getter MethodHandle, or {@code null} if unavailable
   */
  public static MethodHandle resolveReadMethodHandle(
      final Class<?> targetClass, final String propertyName) {
    if (Objects.isNull(targetClass)) {
      return null;
    }
    if (Objects.isNull(propertyName)) {
      return null;
    }
    final String key =
        targetClass.getName() + ReflectionCacheConstant.CACHE_KEY_DELIMITER + propertyName;
    final MethodHandle cached = ReflectionCacheConstant.READ_METHOD_HANDLE_CACHE.get(key);
    if (Objects.nonNull(cached)) {
      return cached;
    }
    final PropertyDescriptor descriptor = resolvePropertyDescriptor(targetClass, propertyName);
    if (Objects.isNull(descriptor)) {
      return null;
    }
    final Method readMethod = descriptor.getReadMethod();
    if (Objects.isNull(readMethod)) {
      return null;
    }
    try {
      readMethod.trySetAccessible();
      final MethodHandle handle = MethodHandles.lookup().unreflect(readMethod);
      ReflectionCacheConstant.READ_METHOD_HANDLE_CACHE.putIfAbsent(key, handle);
      return handle;
    } catch (final Exception ignored) {
      return null;
    }
  }

  /**
   * Introspects a class once and builds an unmodifiable map of property descriptors.
   *
   * @param targetClass target class
   * @return unmodifiable map of property name to PropertyDescriptor
   */
  public static Map<String, PropertyDescriptor> buildPropertyDescriptorMap(
      final Class<?> targetClass) {
    try {
      final BeanInfo beanInfo = Introspector.getBeanInfo(targetClass);
      final PropertyDescriptor[] descriptors = beanInfo.getPropertyDescriptors();
      final Map<String, PropertyDescriptor> map = new HashMap<>(descriptors.length * 2);
      for (final PropertyDescriptor desc : descriptors) {
        map.put(desc.getName(), desc);
      }
      return Collections.unmodifiableMap(map);
    } catch (final Exception ignored) {
      return Collections.emptyMap();
    }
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
    final StringBuilder builder = new StringBuilder(128);
    builder.append(targetClass.getName());
    builder.append(ReflectionCacheConstant.CACHE_KEY_DELIMITER);
    builder.append(memberName);
    builder.append(ReflectionCacheConstant.CACHE_KEY_DELIMITER);
    if (Objects.isNull(paramTypes)) {
      return builder.toString();
    }
    for (final Class<?> paramType : paramTypes) {
      appendParamTypeName(builder, paramType);
    }
    return builder.toString();
  }

  /**
   * Appends a single parameter type name to the signature builder when non-null.
   *
   * @param builder target signature string builder
   * @param paramType parameter type class or {@code null}
   */
  public static void appendParamTypeName(
      final StringBuilder builder, final Class<?> paramType) {
    if (Objects.isNull(paramType)) {
      return;
    }
    builder.append(paramType.getName());
    builder.append(ReflectionCacheConstant.PARAM_KEY_SEPARATOR);
  }
}

