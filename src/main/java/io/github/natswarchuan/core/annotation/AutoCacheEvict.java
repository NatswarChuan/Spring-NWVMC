package io.github.natswarchuan.core.annotation;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Pure Java annotation declaring cache eviction semantics on method completion.
 *
 * <p>Replaces host {@code @CacheEvict} across pure Java core.
 *
 * @author NatswarChuan
 * @version 0.0.1
 * @since 2026-11-07
 */
@Target({ElementType.METHOD, ElementType.TYPE})
@Retention(RetentionPolicy.RUNTIME)
@Documented
public @interface AutoCacheEvict {

  /**
   * Names of the caches from which entries are evicted.
   *
   * @return cache names
   */
  String[] value() default {};

  /**
   * Eviction key expression.
   *
   * @return cache key expression
   */
  String key() default "";

  /**
   * Whether all entries within the cache should be evicted.
   *
   * @return true if all entries are removed
   */
  boolean allEntries() default false;
}

