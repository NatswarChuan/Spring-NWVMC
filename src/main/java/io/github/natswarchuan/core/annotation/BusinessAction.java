package io.github.natswarchuan.core.annotation;

import io.github.natswarchuan.common.constant.CommonConstant;
import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Declares a declarative business action on a controller interface method
 * executed automatically by the Java Dynamic Proxy runtime within a transaction.
 *
 * <p>Enables controller interfaces to remain pure dispatching contracts without procedural code,
 * supporting automated state transitions, numeric adjustments, and entity domain method calls.
 *
 * @author NatswarChuan
 * @version 0.0.1
 * @since 2026-11-02
 */
@Target(ElementType.METHOD)
@Retention(RetentionPolicy.RUNTIME)
@Documented
public @interface BusinessAction {

  /**
   * Name of the target state property on the entity to mutate upon invocation.
   *
   * @return state field property name
   */
  String targetStateField() default CommonConstant.EMPTY_STRING;

  /**
   * Target state value to transition to (validated against {@link StateMachine} if defined).
   *
   * @return target state value string
   */
  String targetStateValue() default CommonConstant.EMPTY_STRING;

  /**
   * Target numeric property name to atomically increment or decrement (e.g., {@code salary}, {@code viewCount}).
   *
   * @return target numeric field name
   */
  String adjustNumericField() default CommonConstant.EMPTY_STRING;

  /**
   * Zero-based parameter index of the controller method carrying the numeric adjustment delta.
   *
   * @return parameter index, or -1 if not passed as an argument
   */
  int deltaParamIndex() default CommonConstant.NEGATIVE_ONE;

  /**
   * Fixed numeric delta string applied if not passed dynamically through method parameters.
   *
   * @return fixed delta string representation
   */
  String fixedDelta() default CommonConstant.EMPTY_STRING;

  /**
   * Name of a parameterless domain method on the entity to execute within the transaction boundary.
   *
   * @return entity domain method name
   */
  String entityMethod() default CommonConstant.EMPTY_STRING;
}
