package io.github.natswarchuan.core.annotation;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Declarative attribute-level security and data masking annotation.
 *
 * <p>Protects sensitive fields (salary, SSN, PII, internal flags) by masking or nullifying
 * values when accessed by callers lacking authorized view roles.
 *
 * @author NatswarChuan
 * @version 0.0.1
 * @since 2026-11-06
 */
@Target({ElementType.FIELD})
@Retention(RetentionPolicy.RUNTIME)
@Documented
public @interface FieldSecurity {

  /**
   * Roles authorized to view the unmasked raw value of this field.
   *
   * @return array of authorized role names
   * @author NatswarChuan
   */
  String[] viewRoles() default {};

  /**
   * Mask replacement string pattern applied when caller lacks viewing roles.
   *
   * @return mask string
   * @author NatswarChuan
   */
  String maskPattern() default "******";

  /**
   * Determines whether the field should be set to {@code null} instead of applying a mask string.
   * Useful for numeric, date or nested object attributes.
   *
   * @return {@code true} if field value should be cleared to null
   * @author NatswarChuan
   */
  boolean nullifyInsteadOfMask() default false;
}

