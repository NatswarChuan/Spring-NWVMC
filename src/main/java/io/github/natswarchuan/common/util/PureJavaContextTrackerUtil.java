package io.github.natswarchuan.common.util;

import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.common.constant.ReflectionCacheConstant;
import java.util.Objects;

/**
 * Pure Java weak-identity context lifecycle tracker preventing duplicate bootstrap or refresh
 * initialization without retaining closed test contexts or suffering identity hash collisions.
 *
 * @author NatswarChuan
 * @version 0.1.2
 * @since 2026-12-08
 */
public final class PureJavaContextTrackerUtil {

  private PureJavaContextTrackerUtil() {
    throw new UnsupportedOperationException(CommonConstant.MSG_UTILITY_CLASS);
  }

  /**
   * Atomically marks {@code applicationContext} as refreshed if not yet processed.
   *
   * @param applicationContext host Spring ApplicationContext instance
   * @return {@code true} if this call was the first refresh registration for {@code applicationContext}
   */
  public static boolean markContextRefreshedIfAbsent(final Object applicationContext) {
    if (Objects.isNull(applicationContext)) {
      return false;
    }
    return ReflectionCacheConstant.INITIALIZED_CONTEXT_INSTANCES.add(applicationContext);
  }

  /**
   * Atomically marks a {@code BeanDefinitionRegistry} or {@code BeanFactory} as bootstrapped.
   *
   * @param beanRegistry host registry or bean factory instance
   * @return {@code true} if not previously bootstrapped
   */
  public static boolean markRegistryBootstrappedIfAbsent(final Object beanRegistry) {
    if (Objects.isNull(beanRegistry)) {
      return false;
    }
    return ReflectionCacheConstant.BOOTSTRAPPED_REGISTRIES.add(beanRegistry);
  }
}
