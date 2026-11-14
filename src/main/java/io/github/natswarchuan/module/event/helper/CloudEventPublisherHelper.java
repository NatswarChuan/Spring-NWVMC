package io.github.natswarchuan.module.event.helper;

import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.common.util.UuidUtil;
import io.github.natswarchuan.core.annotation.AutoComponent;
import io.github.natswarchuan.core.bridge.RuntimeContext;
import io.github.natswarchuan.module.event.annotation.PublishCloudEvent;
import io.github.natswarchuan.module.event.constant.CloudEventConstant;
import io.github.natswarchuan.module.event.dto.CloudEventEnvelopeDto;
import java.lang.reflect.Method;
import java.util.Objects;
import lombok.extern.slf4j.Slf4j;
import org.slf4j.MDC;

/**
 * Pure Java helper for constructing and publishing CNCF CloudEvents 1.0 standard envelopes.
 *
 * <p>Emits events via runtime event publisher to facilitate event-driven
 * messaging across Apache Kafka, RabbitMQ, Redis Pub/Sub, or Webhook notifications.
 *
 * @author NatswarChuan
 * @version 0.0.1
 * @since 2026-11-07
 */
@Slf4j
@AutoComponent
public final class CloudEventPublisherHelper {

  private final Object eventPublisher;

  /**
   * Public constructor accepting runtime event publisher or context.
   *
   * @param eventPublisher publisher instance or RuntimeContext
   */
  public CloudEventPublisherHelper(final Object eventPublisher) {
    this.eventPublisher = eventPublisher;
  }

  /**
   * Publishes a CNCF CloudEvent for an entity creation event.
   *
   * @param <E> entity type
   * @param entity the entity instance
   * @param entityClass the entity class
   * @param annotation configuration annotation or null
   */
  public <E> void publishEntityCreated(
      final E entity, final Class<E> entityClass, final PublishCloudEvent annotation) {
    if (Objects.isNull(entity)) {
      return;
    }
    if (Objects.nonNull(annotation)) {
      if (!annotation.publishOnCreate()) {
        return;
      }
    }
    final String eventType = resolveEventType(entityClass, CloudEventConstant.ACTION_CREATED, annotation);
    final String source = resolveSource(entityClass, annotation);
    publishCloudEvent(entity, eventType, source);
  }

  /**
   * Publishes a CNCF CloudEvent for an entity update event.
   *
   * @param <E> entity type
   * @param entity the entity instance
   * @param entityClass the entity class
   * @param annotation configuration annotation or null
   */
  public <E> void publishEntityUpdated(
      final E entity, final Class<E> entityClass, final PublishCloudEvent annotation) {
    if (Objects.isNull(entity)) {
      return;
    }
    if (Objects.nonNull(annotation)) {
      if (!annotation.publishOnUpdate()) {
        return;
      }
    }
    final String eventType = resolveEventType(entityClass, CloudEventConstant.ACTION_UPDATED, annotation);
    final String source = resolveSource(entityClass, annotation);
    publishCloudEvent(entity, eventType, source);
  }

  /**
   * Publishes a CNCF CloudEvent for an entity deletion event.
   *
   * @param <E> entity type
   * @param entity the entity instance or deleted identifier
   * @param entityClass the entity class
   * @param annotation configuration annotation or null
   */
  public <E> void publishEntityDeleted(
      final E entity, final Class<E> entityClass, final PublishCloudEvent annotation) {
    if (Objects.isNull(entity)) {
      return;
    }
    if (Objects.nonNull(annotation)) {
      if (!annotation.publishOnDelete()) {
        return;
      }
    }
    final String eventType = resolveEventType(entityClass, CloudEventConstant.ACTION_DELETED, annotation);
    final String source = resolveSource(entityClass, annotation);
    publishCloudEvent(entity, eventType, source);
  }

  /**
   * Publishes a raw CloudEvent with given payload, type, and source.
   *
   * @param <T> payload type
   * @param payload the data body
   * @param type event type
   * @param source event source URI
   * @return the published CloudEventEnvelopeDto
   */
  public <T> CloudEventEnvelopeDto<T> publishCloudEvent(
      final T payload, final String type, final String source) {
    final String eventId = UuidUtil.generateUuidV7().toString();
    final String traceId = resolveTraceId();

    final CloudEventEnvelopeDto<T> envelope =
        CloudEventEnvelopeDto.create(eventId, source, type, payload, traceId);

    log.debug(CloudEventConstant.LOG_START_PUBLISH_EVENT, eventId, type, source);
    dispatchEvent(envelope);
    log.debug(CloudEventConstant.LOG_FINISH_PUBLISH_EVENT, eventId);

    return envelope;
  }

  /**
   * Dispatches event payload through configured runtime publisher.
   *
   * @param event event descriptor
   */
  public void dispatchEvent(final Object event) {
    if (Objects.isNull(eventPublisher)) {
      return;
    }
    if (eventPublisher instanceof RuntimeContext ctx) {
      ctx.publishEvent(event);
      return;
    }
    try {
      final Method method = eventPublisher.getClass().getMethod("publishEvent", Object.class);
      method.invoke(eventPublisher, event);
    } catch (final Exception ex) {
      log.debug("Event publication reflection skipped: {}", ex.getMessage());
    }
  }

  /**
   * Resolves the CloudEvent type string.
   *
   * @param entityClass class of entity
   * @param actionSuffix suffix such as .created
   * @param annotation annotation or null
   * @return event type string
   */
  public String resolveEventType(
      final Class<?> entityClass, final String actionSuffix, final PublishCloudEvent annotation) {
    if (Objects.nonNull(annotation)) {
      final String customType = annotation.eventType();
      if (Objects.nonNull(customType)) {
        if (!customType.trim().isEmpty()) {
          return customType.trim();
        }
      }
    }
    final String entityName = entityClass.getSimpleName().toLowerCase();
    return CloudEventConstant.EVENT_TYPE_PREFIX + entityName + actionSuffix;
  }

  /**
   * Resolves the CloudEvent source URI.
   *
   * @param entityClass class of entity
   * @param annotation annotation or null
   * @return source URI
   */
  public String resolveSource(final Class<?> entityClass, final PublishCloudEvent annotation) {
    if (Objects.nonNull(annotation)) {
      final String customSource = annotation.source();
      if (Objects.nonNull(customSource)) {
        if (!customSource.trim().isEmpty()) {
          return customSource.trim();
        }
      }
    }
    return CommonConstant.SLASH_SEPARATOR + entityClass.getSimpleName().toLowerCase();
  }

  /**
   * Resolves the active W3C distributed trace ID from MDC or generates a new UUIDv7.
   *
   * @return UUIDv7 string
   */
  public String resolveTraceId() {
    final String existingTraceId = MDC.get(CommonConstant.KEY_TRACE_ID);
    if (Objects.nonNull(existingTraceId)) {
      return existingTraceId;
    }
    return UuidUtil.generateUuidV7().toString();
  }
}
