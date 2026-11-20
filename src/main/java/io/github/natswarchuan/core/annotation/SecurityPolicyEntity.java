package io.github.natswarchuan.core.annotation;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Declares a JPA entity representing dynamic database authorization policy rows ({@code ALLOW} /
 * {@code DENY} per resource and action).
 *
 * @author NatswarChuan
 * @version 0.0.3
 * @since 2026-11-15
 */
@Target(ElementType.TYPE)
@Retention(RetentionPolicy.RUNTIME)
@Documented
public @interface SecurityPolicyEntity {

  /**
   * Evaluation precedence for rules managed by this policy entity.
   *
   * @return relative evaluation priority
   */
  int priority() default 100;
}
