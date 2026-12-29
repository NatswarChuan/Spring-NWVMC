package io.github.natswarchuan.core.bridge;

import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.common.util.ReflectionMetadataCacheUtil;
import java.lang.annotation.Annotation;
import java.lang.reflect.Method;
import java.util.Collections;
import java.util.Map;
import java.util.Objects;
import lombok.extern.slf4j.Slf4j;

/**
 * Pure Java reflection bridge querying Spring {@code ApplicationContext} bean existence,
 * annotation-indexed beans, and publishing domain events without compile-time Spring imports.
 *
 * @author NatswarChuan
 * @version 0.0.1
 * @since 2026-11-15
 */
@Slf4j
public final class SpringContextBeanLookupBridge {

  private SpringContextBeanLookupBridge() {
    throw new UnsupportedOperationException(CommonConstant.MSG_UTILITY_CLASS);
  }

  /**
   * Dynamically checks if a bean exists in the Spring context.
   *
   * @param applicationContext Spring context instance
   * @param beanName bean name
   * @return {@code true} if bean exists
   */
  public static boolean containsBean(final Object applicationContext, final String beanName) {
    if (Objects.isNull(applicationContext)) {
      return false;
    }
    if (Objects.isNull(beanName)) {
      return false;
    }
    try {
      final Method method = ReflectionMetadataCacheUtil.resolveMethod(
          applicationContext.getClass(), CommonConstant.STR_CONTAINS_BEAN, String.class);
      if (Objects.isNull(method)) {
        return false;
      }
      return Boolean.TRUE.equals(method.invoke(applicationContext, beanName));
    } catch (final Exception ex) {
      return false;
    }
  }

  /**
   * Dynamically retrieves all beans with a given annotation from Spring ApplicationContext.
   *
   * @param applicationContext Spring context instance
   * @param annotationType annotation class
   * @return map of bean names to bean instances
   */
  @SuppressWarnings(CommonConstant.SUPPRESS_UNCHECKED)
  public static Map<String, Object> getBeansWithAnnotation(
      final Object applicationContext, final Class<? extends Annotation> annotationType) {
    if (Objects.isNull(applicationContext)) {
      return Collections.emptyMap();
    }
    if (Objects.isNull(annotationType)) {
      return Collections.emptyMap();
    }
    try {
      final Method method = ReflectionMetadataCacheUtil.resolveMethod(
          applicationContext.getClass(),
          CommonConstant.STR_GET_BEANS_WITH_ANNOTATION,
          Class.class);
      if (Objects.isNull(method)) {
        return Collections.emptyMap();
      }
      final Object result = method.invoke(applicationContext, annotationType);
      if (result instanceof Map<?, ?> resultMap) {
        return (Map<String, Object>) resultMap;
      }
      return Collections.emptyMap();
    } catch (final Exception ex) {
      log.debug(CommonConstant.STR_REFLECTIVE_GET_BEANS_WITH_ANNOTATION, ex.getMessage(), ex);
      return Collections.emptyMap();
    }
  }

  /**
   * Dynamically retrieves all beans of the requested type from a Spring ApplicationContext.
   *
   * @param <T> required contract type
   * @param applicationContext Spring context instance
   * @param requiredType contract class
   * @return map of bean names to instances, or empty map when unavailable
   */
  @SuppressWarnings(CommonConstant.SUPPRESS_UNCHECKED)
  public static <T> Map<String, T> getBeansOfType(
      final Object applicationContext, final Class<T> requiredType) {
    if (Objects.isNull(applicationContext)) {
      return Collections.emptyMap();
    }
    if (Objects.isNull(requiredType)) {
      return Collections.emptyMap();
    }
    try {
      final Method method = ReflectionMetadataCacheUtil.resolveMethod(
          applicationContext.getClass(),
          io.github.natswarchuan.common.constant.BridgeConstant.STR_GET_BEANS_OF_TYPE,
          Class.class);
      if (Objects.isNull(method)) {
        return Collections.emptyMap();
      }
      final Object result = method.invoke(applicationContext, requiredType);
      if (result instanceof Map<?, ?> resultMap) {
        return (Map<String, T>) resultMap;
      }
      return Collections.emptyMap();
    } catch (final Exception ex) {
      log.debug(CommonConstant.STR_REFLECTIVE_GET_BEANS_WITH_ANNOTATION, ex.getMessage(), ex);
      return Collections.emptyMap();
    }
  }

  /**
   * Dynamically publishes an event through Spring ApplicationEventPublisher.
   *
   * @param applicationContext Spring context instance
   * @param event event object
   */
  public static void publishEvent(final Object applicationContext, final Object event) {
    if (Objects.isNull(applicationContext)) {
      return;
    }
    if (Objects.isNull(event)) {
      return;
    }
    try {
      final Method method = ReflectionMetadataCacheUtil.resolveMethod(
          applicationContext.getClass(), CommonConstant.STR_PUBLISH_EVENT, Object.class);
      if (Objects.nonNull(method)) {
        method.invoke(applicationContext, event);
      }
    } catch (final Exception ex) {
      log.debug(CommonConstant.STR_REFLECTIVE_PUBLISH_EVENT_FAILED, ex.getMessage(), ex);
    }
  }
}

