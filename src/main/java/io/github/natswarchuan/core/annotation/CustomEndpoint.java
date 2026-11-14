package io.github.natswarchuan.core.annotation;

import io.github.natswarchuan.common.constant.CommonConstant;
import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Declarative annotation enabling custom RESTful endpoints directly on AutoApiController interfaces.
 *
 * <p>Allows developers to extend controllers with domain-specific operations (e.g. refunds,
 * analytics, custom aggregation) without writing procedural controller classes. Requests are
 * dynamically routed to a designated Spring bean method or default interface method.
 *
 * @author NatswarChuan
 * @version 0.0.1
 * @since 2026-11-07
 */
@Documented
@Target(ElementType.METHOD)
@Retention(RetentionPolicy.RUNTIME)
public @interface CustomEndpoint {

  /**
   * Relative sub-path for this custom endpoint (e.g. {@code "/{id}/refund"} or {@code "/analytics"}).
   *
   * @return relative URI path
   */
  String path() default CommonConstant.EMPTY_STRING;

  /**
   * HTTP method supported by this endpoint (GET, POST, PUT, DELETE, PATCH).
   *
   * @return HTTP request method
   */
  String httpMethod() default "GET";

  /**
   * Name of the Spring Bean in the ApplicationContext to which execution is delegated.
   *
   * @return Spring bean name
   */
  String delegateBean() default CommonConstant.EMPTY_STRING;

  /**
   * Method name on the delegate Spring bean to invoke. If empty, the interface method name is used.
   *
   * @return delegate method name
   */
  String delegateMethod() default CommonConstant.EMPTY_STRING;

  /**
   * OpenAPI summary description for this custom endpoint.
   *
   * @return summary text
   */
  String summary() default CommonConstant.EMPTY_STRING;

  /**
   * OpenAPI detailed description for this custom endpoint.
   *
   * @return description text
   */
  String description() default CommonConstant.EMPTY_STRING;
}

