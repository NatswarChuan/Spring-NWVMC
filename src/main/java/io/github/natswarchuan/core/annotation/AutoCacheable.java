package io.github.natswarchuan.core.annotation;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Pure Java annotation declaring that the result of a method is cacheable.
 *
 * <p>Replaces host {@code @Cacheable} across pure Java core.
 *
 * @author NatswarChuan
 * @version 0.0.1
 * @since 2026-11-07
 */
@Target({ElementType.METHOD, ElementType.TYPE})
@Retention(RetentionPolicy.RUNTIME)
@Documented
public @interface AutoCacheable {

  /**
   * Names of the caches in which method results are stored.
   *
   * @return cache names
   */
  String[] value() default {};

  /**
   * SpEL or expression key defining cache entry key.
   *
   * @return cache key expression
   */
  String key() default "";
}

