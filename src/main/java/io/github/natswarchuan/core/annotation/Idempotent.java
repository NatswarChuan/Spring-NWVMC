package io.github.natswarchuan.core.annotation;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Declarative distributed idempotency annotation for dynamic proxy endpoints.
 *
 * <p>Prevents duplicate processing of transactional requests (order creation, payments, batch mutations)
 * by validating incoming idempotency tokens.
 *
 * @author NatswarChuan
 * @version 0.0.1
 * @since 2026-11-06
 */
@Target({ElementType.TYPE, ElementType.METHOD})
@Retention(RetentionPolicy.RUNTIME)
@Documented
public @interface Idempotent {

  /**
   * HTTP header name supplying the unique idempotency key.
   *
   * @return header name
   * @author NatswarChuan
   */
  String headerName() default "X-Idempotency-Key";

  /**
   * Time-to-live for the idempotency key lock in seconds.
   *
   * @return validity duration in seconds
   * @author NatswarChuan
   */
  long ttlSeconds() default 300L;
}

