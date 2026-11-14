package io.github.natswarchuan.core.annotation;

import io.github.natswarchuan.common.constant.CommonConstant;
import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Declares a finite state machine directly on an entity lifecycle status field.
 *
 * <p>Example:
 * <pre>
 * &#64;StateMachine(
 *     initial = "PENDING",
 *     transitions = {
 *         "PENDING:CONFIRMED,CANCELLED",
 *         "CONFIRMED:PAID,CANCELLED",
 *         "PAID:SHIPPED,REFUNDED",
 *         "SHIPPED:DELIVERED"
 *     },
 *     deletableStates = {"PENDING", "CANCELLED"}
 * )
 * private String orderStatus;
 * </pre>
 *
 * @author NatswarChuan
 * @version 0.0.1
 * @since 2026-11-02
 */
@Target(ElementType.FIELD)
@Retention(RetentionPolicy.RUNTIME)
@Documented
public @interface StateMachine {

  /**
   * Initial state value assigned during entity creation if left null or blank.
   *
   * @return initial state string
   */
  String initial() default CommonConstant.STATUS_ACTIVE;

  /**
   * Permitted state transition rules formatted as {@code "FROM_STATE:TO_1,TO_2"}.
   *
   * @return array of state transition rule strings
   */
  String[] transitions() default {};

  /**
   * Whitelist of state values in which entity deletion is permitted. If empty, deletion is allowed in all states.
   *
   * @return array of deletable state strings
   */
  String[] deletableStates() default {};
}
