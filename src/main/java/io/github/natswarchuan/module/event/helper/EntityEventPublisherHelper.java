package io.github.natswarchuan.module.event.helper;

import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.common.util.ReflectionMetadataCacheUtil;
import io.github.natswarchuan.common.util.UuidUtil;
import io.github.natswarchuan.core.annotation.AutoComponent;
import io.github.natswarchuan.core.bridge.RuntimeContext;
import io.github.natswarchuan.module.event.EntityCreatedEvent;
import io.github.natswarchuan.module.event.EntityDeletedEvent;
import io.github.natswarchuan.module.event.EntityStateChangedEvent;
import io.github.natswarchuan.module.event.EntityUpdatedEvent;
import io.github.natswarchuan.module.event.annotation.PublishCloudEvent;
import io.github.natswarchuan.module.event.dto.StateChangeEventContextDto;
import java.lang.reflect.Method;
import java.util.List;
import java.util.Objects;
import lombok.extern.slf4j.Slf4j;
import org.slf4j.MDC;

/**
 * Pure Java helper publishing entity domain events and CNCF CloudEvents 1.0 standard envelopes.
 *
 * <p>Contains zero compile-time Spring imports, delegating reflectively to runtime event publishers.
 *
 * @author NatswarChuan
 * @version 0.0.1
 * @since 2026-11-08
 */
@Slf4j
@AutoComponent
public final class EntityEventPublisherHelper {

  private final Object eventPublisher;
  private final CloudEventPublisherHelper cloudEventPublisherHelper;

  /**
   * Public constructor accepting runtime event publisher and CloudEvent helper.
   *
   * @param eventPublisher publisher instance or RuntimeContext
   * @param cloudEventPublisherHelper CloudEvent helper instance
   */
  public EntityEventPublisherHelper(
      final Object eventPublisher,
      final CloudEventPublisherHelper cloudEventPublisherHelper) {
    this.eventPublisher = eventPublisher;
    this.cloudEventPublisherHelper = cloudEventPublisherHelper;
  }

  /**
   * Publishes event when an entity is created.
   *
   * @param <E> entity type
   * @param entity entity instance
   * @param entityClass entity class
   */
  public <E> void publishCreated(final E entity, final Class<E> entityClass) {
    if (Objects.isNull(entity)) {
      return;
    }
    final String traceId = resolveTraceId();
    dispatchEvent(new EntityCreatedEvent<>(entity, entityClass, traceId));
    final PublishCloudEvent annotation = entityClass.getAnnotation(PublishCloudEvent.class);
    if (Objects.isNull(annotation)) {
      return;
    }
    if (Objects.nonNull(cloudEventPublisherHelper)) {
      cloudEventPublisherHelper.publishEntityCreated(entity, entityClass, annotation);
    }
  }

  /**
   * Publishes event when an entity is updated.
   *
   * @param <E> entity type
   * @param entity entity instance
   * @param entityClass entity class
   */
  public <E> void publishUpdated(final E entity, final Class<E> entityClass) {
    if (Objects.isNull(entity)) {
      return;
    }
    final String traceId = resolveTraceId();
    dispatchEvent(new EntityUpdatedEvent<>(entity, entityClass, traceId));
    final PublishCloudEvent annotation = entityClass.getAnnotation(PublishCloudEvent.class);
    if (Objects.isNull(annotation)) {
      return;
    }
    if (Objects.nonNull(cloudEventPublisherHelper)) {
      cloudEventPublisherHelper.publishEntityUpdated(entity, entityClass, annotation);
    }
  }

  /**
   * Publishes event when an entity is deleted.
   *
   * @param <E> entity type
   * @param entity entity instance
   * @param entityClass entity class
   */
  public <E> void publishDeleted(final E entity, final Class<E> entityClass) {
    if (Objects.isNull(entity)) {
      return;
    }
    final String traceId = resolveTraceId();
    dispatchEvent(new EntityDeletedEvent<>(entity, entityClass, traceId));
    final PublishCloudEvent annotation = entityClass.getAnnotation(PublishCloudEvent.class);
    if (Objects.isNull(annotation)) {
      return;
    }
    if (Objects.nonNull(cloudEventPublisherHelper)) {
      cloudEventPublisherHelper.publishEntityDeleted(entity, entityClass, annotation);
    }
  }

  /**
   * Publishes event when entity lifecycle state transitions.
   *
   * @param <E> entity type
   * @param context state transition metadata descriptor
   */
  public <E> void publishStateChanged(final StateChangeEventContextDto<E> context) {
    if (Objects.isNull(context.getEntity())) {
      return;
    }
    final String traceId = resolveTraceId();
    dispatchEvent(
        new EntityStateChangedEvent<>(
            context.getEntity(),
            context.getEntityClass(),
            context.getFromState(),
            context.getToState(),
            traceId));
  }

  /** Publishes creation domain events across all entities saved during a batch write. */
  public <E> void publishBatchCreated(final List<E> entities, final Class<E> entityClass) {
    if (Objects.isNull(entities)) {
      return;
    }
    for (final E entity : entities) {
      publishCreated(entity, entityClass);
    }
  }

  /** Publishes update domain events across all entities modified during a batch write. */
  public <E> void publishBatchUpdated(final List<E> entities, final Class<E> entityClass) {
    if (Objects.isNull(entities)) {
      return;
    }
    for (final E entity : entities) {
      publishUpdated(entity, entityClass);
    }
  }

  /** Publishes deletion domain events across entities removed during a batch delete. */
  public <E> void publishBatchDeleted(final List<E> entities, final Class<E> entityClass) {
    if (Objects.isNull(entities)) {
      return;
    }
    for (final E entity : entities) {
      publishDeleted(entity, entityClass);
    }
  }

  /**
   * Dispatches domain event payload through configured runtime publisher.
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
      log.debug(CommonConstant.STR_DOMAIN_EVENT_PUBLICATION_REFLECTION, ex.getMessage(), ex);
    }
  }

  /**
   * Resolves active trace ID from MDC or generates UUIDv7.
   *
   * @return standard UUIDv7 trace identifier string
   */
  public String resolveTraceId() {
    final String existingTraceId = MDC.get(CommonConstant.KEY_TRACE_ID);
    if (Objects.nonNull(existingTraceId)) {
      return existingTraceId;
    }
    return UuidUtil.generateUuidV7().toString();
  }
}
