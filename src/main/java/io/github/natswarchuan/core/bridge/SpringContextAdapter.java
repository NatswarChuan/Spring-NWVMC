package io.github.natswarchuan.core.bridge;

import java.lang.annotation.Annotation;
import java.lang.reflect.Method;
import java.util.Collections;
import java.util.Map;
import java.util.Objects;
import lombok.extern.slf4j.Slf4j;

/**
 * Adapter delegating {@link RuntimeContext} calls to an underlying Spring ApplicationContext via reflection.
 *
 * <p>Contains zero compile-time Spring imports, allowing pure Java execution.
 *
 * @author NatswarChuan
 * @version 0.0.1
 * @since 2026-11-07
 */
@Slf4j
public class SpringContextAdapter implements RuntimeContext {

  private final Object springContext;

  /**
   * Initializes adapter wrapping a Spring ApplicationContext instance.
   *
   * @param springContext Spring ApplicationContext
   */
  public SpringContextAdapter(final Object springContext) {
    this.springContext = Objects.requireNonNull(springContext, "Spring context cannot be null");
  }

  @Override
  public boolean containsBean(final String name) {
    return SpringRuntimeBridge.containsBean(this.springContext, name);
  }

  @Override
  public Object getBean(final String name) {
    return SpringRuntimeBridge.getBean(this.springContext, name);
  }

  @Override
  public <T> T getBean(final Class<T> requiredType) {
    return SpringRuntimeBridge.getBean(this.springContext, requiredType);
  }

  @Override
  @SuppressWarnings("unchecked")
  public <T> Map<String, T> getBeansOfType(final Class<T> type) {
    if (Objects.isNull(type)) {
      return Collections.emptyMap();
    }
    try {
      final Method method = this.springContext.getClass().getMethod("getBeansOfType", Class.class);
      final Object result = method.invoke(this.springContext, type);
      if (result instanceof Map<?, ?> resultMap) {
        return (Map<String, T>) resultMap;
      }
      return Collections.emptyMap();
    } catch (final Exception ex) {
      log.debug("Reflective getBeansOfType({}) failed: {}", type.getSimpleName(), ex.getMessage());
      return Collections.emptyMap();
    }
  }

  @Override
  public Map<String, Object> getBeansWithAnnotation(final Class<? extends Annotation> annotationType) {
    return SpringRuntimeBridge.getBeansWithAnnotation(this.springContext, annotationType);
  }

  @Override
  public void publishEvent(final Object event) {
    SpringRuntimeBridge.publishEvent(this.springContext, event);
  }

  @Override
  public Object getRawContext() {
    return this.springContext;
  }
}
