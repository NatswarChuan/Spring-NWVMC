package io.github.natswarchuan.core.annotation;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Pure Java bean factory method annotation.
 *
 * <p>Marks methods inside {@link AutoConfigurationBean} classes that produce managed runtime beans
 * with zero compile-time dependency on external IoC container annotations.
 *
 * @author NatswarChuan
 * @version 0.0.1
 * @since 2026-11-07
 */
@Target(ElementType.METHOD)
@Retention(RetentionPolicy.RUNTIME)
@Documented
public @interface AutoBean {

  /**
   * The name of this bean, or if several names, a primary bean name plus aliases.
   *
   * @return bean name array or empty
   */
  String[] value() default {};

  /**
   * Optional runtime target interface or class name for dynamic container type matching.
   *
   * @return fully qualified target type name or empty
   */
  String targetTypeName() default "";

  /**
   * Indicates whether this bean should be given preference when multiple candidates are qualified.
   *
   * @return true if primary bean
   */
  boolean primary() default false;
}
