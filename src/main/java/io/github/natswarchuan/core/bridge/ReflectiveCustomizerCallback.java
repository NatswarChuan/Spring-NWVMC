package io.github.natswarchuan.core.bridge;

/**
 * Functional callback interface for reflective configuration customizers.
 *
 * @author NatswarChuan
 * @version 0.0.1
 * @since 2026-11-08
 */
@FunctionalInterface
public interface ReflectiveCustomizerCallback {

  /**
   * Applies reflective customization onto the target builder or configurer object.
   *
   * @param configurer target configurer instance
   * @throws Exception if reflection invocation fails
   */
  void customize(Object configurer) throws Exception;
}

