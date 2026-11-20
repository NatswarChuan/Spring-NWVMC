package io.github.natswarchuan.benchmark;

import io.github.natswarchuan.core.bridge.RuntimeContext;
import java.lang.annotation.Annotation;
import java.util.Map;
import java.util.Objects;

/**
 * Zero-overhead {@link RuntimeContext} stub resolving {@link BenchmarkTargetBean} without Mockito
 * invocation tracking during JMH microbenchmarks.
 *
 * @author NatswarChuan
 * @version 0.0.3
 * @since 2026-11-15
 */
public class BenchmarkRuntimeContext implements RuntimeContext {

  private final BenchmarkTargetBean targetBean;

  /**
   * Initializes runtime stub with target benchmark service instance.
   *
   * @param targetBean vanilla service bean instance
   */
  public BenchmarkRuntimeContext(final BenchmarkTargetBean targetBean) {
    this.targetBean = targetBean;
  }

  /** {@inheritDoc} */
  @Override
  public boolean containsBean(final String name) {
    return false;
  }

  /** {@inheritDoc} */
  @Override
  public Object getBean(final String name) {
    return null;
  }

  /** {@inheritDoc} */
  @Override
  public <T> T getBean(final Class<T> requiredType) {
    if (Objects.equals(requiredType, BenchmarkTargetBean.class)) {
      return requiredType.cast(this.targetBean);
    }
    return null;
  }

  /** {@inheritDoc} */
  @Override
  public <T> Map<String, T> getBeansOfType(final Class<T> type) {
    return Map.of();
  }

  /** {@inheritDoc} */
  @Override
  public Map<String, Object> getBeansWithAnnotation(final Class<? extends Annotation> annotationType) {
    return Map.of();
  }

  /** {@inheritDoc} */
  @Override
  public void publishEvent(final Object event) {}

  /** {@inheritDoc} */
  @Override
  public Object getRawContext() {
    return null;
  }
}
