package io.github.natswarchuan.common.util;

import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.common.constant.ErrorConstant;
import io.github.natswarchuan.core.annotation.AuditTrail;
import io.github.natswarchuan.core.annotation.AutoCacheEvict;
import io.github.natswarchuan.core.annotation.AutoCacheable;
import io.github.natswarchuan.core.annotation.EntityCircuitBreaker;
import io.github.natswarchuan.core.annotation.EntityRetry;
import io.github.natswarchuan.module.cache.http.annotation.HttpCacheable;
import io.github.natswarchuan.core.annotation.Idempotent;
import io.github.natswarchuan.module.event.annotation.PublishCloudEvent;
import io.github.natswarchuan.core.annotation.RateLimit;
import io.github.natswarchuan.core.annotation.TrackExecutionTime;
import io.github.natswarchuan.module.datasource.annotation.TargetDataSource;
import io.github.natswarchuan.module.datasource.annotation.TargetDatabasePlatform;
import io.github.natswarchuan.module.lock.annotation.DistributedLock;
import io.github.natswarchuan.exception.InvalidConfigurationException;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.util.Objects;

/**
 * Pure Java validator failing fast when host Spring beans declare {@code final} classes or methods
 * annotated with CGLIB-proxied Spring-NWVMC aspects.
 *
 * @author NatswarChuan
 * @version 0.1.4
 * @since 2026-12-21
 */
public final class AopTargetProxyabilityValidatorUtil {

  private AopTargetProxyabilityValidatorUtil() {
    throw new UnsupportedOperationException(CommonConstant.MSG_UTILITY_CLASS);
  }

  /**
   * Verifies that a bean class carrying class-level or method-level AOP annotations is proxyable.
   *
   * @param beanClass candidate host bean class
   * @throws InvalidConfigurationException when a {@code final} class or method blocks AOP weaving
   */
  public static void assertProxyableAopTarget(final Class<?> beanClass) {
    if (Objects.isNull(beanClass)) {
      return;
    }
    if (beanClass.isInterface()) {
      return;
    }
    final boolean classAnnotated = hasNwvmcAopAnnotation(beanClass);
    if (classAnnotated) {
      assertClassNotFinal(beanClass);
    }
    for (final Method method : beanClass.getDeclaredMethods()) {
      assertMethodProxyable(beanClass, method, classAnnotated);
    }
  }

  /**
   * Checks whether a single method triggers AOP weaving and rejects {@code final} modifiers.
   *
   * @param beanClass declaring bean class
   * @param method declared method
   * @param classAnnotated {@code true} if class carries a proxied AOP annotation
   */
  public static void assertMethodProxyable(
      final Class<?> beanClass, final Method method, final boolean classAnnotated) {
    final boolean methodAnnotated = hasNwvmcAopAnnotation(method);
    if (!methodAnnotated) {
      return;
    }
    if (Modifier.isFinal(beanClass.getModifiers())) {
      assertClassNotFinal(beanClass);
    }
    if (Modifier.isFinal(method.getModifiers())) {
      throw new InvalidConfigurationException(
          ErrorConstant.ERR_STATE_MACHINE_CONFIG,
          String.format(
              ErrorConstant.MSG_FINAL_AOP_TARGET_UNSUPPORTED,
              beanClass.getName(),
              method.getName()));
    }
    if (classAnnotated) {
      return;
    }
  }

  /**
   * Fails fast when a proxied bean class declares the {@code final} modifier.
   *
   * @param beanClass target bean class
   */
  public static void assertClassNotFinal(final Class<?> beanClass) {
    if (!Modifier.isFinal(beanClass.getModifiers())) {
      return;
    }
    throw new InvalidConfigurationException(
        ErrorConstant.ERR_INVALID_CONFIGURATION,
        String.format(
            ErrorConstant.MSG_FINAL_AOP_TARGET_UNSUPPORTED,
            beanClass.getName(),
            beanClass.getSimpleName()));
  }

  /** Checks whether a class carries any CGLIB-woven Spring-NWVMC aspect annotation. */
  public static boolean hasNwvmcAopAnnotation(final Class<?> beanClass) {
    return hasCoreAopAnnotation(beanClass) || hasResilienceOrEventAopAnnotation(beanClass);
  }

  /** Checks core cache, lock, idempotency, datasource, audit, and profiling class annotations. */
  public static boolean hasCoreAopAnnotation(final Class<?> beanClass) {
    if (AnnotationReflectionUtil.hasAnnotation(beanClass, AutoCacheable.class.getSimpleName())) {
      return true;
    }
    if (AnnotationReflectionUtil.hasAnnotation(beanClass, AutoCacheEvict.class.getSimpleName())) {
      return true;
    }
    if (AnnotationReflectionUtil.hasAnnotation(beanClass, DistributedLock.class.getSimpleName())) {
      return true;
    }
    if (AnnotationReflectionUtil.hasAnnotation(beanClass, Idempotent.class.getSimpleName())) {
      return true;
    }
    if (AnnotationReflectionUtil.hasAnnotation(
        beanClass, TargetDataSource.class.getSimpleName())) {
      return true;
    }
    if (AnnotationReflectionUtil.hasAnnotation(
        beanClass, TargetDatabasePlatform.class.getSimpleName())) {
      return true;
    }
    if (AnnotationReflectionUtil.hasAnnotation(beanClass, AuditTrail.class.getSimpleName())) {
      return true;
    }
    return AnnotationReflectionUtil.hasAnnotation(
        beanClass, TrackExecutionTime.class.getSimpleName());
  }

  /** Checks resilience, rate-limit, HTTP cache, and cloud-event class annotations. */
  public static boolean hasResilienceOrEventAopAnnotation(final Class<?> beanClass) {
    if (AnnotationReflectionUtil.hasAnnotation(
        beanClass, EntityCircuitBreaker.class.getSimpleName())) {
      return true;
    }
    if (AnnotationReflectionUtil.hasAnnotation(beanClass, EntityRetry.class.getSimpleName())) {
      return true;
    }
    if (AnnotationReflectionUtil.hasAnnotation(beanClass, HttpCacheable.class.getSimpleName())) {
      return true;
    }
    if (AnnotationReflectionUtil.hasAnnotation(
        beanClass, PublishCloudEvent.class.getSimpleName())) {
      return true;
    }
    return AnnotationReflectionUtil.hasAnnotation(beanClass, RateLimit.class.getSimpleName());
  }

  /** Checks whether a method carries any CGLIB-woven Spring-NWVMC aspect annotation. */
  public static boolean hasNwvmcAopAnnotation(final Method method) {
    return hasCoreAopAnnotation(method) || hasResilienceOrEventAopAnnotation(method);
  }

  /** Checks core cache, lock, idempotency, datasource, audit, and profiling method annotations. */
  public static boolean hasCoreAopAnnotation(final Method method) {
    if (method.isAnnotationPresent(AutoCacheable.class)) {
      return true;
    }
    if (method.isAnnotationPresent(AutoCacheEvict.class)) {
      return true;
    }
    if (method.isAnnotationPresent(DistributedLock.class)) {
      return true;
    }
    if (method.isAnnotationPresent(Idempotent.class)) {
      return true;
    }
    if (method.isAnnotationPresent(TargetDataSource.class)) {
      return true;
    }
    if (method.isAnnotationPresent(TargetDatabasePlatform.class)) {
      return true;
    }
    if (method.isAnnotationPresent(AuditTrail.class)) {
      return true;
    }
    return method.isAnnotationPresent(TrackExecutionTime.class);
  }

  /** Checks resilience, rate-limit, HTTP cache, and cloud-event method annotations. */
  public static boolean hasResilienceOrEventAopAnnotation(final Method method) {
    if (method.isAnnotationPresent(EntityCircuitBreaker.class)) {
      return true;
    }
    if (method.isAnnotationPresent(EntityRetry.class)) {
      return true;
    }
    if (method.isAnnotationPresent(HttpCacheable.class)) {
      return true;
    }
    if (method.isAnnotationPresent(PublishCloudEvent.class)) {
      return true;
    }
    return method.isAnnotationPresent(RateLimit.class);
  }
}
