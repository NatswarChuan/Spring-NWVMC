package io.github.natswarchuan.core.annotation;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Declarative audit trailing annotation for JPA entities.
 *
 * <p>Enables automatic tracking of state transitions, field mutations, and diff calculations
 * between old and new snapshots on persistence modifications.
 *
 * @author NatswarChuan
 * @version 0.0.1
 * @since 2026-11-06
 */
@Target({ElementType.TYPE})
@Retention(RetentionPolicy.RUNTIME)
@Documented
public @interface AuditTrail {

  /**
   * Logical audit event topic or category name. Defaults to the entity class simple name.
   *
   * @return audit category name
   * @author NatswarChuan
   */
  String category() default "";

  /**
   * Whether to record complete field mutation diffs (old value to new value).
   *
   * @return {@code true} if field-level diffs should be captured
   * @author NatswarChuan
   */
  boolean recordFieldDiffs() default true;
}

