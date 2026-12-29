package io.github.natswarchuan.module.webhook.listener;

import io.github.natswarchuan.common.constant.CommonConstant;

import io.github.natswarchuan.common.helper.VirtualThreadTaskDecoratorHelper;
import io.github.natswarchuan.common.util.UuidUtil;
import io.github.natswarchuan.core.annotation.AutoComponent;
import io.github.natswarchuan.core.bridge.TransactionRuntimeBridge;
import io.github.natswarchuan.module.event.BaseEntityEvent;
import io.github.natswarchuan.module.event.EntityCreatedEvent;
import io.github.natswarchuan.module.event.EntityDeletedEvent;
import io.github.natswarchuan.module.event.EntityStateChangedEvent;
import io.github.natswarchuan.module.event.EntityUpdatedEvent;
import io.github.natswarchuan.module.security.helper.FieldSecurityMaskingHelper;
import io.github.natswarchuan.module.security.util.FieldDetachedCopyUtil;
import io.github.natswarchuan.module.webhook.annotation.EntityWebhook;
import io.github.natswarchuan.module.webhook.constant.WebhookConstant;
import io.github.natswarchuan.module.webhook.dto.WebhookPayloadDto;
import io.github.natswarchuan.module.webhook.helper.WebhookDispatcherHelper;
import io.github.natswarchuan.module.webhook.util.WebhookEventMetadataUtil;
import java.time.Instant;
import java.util.Objects;
import lombok.extern.slf4j.Slf4j;

/**
 * Pure Java event listener bridging domain lifecycle events to the Outbound Webhook Subsystem.
 * Dispatches detached, least-privilege {@code @FieldSecurity}-masked payloads asynchronously on
 * Java 21 virtual threads after the originating transaction commits cleanly.
 *
 * @author NatswarChuan
 * @version 0.1.2
 * @since 2026-11-08
 */
@Slf4j
@AutoComponent
public class EntityEventWebhookDispatcherListener
    implements io.github.natswarchuan.module.event.listener.EntityDomainEventListener {

  private final WebhookDispatcherHelper webhookDispatcherHelper;
  private final FieldSecurityMaskingHelper fieldSecurityMaskingHelper;

  /**
   * Backward-compatible constructor for unit tests without field masking helper injection.
   *
   * @param webhookDispatcherHelper outbound webhook dispatcher helper
   */
  public EntityEventWebhookDispatcherListener(
      final WebhookDispatcherHelper webhookDispatcherHelper) {
    this(webhookDispatcherHelper, null);
  }

  /**
   * Primary container constructor enforcing detached least-privilege {@code @FieldSecurity}
   * redaction before asynchronous webhook delivery.
   *
   * @param webhookDispatcherHelper outbound webhook dispatcher helper
   * @param fieldSecurityMaskingHelper detached field security masking helper
   */
  public EntityEventWebhookDispatcherListener(
      final WebhookDispatcherHelper webhookDispatcherHelper,
      final FieldSecurityMaskingHelper fieldSecurityMaskingHelper) {
    this.webhookDispatcherHelper = webhookDispatcherHelper;
    this.fieldSecurityMaskingHelper = fieldSecurityMaskingHelper;
  }

  /** {@inheritDoc} */
  @Override
  public void onEntityEvent(final BaseEntityEvent<?> event) {
    if (event instanceof EntityCreatedEvent<?> created) {
      handleEntityCreated(created);
      return;
    }
    if (event instanceof EntityUpdatedEvent<?> updated) {
      handleEntityUpdated(updated);
      return;
    }
    if (event instanceof EntityDeletedEvent<?> deleted) {
      handleEntityDeleted(deleted);
      return;
    }
    if (event instanceof EntityStateChangedEvent<?> stateChanged) {
      handleStateChanged(stateChanged);
    }
  }

  /** {@inheritDoc} */
  @Override
  public int getOrder() {
    return 50;
  }

  /**
   * Dispatches webhook when an entity is created after transaction commit.
   *
   * @param event creation domain event
   */
  public void handleEntityCreated(final EntityCreatedEvent<?> event) {
    if (Objects.isNull(event)) {
      return;
    }
    if (Objects.isNull(event.getEntity())) {
      return;
    }
    dispatchEntityLifecycle(event, WebhookConstant.EVENT_ACTION_CREATED);
  }

  /**
   * Dispatches webhook when an entity is updated after transaction commit.
   *
   * @param event update domain event
   */
  public void handleEntityUpdated(final EntityUpdatedEvent<?> event) {
    if (Objects.isNull(event)) {
      return;
    }
    if (Objects.isNull(event.getEntity())) {
      return;
    }
    dispatchEntityLifecycle(event, WebhookConstant.EVENT_ACTION_UPDATED);
  }

  /**
   * Dispatches webhook when an entity transitions state after transaction commit.
   *
   * @param event state transition domain event
   */
  public void handleStateChanged(final EntityStateChangedEvent<?> event) {
    if (Objects.isNull(event)) {
      return;
    }
    dispatchEntityLifecycle(event, WebhookConstant.EVENT_ACTION_STATE_CHANGED);
  }

  /**
   * Dispatches webhook when an entity is deleted after transaction commit.
   *
   * @param event deletion domain event
   */
  public void handleEntityDeleted(final EntityDeletedEvent<?> event) {
    if (Objects.isNull(event)) {
      return;
    }
    dispatchEntityLifecycle(event, WebhookConstant.EVENT_ACTION_DELETED);
  }

  /**
   * Evaluates {@link EntityWebhook} policy, builds a detached redacted payload, and schedules
   * non-blocking post-commit delivery on a virtual thread.
   *
   * @param event lifecycle domain event
   * @param eventAction webhook action token
   */
  public void dispatchEntityLifecycle(
      final BaseEntityEvent<?> event, final String eventAction) {
    final Class<?> entityClass = WebhookEventMetadataUtil.resolveTargetEntityClass(event);
    if (Objects.isNull(entityClass)) {
      return;
    }
    final EntityWebhook annotation = entityClass.getAnnotation(EntityWebhook.class);
    if (Objects.isNull(annotation)) {
      return;
    }
    if (!WebhookEventMetadataUtil.isEventSubscribed(annotation, eventAction)) {
      return;
    }
    final WebhookPayloadDto<Object> payload =
        WebhookPayloadDto.builder()
            .deliveryId(UuidUtil.generateUuidV7())
            .entityName(entityClass.getSimpleName())
            .eventAction(eventAction)
            .timestamp(Instant.now())
            .traceId(event.getTraceId())
            .secretHeader(WebhookEventMetadataUtil.resolveSecretHeader(annotation))
            .data(resolveOutboundData(event, annotation, eventAction))
            .build();
    TransactionRuntimeBridge.executeAfterCommit(() -> scheduleAsyncDispatch(payload));
  }

  /**
   * Constructs either a detached anonymously masked entity copy or sparse ID/metadata map.
   *
   * @param event domain event
   * @param annotation webhook annotation
   * @param eventAction lifecycle action token
   * @return outbound payload body
   */
  public Object resolveOutboundData(
      final BaseEntityEvent<?> event,
      final EntityWebhook annotation,
      final String eventAction) {
    if (!annotation.includeFullPayload()) {
      return WebhookEventMetadataUtil.buildSparseMetadata(
          event.getEntity(), WebhookEventMetadataUtil.resolveTargetEntityClass(event), eventAction);
    }
    if (event instanceof EntityStateChangedEvent<?> stateEvent) {
      return buildDetachedStateEvent(stateEvent);
    }
    return maskDetachedEntity(event.getEntity());
  }

  /**
   * Creates a detached, anonymously masked copy of an entity so lazy proxies and caller-restricted
   * fields never leak onto external webhook payloads.
   *
   * @param entity source entity instance
   * @return detached masked copy or {@code null}
   */
  public Object maskDetachedEntity(final Object entity) {
    if (Objects.isNull(entity)) {
      return null;
    }
    if (Objects.nonNull(this.fieldSecurityMaskingHelper)) {
      return this.fieldSecurityMaskingHelper.maskBroadcastDetachedCopy(entity);
    }
    return FieldDetachedCopyUtil.createDetachedCopy(entity);
  }

  /**
   * Clones an {@link EntityStateChangedEvent} wrapping a detached anonymously masked entity copy.
   *
   * @param stateEvent original state transition event
   * @return safe state transition event copy
   */
  public EntityStateChangedEvent<Object> buildDetachedStateEvent(
      final EntityStateChangedEvent<?> stateEvent) {
    final Object maskedEntity = maskDetachedEntity(stateEvent.getEntity());
    @SuppressWarnings(CommonConstant.SUPPRESS_UNCHECKED)
    final Class<Object> targetClass = (Class<Object>) stateEvent.getEntityClass();
    return new EntityStateChangedEvent<>(
        maskedEntity,
        targetClass,
        stateEvent.getFromState(),
        stateEvent.getToState(),
        stateEvent.getTraceId());
  }

  /**
   * Launches post-commit webhook delivery asynchronously on a Java 21 virtual thread.
   *
   * @param <T> payload body type
   * @param payload immutable webhook payload envelope
   */
  public <T> void scheduleAsyncDispatch(final WebhookPayloadDto<T> payload) {
    final Runnable decorated =
        new VirtualThreadTaskDecoratorHelper().decorate(() -> dispatchSafely(payload));
    Thread.startVirtualThread(decorated);
  }

  /**
   * Isolates post-commit webhook network delivery failures so entity CRUD transactions never fail
   * due to unreachable downstream webhooks or DNS failures.
   *
   * @param <T> payload entity type
   * @param payload immutable webhook payload envelope
   */
  public <T> void dispatchSafely(final WebhookPayloadDto<T> payload) {
    try {
      webhookDispatcherHelper.dispatchToSubscribers(payload);
    } catch (final Exception ex) {
      log.error(
          WebhookConstant.LOG_WEBHOOK_DISPATCH_ERROR,
          payload.getEntityName(),
          ex.getMessage(),
          ex);
    }
  }
}
