package io.github.natswarchuan.module.webhook.listener;

import io.github.natswarchuan.common.util.UuidUtil;
import io.github.natswarchuan.core.annotation.AutoComponent;
import io.github.natswarchuan.core.bridge.TransactionRuntimeBridge;
import io.github.natswarchuan.module.event.EntityCreatedEvent;
import io.github.natswarchuan.module.event.EntityDeletedEvent;
import io.github.natswarchuan.module.event.EntityStateChangedEvent;
import io.github.natswarchuan.module.event.EntityUpdatedEvent;
import io.github.natswarchuan.module.webhook.annotation.EntityWebhook;
import io.github.natswarchuan.module.webhook.constant.WebhookConstant;
import io.github.natswarchuan.module.webhook.dto.WebhookPayloadDto;
import io.github.natswarchuan.module.webhook.helper.WebhookDispatcherHelper;
import java.time.Instant;
import java.util.Objects;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

/**
 * Pure Java event listener bridging domain lifecycle events to the Outbound Webhook Subsystem.
 * Automatically dispatches signed webhooks after transaction commits successfully via {@link TransactionRuntimeBridge}.
 *
 * @author NatswarChuan
 * @version 0.0.1
 * @since 2026-11-08
 */
@Slf4j
@AutoComponent
@RequiredArgsConstructor
public class EntityEventWebhookDispatcherListener {

  private final WebhookDispatcherHelper webhookDispatcherHelper;

  /**
   * Dispatches webhook when an entity is created after transaction commits.
   *
   * @param event the creation event
   */
  public void handleEntityCreated(final EntityCreatedEvent<?> event) {
    if (Objects.isNull(event)) {
      return;
    }
    if (Objects.isNull(event.getEntity())) {
      return;
    }

    final Class<?> entityClass = event.getEntity().getClass();
    final EntityWebhook annotation = entityClass.getAnnotation(EntityWebhook.class);
    if (Objects.isNull(annotation)) {
      return;
    }

    final WebhookPayloadDto<Object> payload = WebhookPayloadDto.builder()
        .deliveryId(UuidUtil.generateUuidV7())
        .entityName(event.getEntityClass().getSimpleName())
        .eventAction(WebhookConstant.EVENT_ACTION_CREATED)
        .timestamp(Instant.now())
        .data(event.getEntity())
        .build();

    TransactionRuntimeBridge.executeAfterCommit(() -> dispatchSafely(payload));
  }

  /**
   * Dispatches webhook when an entity is updated after transaction commits.
   *
   * @param event the update event
   */
  public void handleEntityUpdated(final EntityUpdatedEvent<?> event) {
    if (Objects.isNull(event)) {
      return;
    }
    if (Objects.isNull(event.getEntity())) {
      return;
    }

    final Class<?> entityClass = event.getEntity().getClass();
    final EntityWebhook annotation = entityClass.getAnnotation(EntityWebhook.class);
    if (Objects.isNull(annotation)) {
      return;
    }

    final WebhookPayloadDto<Object> payload = WebhookPayloadDto.builder()
        .deliveryId(UuidUtil.generateUuidV7())
        .entityName(event.getEntityClass().getSimpleName())
        .eventAction(WebhookConstant.EVENT_ACTION_UPDATED)
        .timestamp(Instant.now())
        .data(event.getEntity())
        .build();

    TransactionRuntimeBridge.executeAfterCommit(() -> dispatchSafely(payload));
  }

  /**
   * Dispatches webhook when an entity transitions state after transaction commits.
   *
   * @param event the state machine transition event
   */
  public void handleStateChanged(final EntityStateChangedEvent<?> event) {
    if (Objects.isNull(event)) {
      return;
    }

    final WebhookPayloadDto<Object> payload = WebhookPayloadDto.builder()
        .deliveryId(UuidUtil.generateUuidV7())
        .entityName(event.getEntityClass().getSimpleName())
        .eventAction(WebhookConstant.EVENT_ACTION_STATE_CHANGED)
        .timestamp(Instant.now())
        .data(event)
        .build();

    TransactionRuntimeBridge.executeAfterCommit(() -> dispatchSafely(payload));
  }

  /**
   * Dispatches webhook when an entity is deleted after transaction commits.
   *
   * @param event the deletion event
   */
  public void handleEntityDeleted(final EntityDeletedEvent<?> event) {
    if (Objects.isNull(event)) {
      return;
    }

    final WebhookPayloadDto<Object> payload = WebhookPayloadDto.builder()
        .deliveryId(UuidUtil.generateUuidV7())
        .entityName(event.getEntityClass().getSimpleName())
        .eventAction(WebhookConstant.EVENT_ACTION_DELETED)
        .timestamp(Instant.now())
        .data(event.getEntity())
        .build();

    TransactionRuntimeBridge.executeAfterCommit(() -> dispatchSafely(payload));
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
