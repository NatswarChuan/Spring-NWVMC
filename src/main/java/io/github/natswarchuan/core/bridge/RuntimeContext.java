package io.github.natswarchuan.core.bridge;

import java.lang.annotation.Annotation;
import java.util.Map;

/**
 * Pure Java runtime context contract decoupling framework components from {@code ApplicationContext}.
 *
 * <p>Allows framework services to resolve dependencies, inspect beans, and dispatch events
 * regardless of whether the host environment is Spring Boot 2, Spring Boot 3, or standalone Java SE.
 *
 * @author NatswarChuan
 * @version 0.0.1
 * @since 2026-11-07
 */
public interface RuntimeContext {

  /**
   * Checks if a bean with the specified name exists in the context.
   *
   * @param name bean identifier
   * @return true if bean exists
   */
  boolean containsBean(String name);

  /**
   * Retrieves a bean by its identifier.
   *
   * @param name bean identifier
   * @return bean instance
   */
  Object getBean(String name);

  /**
   * Retrieves a bean matching the required type.
   *
   * @param <T> target bean type
   * @param requiredType required class type
   * @return bean instance
   */
  <T> T getBean(Class<T> requiredType);

  /**
   * Retrieves all beans matching the specified type.
   *
   * @param <T> target bean type
   * @param type target class or interface
   * @return map of bean names to instances
   */
  <T> Map<String, T> getBeansOfType(Class<T> type);

  /**
   * Retrieves all beans marked with the specified annotation.
   *
   * @param annotationType annotation class
   * @return map of bean names to bean instances
   */
  Map<String, Object> getBeansWithAnnotation(Class<? extends Annotation> annotationType);

  /**
   * Dispatches a domain or lifecycle event to registered listeners.
   *
   * @param event event payload
   */
  void publishEvent(Object event);

  /**
   * Returns the underlying raw runtime host context (e.g. Spring ApplicationContext), if available.
   *
   * @return raw host context or null
   */
  Object getRawContext();
}
