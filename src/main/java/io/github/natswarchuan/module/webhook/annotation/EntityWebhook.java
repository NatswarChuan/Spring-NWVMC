package io.github.natswarchuan.module.webhook.annotation;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Declarative annotation to enable automatic outbound webhook publishing for a JPA entity.
 * Whenever an entity annotated with this annotation is created, updated, deleted, or transitions states,
 * the framework automatically signs and dispatches the payload to registered subscribers.
 *
 * @author NatswarChuan
 */
@Target(ElementType.TYPE)
@Retention(RetentionPolicy.RUNTIME)
@Documented
public @interface EntityWebhook {

  /**
   * The list of event actions that trigger webhook dispatches.
   * Defaults to all events: CREATED, UPDATED, DELETED, STATE_CHANGED.
   *
   * @return array of event action strings
   */
  String[] events() default {"CREATED", "UPDATED", "DELETED", "STATE_CHANGED"};

  /**
   * The custom header name for the HMAC signature.
   * Defaults to "X-Webhook-Signature".
   *
   * @return header name string
   */
  String secretHeader() default "X-Webhook-Signature";

  /**
   * Whether to include the full entity payload or just IDs and event metadata.
   *
   * @return true if full payload is included, false for sparse metadata only
   */
  boolean includeFullPayload() default true;
}

