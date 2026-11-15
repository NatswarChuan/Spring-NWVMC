package io.github.natswarchuan.module.realtime.websocket.listener;


import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.core.annotation.AutoComponent;
import io.github.natswarchuan.core.bridge.TransactionRuntimeBridge;
import io.github.natswarchuan.module.event.EntityCreatedEvent;
import io.github.natswarchuan.module.event.EntityDeletedEvent;
import io.github.natswarchuan.module.event.EntityStateChangedEvent;
import io.github.natswarchuan.module.event.EntityUpdatedEvent;
import io.github.natswarchuan.module.realtime.websocket.helper.WebSocketEntityBroadcasterHelper;
import java.util.Objects;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

/**
 * Domain event listener broadcasting committed entity changes to STOMP WebSocket topics.
 *
 * <p>Executes strictly after transaction commitment via {@link TransactionRuntimeBridge}
 * to prevent publishing uncommitted dirty reads to connected real-time clients.
 *
 * @author NatswarChuan
 * @version 0.0.1
 * @since 2026-11-07
 */
@Slf4j
@AutoComponent
@RequiredArgsConstructor
public class EntityEventWebSocketBroadcasterListener {

  private final WebSocketEntityBroadcasterHelper broadcasterHelper;

  /**
   * Listens for entity creation events and broadcasts to WebSocket subscribers after commit.
   *
   * @param event creation event descriptor
   */
  public void onEntityCreated(final EntityCreatedEvent<?> event) {
    if (Objects.isNull(event)) {
      return;
    }
    final String entityName = event.getEntityClass().getSimpleName();
    TransactionRuntimeBridge.executeAfterCommit(() ->
        broadcasterHelper.broadcastEntityEvent(entityName, event.getEventType(), event.getEntity())
    );
  }

  /**
   * Listens for entity update events and broadcasts to WebSocket subscribers after commit.
   *
   * @param event update event descriptor
   */
  public void onEntityUpdated(final EntityUpdatedEvent<?> event) {
    if (Objects.isNull(event)) {
      return;
    }
    final String entityName = event.getEntityClass().getSimpleName();
    TransactionRuntimeBridge.executeAfterCommit(() ->
        broadcasterHelper.broadcastEntityEvent(entityName, event.getEventType(), event.getEntity())
    );
  }

  /**
   * Listens for entity deletion events and broadcasts to WebSocket subscribers after commit.
   *
   * @param event deletion event descriptor
   */
  public void onEntityDeleted(final EntityDeletedEvent<?> event) {
    if (Objects.isNull(event)) {
      return;
    }
    final String entityName = event.getEntityClass().getSimpleName();
    TransactionRuntimeBridge.executeAfterCommit(() ->
        broadcasterHelper.broadcastEntityEvent(entityName, event.getEventType(), event.getEntity())
    );
  }

  /**
   * Listens for entity state machine transitions and broadcasts to WebSocket subscribers after commit.
   *
   * @param event state change event descriptor
   */
  public void onEntityStateChanged(final EntityStateChangedEvent<?> event) {
    if (Objects.isNull(event)) {
      return;
    }
    final String entityName = event.getEntityClass().getSimpleName();
    TransactionRuntimeBridge.executeAfterCommit(() ->
        broadcasterHelper.broadcastEntityEvent(entityName, CommonConstant.STR_STATE_CHANGED, event.getEntity())
    );
  }
}
