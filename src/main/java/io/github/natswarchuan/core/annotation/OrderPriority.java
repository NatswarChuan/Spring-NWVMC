package io.github.natswarchuan.core.annotation;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Pure Java execution precedence annotation.
 *
 * <p>Replaces host {@code @Order} across framework components.
 * Lower values indicate higher execution priority.
 *
 * @author NatswarChuan
 * @version 0.0.1
 * @since 2026-11-07
 */
@Target({ElementType.TYPE, ElementType.METHOD, ElementType.FIELD})
@Retention(RetentionPolicy.RUNTIME)
@Documented
public @interface OrderPriority {

  /**
   * The order value. Default is lowest priority (Integer.MAX_VALUE).
   *
   * @return integer order value
   */
  int value() default Integer.MAX_VALUE;
}
