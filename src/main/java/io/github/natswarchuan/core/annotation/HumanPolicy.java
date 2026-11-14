package io.github.natswarchuan.core.annotation;

import io.github.natswarchuan.common.constant.CommonConstant;
import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Declarative Human-Language Business Policy annotation.
 * Allows developers to define lifecycle state machines, RBAC permissions, and field data masking
 * using plain natural English sentences instead of complex programmatic or annotation syntax.
 *
 * <p>Example:
 * <pre>
 * &#64;HumanPolicy(
 *     lifecycle = "Starts at CREATED. From CREATED can transition to PAID or CANCELLED. "
 *               + "From PAID can transition to SHIPPED. Allow deletion only when CREATED or CANCELLED.",
 *     security = "Allow read for USER, ADMIN. Allow write for ADMIN. Allow delete for SUPER_ADMIN.",
 *     masking = "Mask costPrice for USER with asterisks. Nullify ssn for non-ADMIN."
 * )
 * public class CustomerOrder extends BaseAuditEntity { ... }
 * </pre>
 *
 * @author NatswarChuan
 * @version 0.0.1
 * @since 2026-11-06
 */
@Target({ElementType.TYPE})
@Retention(RetentionPolicy.RUNTIME)
@Documented
public @interface HumanPolicy {

  /**
   * Plain English statement describing the finite state machine lifecycle.
   *
   * @return natural language lifecycle policy
   * @author NatswarChuan
   */
  String lifecycle() default CommonConstant.EMPTY_STRING;

  /**
   * Plain English statement describing role-based authorization for read, write, and delete operations.
   *
   * @return natural language security policy
   * @author NatswarChuan
   */
  String security() default CommonConstant.EMPTY_STRING;

  /**
   * Plain English statement describing attribute-level data masking and privacy protection.
   *
   * @return natural language masking policy
   * @author NatswarChuan
   */
  String masking() default CommonConstant.EMPTY_STRING;

  /**
   * Specific entity field name governed by the lifecycle policy.
   * If left blank, the framework automatically searches for fields named "status" or annotated with state machine.
   *
   * @return target status field name
   * @author NatswarChuan
   */
  String stateField() default CommonConstant.EMPTY_STRING;
}

