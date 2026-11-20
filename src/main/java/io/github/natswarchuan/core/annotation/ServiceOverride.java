package io.github.natswarchuan.core.annotation;

import io.github.natswarchuan.common.constant.CommonConstant;
import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Declares an explicit Escape Hatch routing an auto-generated controller method to a custom Spring
 * {@code @Service} or {@code @AutoComponent} bean implementation.
 *
 * <p>Permits overriding any single endpoint (such as {@code create}, {@code update}, or {@code
 * deleteById}) with full Spring dependency injection while retaining zero-boilerplate auto-dispatch
 * for all remaining endpoints on the controller contract.
 *
 * @author NatswarChuan
 * @version 0.0.3
 * @since 2026-11-15
 */
@Target({ElementType.METHOD, ElementType.TYPE})
@Retention(RetentionPolicy.RUNTIME)
@Documented
public @interface ServiceOverride {

  /**
   * Custom service bean class handling the overridden endpoint.
   *
   * @return target service class or {@link Void#class} when resolved by bean name
   */
  Class<?> targetBean() default Void.class;

  /**
   * Explicit Spring bean identifier handling the override when {@link #targetBean()} is omitted.
   *
   * @return Spring bean name
   */
  String beanName() default CommonConstant.EMPTY_STRING;

  /**
   * Target method name on the custom service bean. Defaults to the annotated controller method name.
   *
   * @return delegate method name
   */
  String methodName() default CommonConstant.EMPTY_STRING;

  /**
   * Indicates whether the custom service override completely replaces auto-CRUD dispatch.
   *
   * @return {@code true} to execute only the override implementation
   */
  boolean bypassAutoDispatch() default true;
}
