package io.github.natswarchuan.common.util;

import io.github.natswarchuan.common.constant.CommonConstant;
import jakarta.persistence.Persistence;
import jakarta.persistence.PersistenceUtil;
import java.lang.reflect.Method;
import java.util.Objects;

/**
 * Pure Java utility unwrapping Hibernate/ByteBuddy lazy proxies and checking JPA load state via
 * {@link Persistence#getPersistenceUtil()} without compile-time Hibernate imports.
 *
 * @author NatswarChuan
 * @version 0.1.4
 * @since 2026-12-21
 */
public final class JpaProxyUnwrapUtil {

  private JpaProxyUnwrapUtil() {
    throw new UnsupportedOperationException(CommonConstant.MSG_UTILITY_CLASS);
  }

  /**
   * Returns {@code true} if the candidate object appears to be a Hibernate/ByteBuddy lazy proxy.
   *
   * @param candidate target instance
   * @return {@code true} when proxy marker is present
   */
  public static boolean isProxyInstance(final Object candidate) {
    if (Objects.isNull(candidate)) {
      return false;
    }
    return isProxyClass(candidate.getClass());
  }

  /**
   * Returns {@code true} if the candidate class represents a generated Hibernate proxy subclass.
   *
   * @param candidateClass class descriptor
   * @return {@code true} when class name matches proxy marker
   */
  public static boolean isProxyClass(final Class<?> candidateClass) {
    if (Objects.isNull(candidateClass)) {
      return false;
    }
    final String name = candidateClass.getName();
    if (name.contains(CommonConstant.TOKEN_HIBERNATE_PROXY_CLASS)) {
      return true;
    }
    for (final Class<?> iface : candidateClass.getInterfaces()) {
      if (iface.getName().endsWith(CommonConstant.TOKEN_HIBERNATE_PROXY)) {
        return true;
      }
    }
    return false;
  }

  /**
   * Resolves the real persistent entity class behind a Hibernate proxy without initializing it.
   *
   * @param candidate entity or proxy instance
   * @return persistent domain class, or {@code null} when input is null
   */
  public static Class<?> resolveRealEntityClass(final Object candidate) {
    if (Objects.isNull(candidate)) {
      return null;
    }
    final Class<?> rawClass = candidate.getClass();
    if (!isProxyClass(rawClass)) {
      return rawClass;
    }
    final Class<?> persistent = resolvePersistentClassFromProxy(candidate);
    if (Objects.nonNull(persistent)) {
      return persistent;
    }
    final Class<?> superClass = rawClass.getSuperclass();
    if (Objects.nonNull(superClass)) {
      return superClass;
    }
    return rawClass;
  }

  /** Reads persistent entity class from Hibernate lazy initializer when available. */
  public static Class<?> resolvePersistentClassFromProxy(final Object candidate) {
    final Object initializer = invokeLazyInitializer(candidate);
    if (Objects.isNull(initializer)) {
      return null;
    }
    return invokePersistentClass(initializer);
  }

  /**
   * Unwraps a Hibernate proxy to its underlying target instance when already initialized.
   *
   * @param candidate entity or proxy instance
   * @return unwrapped entity instance, or {@code candidate} if not a proxy or uninitialized
   */
  public static Object unwrapIfProxy(final Object candidate) {
    if (Objects.isNull(candidate)) {
      return null;
    }
    if (!isProxyInstance(candidate)) {
      return candidate;
    }
    final Object initializer = invokeLazyInitializer(candidate);
    if (Objects.isNull(initializer)) {
      return candidate;
    }
    if (isUninitialized(initializer)) {
      return candidate;
    }
    return invokeGetImplementation(initializer, candidate);
  }

  /**
   * Checks whether an entity or attribute is loaded according to JPA {@link PersistenceUtil}.
   *
   * @param candidate entity instance
   * @param attributeName attribute name (nullable for root entity check)
   * @return {@code true} when loaded or non-JPA POJO
   */
  public static boolean isLoaded(final Object candidate, final String attributeName) {
    if (Objects.isNull(candidate)) {
      return true;
    }
    try {
      final PersistenceUtil util = Persistence.getPersistenceUtil();
      if (Objects.isNull(attributeName)) {
        return util.isLoaded(candidate);
      }
      return util.isLoaded(candidate, attributeName);
    } catch (final Exception ex) {
      return true;
    }
  }

  /**
   * Reflectively reads Hibernate's {@code LazyInitializer} object from a proxy instance.
   *
   * @param proxy candidate proxy instance
   * @return initializer object or {@code null}
   */
  public static Object invokeLazyInitializer(final Object proxy) {
    try {
      final Method m =
          ReflectionMetadataCacheUtil.resolveMethod(
              proxy.getClass(), CommonConstant.METHOD_GET_LAZY_INITIALIZER);
      if (Objects.isNull(m)) {
        return null;
      }
      return m.invoke(proxy);
    } catch (final Exception ex) {
      return null;
    }
  }

  /**
   * Checks {@code LazyInitializer#isUninitialized()} safely via reflection.
   *
   * @param initializer lazy initializer instance
   * @return {@code true} if uninitialized
   */
  public static boolean isUninitialized(final Object initializer) {
    try {
      final Method m =
          ReflectionMetadataCacheUtil.resolveMethod(
              initializer.getClass(), CommonConstant.METHOD_IS_UNINITIALIZED);
      if (Objects.isNull(m)) {
        return false;
      }
      return Boolean.TRUE.equals(m.invoke(initializer));
    } catch (final Exception ex) {
      return false;
    }
  }

  /**
   * Resolves {@code LazyInitializer#getPersistentClass()} safely via reflection.
   *
   * @param initializer lazy initializer instance
   * @return persistent class or {@code null}
   */
  public static Class<?> invokePersistentClass(final Object initializer) {
    try {
      final Method m =
          ReflectionMetadataCacheUtil.resolveMethod(
              initializer.getClass(), CommonConstant.METHOD_GET_PERSISTENT_CLASS);
      if (Objects.isNull(m)) {
        return null;
      }
      return (Class<?>) m.invoke(initializer);
    } catch (final Exception ex) {
      return null;
    }
  }

  /**
   * Calls {@code LazyInitializer#getImplementation()} returning fallback on failure.
   *
   * @param initializer lazy initializer instance
   * @param fallback fallback reference
   * @return unwrapped target entity or {@code fallback}
   */
  public static Object invokeGetImplementation(final Object initializer, final Object fallback) {
    try {
      final Method m =
          ReflectionMetadataCacheUtil.resolveMethod(
              initializer.getClass(), CommonConstant.METHOD_GET_IMPLEMENTATION);
      if (Objects.isNull(m)) {
        return fallback;
      }
      final Object target = m.invoke(initializer);
      return Objects.requireNonNullElse(target, fallback);
    } catch (final Exception ex) {
      return fallback;
    }
  }
}
