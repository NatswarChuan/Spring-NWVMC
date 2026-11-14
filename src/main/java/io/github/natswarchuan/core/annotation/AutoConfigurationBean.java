package io.github.natswarchuan.core.annotation;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Pure Java configuration annotation indicating that a class declares framework configuration beans.
 *
 * <p>Replaces host {@code @Configuration} across framework internals.
 *
 * @author NatswarChuan
 * @version 0.0.1
 * @since 2026-11-07
 */
@Target(ElementType.TYPE)
@Retention(RetentionPolicy.RUNTIME)
@Documented
public @interface AutoConfigurationBean {

  /**
   * Optional configuration name or profile constraint.
   *
   * @return configuration identifier
   */
  String value() default "";

  /**
   * Optional configuration property prefix.
   *
   * @return property prefix
   */
  String prefix() default "";
}
