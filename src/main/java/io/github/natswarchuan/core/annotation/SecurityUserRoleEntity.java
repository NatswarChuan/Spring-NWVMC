package io.github.natswarchuan.core.annotation;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Declares a JPA entity storing dynamic subject-to-role assignments in the application database.
 *
 * @author NatswarChuan
 * @version 0.0.3
 * @since 2026-11-15
 */
@Target(ElementType.TYPE)
@Retention(RetentionPolicy.RUNTIME)
@Documented
public @interface SecurityUserRoleEntity {

  /**
   * Enables or disables scanning this entity for runtime subject role resolution.
   *
   * @return {@code true} when active
   */
  boolean enabled() default true;
}
