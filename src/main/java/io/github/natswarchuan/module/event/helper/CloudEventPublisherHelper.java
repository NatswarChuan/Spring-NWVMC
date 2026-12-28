package io.github.natswarchuan.module.event.helper;

import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.common.util.ReflectionMetadataCacheUtil;
import io.github.natswarchuan.common.util.UuidUtil;
import io.github.natswarchuan.core.annotation.AutoComponent;
import io.github.natswarchuan.core.bridge.RuntimeContext;
import io.github.natswarchuan.core.bridge.TransactionRuntimeBridge;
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
 * <p>Emits events via runtime event publisher after transaction commit by default
 * ({@code app.framework.event.cloud-event-after-commit=true}). Delivery semantics are
 * <strong>at-most-once</strong> on JVM crash between commit and listener completion; use the
 * Transactional Outbox when durable delivery is required.
 *
 * @author NatswarChuan
 * @version 0.1.6
 * @since 2026-11-07
 */
@Slf4j
@AutoComponent
public final class CloudEventPublisherHelper {

  private final Object eventPublisher;
  private final boolean afterCommitEnabled;

  /**
   * Public constructor accepting runtime event publisher or context (after-commit enabled).
   *
   * @param eventPublisher publisher instance or RuntimeContext
   */
  public CloudEventPublisherHelper(final Object eventPublisher) {
    this(eventPublisher, true);
  }

  /**
   * Overloaded constructor configuring whether CloudEvents wait for transaction commit.
   *
   * @param eventPublisher publisher instance or RuntimeContext
   * @param afterCommitEnabled {@code true} to defer dispatch until after commit
   */
  public CloudEventPublisherHelper(
      final Object eventPublisher, final boolean afterCommitEnabled) {
    this.eventPublisher = eventPublisher;
    this.afterCommitEnabled = afterCommitEnabled;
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
    if (isPublishDisabledOnCreate(annotation)) {
      return;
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
    if (isPublishDisabledOnUpdate(annotation)) {
      return;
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
    if (isPublishDisabledOnDelete(annotation)) {
      return;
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
    if (this.afterCommitEnabled) {
      TransactionRuntimeBridge.executeAfterCommit(() -> dispatchEvent(envelope));
    } else {
      dispatchEvent(envelope);
    }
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
      final Method method = ReflectionMetadataCacheUtil.resolveMethod(
          eventPublisher.getClass(), CommonConstant.STR_PUBLISH_EVENT, Object.class);
      if (Objects.nonNull(method)) {
        method.invoke(eventPublisher, event);
      }
    } catch (final Exception ex) {
      log.debug(CommonConstant.STR_EVENT_PUBLICATION_REFLECTION_SKIPPED, ex.getMessage(), ex);
    }
  }

  /**
   * Checks whether entity creation publishing is explicitly disabled by annotation.
   *
   * @param annotation configuration annotation or null
   * @return true if publishing on creation is disabled
   */
  public boolean isPublishDisabledOnCreate(final PublishCloudEvent annotation) {
    if (Objects.isNull(annotation)) {
      return false;
    }
    return !annotation.publishOnCreate();
  }

  /**
   * Checks whether entity update publishing is explicitly disabled by annotation.
   *
   * @param annotation configuration annotation or null
   * @return true if publishing on update is disabled
   */
  public boolean isPublishDisabledOnUpdate(final PublishCloudEvent annotation) {
    if (Objects.isNull(annotation)) {
      return false;
    }
    return !annotation.publishOnUpdate();
  }

  /**
   * Checks whether entity deletion publishing is explicitly disabled by annotation.
   *
   * @param annotation configuration annotation or null
   * @return true if publishing on deletion is disabled
   */
  public boolean isPublishDisabledOnDelete(final PublishCloudEvent annotation) {
    if (Objects.isNull(annotation)) {
      return false;
    }
    return !annotation.publishOnDelete();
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
    final String customType = extractTrimmedAnnotationValue(annotation, true);
    if (Objects.nonNull(customType)) {
      return customType;
    }
    final String entityName = entityClass.getSimpleName().toLowerCase(java.util.Locale.ROOT);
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
    final String customSource = extractTrimmedAnnotationValue(annotation, false);
    if (Objects.nonNull(customSource)) {
      return customSource;
    }
    return CommonConstant.SLASH_SEPARATOR + entityClass.getSimpleName().toLowerCase(java.util.Locale.ROOT);
  }

  /**
   * Extracts a trimmed non-empty attribute from {@link PublishCloudEvent}.
   *
   * @param annotation annotation instance or null
   * @param readEventType true for eventType, false for source
   * @return trimmed string or null when empty/unset
   */
  public String extractTrimmedAnnotationValue(
      final PublishCloudEvent annotation, final boolean readEventType) {
    if (Objects.isNull(annotation)) {
      return null;
    }
    final String raw;
    if (readEventType) {
      raw = annotation.eventType();
    } else {
      raw = annotation.source();
    }
    if (Objects.isNull(raw)) {
      return null;
    }
    final String trimmed = raw.trim();
    if (trimmed.isEmpty()) {
      return null;
    }
    return trimmed;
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
