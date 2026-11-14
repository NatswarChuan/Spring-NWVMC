package io.github.natswarchuan.core.annotation;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Pure Java component annotation indicating that an annotated class is a framework component.
 *
 * <p>Replaces host {@code @Component} across framework internals,
 * allowing framework components to be managed by any DI container or standalone runtime.
 *
 * @author NatswarChuan
 * @version 0.0.1
 * @since 2026-11-07
 */
@Target(ElementType.TYPE)
@Retention(RetentionPolicy.RUNTIME)
@Documented
public @interface AutoComponent {

  /**
   * The value may indicate a suggestion for a logical component name.
   *
   * @return suggested component identifier
   */
  String value() default "";
}
