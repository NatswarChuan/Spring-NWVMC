package io.github.natswarchuan.module.webhook.util;

import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.common.util.PureJavaBeanAccessorUtil;
import io.github.natswarchuan.module.event.BaseEntityEvent;
import io.github.natswarchuan.module.webhook.annotation.EntityWebhook;
import io.github.natswarchuan.module.webhook.constant.WebhookConstant;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;

/**
 * Pure Java utility resolving {@link EntityWebhook} subscription metadata, custom HMAC header
 * names, and sparse summary payloads for outbound webhook dispatches.
 *
 * @author NatswarChuan
 * @version 0.1.2
 * @since 2026-12-08
 */
public final class WebhookEventMetadataUtil {

  private WebhookEventMetadataUtil() {
    throw new UnsupportedOperationException(CommonConstant.MSG_UTILITY_CLASS);
  }

  /**
   * Resolves the target entity class from the event entity instance or event metadata.
   *
   * @param event lifecycle domain event
   * @return resolved entity class or {@code null}
   */
  public static Class<?> resolveTargetEntityClass(final BaseEntityEvent<?> event) {
    if (Objects.isNull(event)) {
      return null;
    }
    if (Objects.nonNull(event.getEntity())) {
      return event.getEntity().getClass();
    }
    return event.getEntityClass();
  }

  /**
   * Checks whether {@link EntityWebhook#events()} includes the supplied lifecycle action.
   *
   * @param annotation webhook metadata annotation
   * @param eventAction lifecycle action token
   * @return {@code true} when subscribed
   */
  public static boolean isEventSubscribed(
      final EntityWebhook annotation, final String eventAction) {
    if (Objects.isNull(annotation)) {
      return false;
    }
    final String[] configuredEvents = annotation.events();
    if (Objects.isNull(configuredEvents)) {
      return false;
    }
    if (configuredEvents.length == CommonConstant.ZERO) {
      return false;
    }
    for (final String configured : configuredEvents) {
      if (eventAction.equalsIgnoreCase(configured)) {
        return true;
      }
    }
    return false;
  }

  /**
   * Resolves the configured HMAC signature header name with default framework fallback.
   *
   * @param annotation webhook metadata annotation
   * @return normalized HTTP header name
   */
  public static String resolveSecretHeader(final EntityWebhook annotation) {
    if (Objects.isNull(annotation)) {
      return WebhookConstant.HEADER_WEBHOOK_SIGNATURE;
    }
    final String configured = annotation.secretHeader();
    if (Objects.isNull(configured)) {
      return WebhookConstant.HEADER_WEBHOOK_SIGNATURE;
    }
    if (configured.isBlank()) {
      return WebhookConstant.HEADER_WEBHOOK_SIGNATURE;
    }
    return configured;
  }

  /**
   * Builds a sparse metadata map containing entity ID, entity class name, action, and timestamp.
   *
   * @param entity source entity instance
   * @param entityClass source entity class
   * @param eventAction lifecycle action token
   * @return immutable sparse metadata map
   */
  public static Map<String, String> buildSparseMetadata(
      final Object entity, final Class<?> entityClass, final String eventAction) {
    final Map<String, String> summary = new LinkedHashMap<>();
    final Object rawId = PureJavaBeanAccessorUtil.getPropertyValue(entity, CommonConstant.FIELD_ID);
    final String resolvedId = Objects.toString(rawId, CommonConstant.EMPTY_STRING);
    summary.put(WebhookConstant.KEY_ENTITY_ID, resolvedId);
    summary.put(WebhookConstant.KEY_ENTITY_NAME, entityClass.getSimpleName());
    summary.put(WebhookConstant.KEY_EVENT_ACTION, eventAction);
    summary.put(WebhookConstant.KEY_TIMESTAMP, Instant.now().toString());
    return summary;
  }
}
