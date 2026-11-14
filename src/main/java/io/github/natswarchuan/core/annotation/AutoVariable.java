package io.github.natswarchuan.core.annotation;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Pure Java path variable annotation replacing {@code @PathVariable}.
 *
 * @author NatswarChuan
 * @version 0.0.1
 * @since 2026-11-07
 */
@Target(ElementType.PARAMETER)
@Retention(RetentionPolicy.RUNTIME)
@Documented
public @interface AutoVariable {

  /**
   * The name of the path variable to bind to.
   *
   * @return path variable name
   */
  String value() default "";

  /**
   * The name alias.
   *
   * @return path variable name
   */
  String name() default "";

  /**
   * Whether the path variable is required.
   *
   * @return true if required
   */
  boolean required() default true;
}
