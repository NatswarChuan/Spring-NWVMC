package io.github.natswarchuan.core.annotation;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Pure Java request parameter annotation replacing {@code @RequestParam}.
 *
 * @author NatswarChuan
 * @version 0.0.1
 * @since 2026-11-07
 */
@Target(ElementType.PARAMETER)
@Retention(RetentionPolicy.RUNTIME)
@Documented
public @interface AutoParam {

  /**
   * The name of the request parameter to bind to.
   *
   * @return parameter name
   */
  String value() default "";

  /**
   * The name alias.
   *
   * @return parameter name
   */
  String name() default "";

  /**
   * Whether the parameter is required.
   *
   * @return true if required
   */
  boolean required() default true;

  /**
   * The default value to use as fallback.
   *
   * @return default value string
   */
  String defaultValue() default "\n\t\t\n\t\t\n\uE000\uE001\uE002\n\t\t\t\t\n";
}
