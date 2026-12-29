package io.github.natswarchuan.module.event.annotation;

import io.github.natswarchuan.common.constant.CommonConstant;
import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Declarative annotation triggering automated CNCF CloudEvents 1.0 publication
 * whenever entity mutations (Create, Update, Delete, Transition) occur.
 *
 * <p>Can be attached at the JPA Entity class level or Controller interface level.
 * Persists CloudEvent envelopes durably inside {@code tbl_outbox_events}
 * ({@code event_kind = 'CLOUDEVENT'}) within the active database transaction whenever
 * {@code TransactionalOutboxHelper} is available. Phase-2 delivery publishes envelopes strictly
 * outside active database transactions with at-least-once semantics; listeners should use
 * {@code @EventListener} (not {@code @TransactionalEventListener}) and deduplicate by envelope ID.
 * Falls back to after-commit {@code ApplicationEventPublisher} dispatch only in standalone contexts
 * without an active outbox bean.
 *
 * @version 0.1.8
 * @since 2026-11-07
 */
@Documented
@Target({ElementType.TYPE, ElementType.METHOD})
@Retention(RetentionPolicy.RUNTIME)
public @interface PublishCloudEvent {

  /**
   * Custom CloudEvent type (e.g. {@code "com.enterprise.order.placed"}).
   * If empty, the framework auto-derives: {@code "io.github.natswarchuan.{entity}.{action}"}.
   *
   * @return event type string
   */
  String eventType() default CommonConstant.EMPTY_STRING;

  /**
   * Custom CloudEvent source URI (e.g. {@code "/api/v1/orders"}).
   * If empty, the framework auto-derives from the controller base path.
   *
   * @return source URI
   */
  String source() default CommonConstant.EMPTY_STRING;

  /**
   * Whether to publish a CloudEvent on entity creation.
   *
   * @return true if enabled
   */
  boolean publishOnCreate() default true;

  /**
   * Whether to publish a CloudEvent on entity update or state transition.
   *
   * @return true if enabled
   */
  boolean publishOnUpdate() default true;

  /**
   * Whether to publish a CloudEvent on entity deletion.
   *
   * @return true if enabled
   */
  boolean publishOnDelete() default true;
}

