package io.github.natswarchuan.core.annotation;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Pure Java service annotation indicating that an annotated class is a business service component.
 *
 * <p>Replaces host {@code @Service} across framework internals.
 *
 * @author NatswarChuan
 * @version 0.0.1
 * @since 2026-11-07
 */
@Target(ElementType.TYPE)
@Retention(RetentionPolicy.RUNTIME)
@Documented
public @interface AutoService {

  /**
   * The value may indicate a suggestion for a logical service name.
   *
   * @return suggested service identifier
   */
  String value() default "";
}
