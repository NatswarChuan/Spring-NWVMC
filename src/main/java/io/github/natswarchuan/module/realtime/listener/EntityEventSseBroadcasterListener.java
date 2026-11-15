package io.github.natswarchuan.module.realtime.listener;


import io.github.natswarchuan.module.realtime.helper.SseEmitterRegistryHelper;
import io.github.natswarchuan.core.annotation.AutoComponent;
import io.github.natswarchuan.core.bridge.TransactionRuntimeBridge;
import io.github.natswarchuan.module.event.EntityCreatedEvent;
import io.github.natswarchuan.module.event.EntityDeletedEvent;
import io.github.natswarchuan.module.event.EntityStateChangedEvent;
import io.github.natswarchuan.module.event.EntityUpdatedEvent;
import java.util.Objects;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

/**
 * Pure Java domain event listener broadcasting real-time updates via Server-Sent Events after transaction commit.
 *
 * <p>Contains zero compile-time Spring imports, delegating after-commit synchronization to {@link TransactionRuntimeBridge}.
 *
 * @author NatswarChuan
 * @version 0.0.1
 * @since 2026-11-08
 */
@Slf4j
@AutoComponent
@RequiredArgsConstructor
public class EntityEventSseBroadcasterListener {

  private final SseEmitterRegistryHelper sseEmitterRegistryHelper;

  /**
   * Listens for entity creation event and broadcasts SSE to clients after transaction commit.
   *
   * @param event creation event descriptor
   */
  public void onEntityCreated(final EntityCreatedEvent<?> event) {
    if (Objects.isNull(event)) {
      return;
    }
    final String entityName = event.getEntityClass().getSimpleName();
    TransactionRuntimeBridge.executeAfterCommit(() ->
        sseEmitterRegistryHelper.broadcast(entityName, event.getEventType(), event.getEntity())
    );
  }

  /**
   * Listens for entity update event and broadcasts SSE to clients after transaction commit.
   *
   * @param event update event descriptor
   */
  public void onEntityUpdated(final EntityUpdatedEvent<?> event) {
    if (Objects.isNull(event)) {
      return;
    }
    final String entityName = event.getEntityClass().getSimpleName();
    TransactionRuntimeBridge.executeAfterCommit(() ->
        sseEmitterRegistryHelper.broadcast(entityName, event.getEventType(), event.getEntity())
    );
  }

  /**
   * Listens for entity deletion event and broadcasts SSE to clients after transaction commit.
   *
   * @param event deletion event descriptor
   */
  public void onEntityDeleted(final EntityDeletedEvent<?> event) {
    if (Objects.isNull(event)) {
      return;
    }
    final String entityName = event.getEntityClass().getSimpleName();
    TransactionRuntimeBridge.executeAfterCommit(() ->
        sseEmitterRegistryHelper.broadcast(entityName, event.getEventType(), event.getEntity())
    );
  }

  /**
   * Listens for entity state transition event and broadcasts SSE to clients after transaction commit.
   *
   * @param event state change event descriptor
   */
  public void onEntityStateChanged(final EntityStateChangedEvent<?> event) {
    if (Objects.isNull(event)) {
      return;
    }
    final String entityName = event.getEntityClass().getSimpleName();
    TransactionRuntimeBridge.executeAfterCommit(() ->
        sseEmitterRegistryHelper.broadcast(entityName, event.getEventType(), event.getEntity())
    );
  }
}
