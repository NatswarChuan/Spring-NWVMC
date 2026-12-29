package io.github.natswarchuan.module.realtime.listener;


import io.github.natswarchuan.module.realtime.helper.SseEmitterRegistryHelper;
import io.github.natswarchuan.core.annotation.AutoComponent;
import io.github.natswarchuan.core.bridge.TransactionRuntimeBridge;
import io.github.natswarchuan.core.helper.EntityCloneSnapshotHelper;
import io.github.natswarchuan.module.event.EntityCreatedEvent;
import io.github.natswarchuan.module.event.EntityDeletedEvent;
import io.github.natswarchuan.module.event.EntityStateChangedEvent;
import io.github.natswarchuan.module.event.EntityUpdatedEvent;
import io.github.natswarchuan.module.realtime.util.SseEmitterReflectionUtil;
import io.github.natswarchuan.module.security.helper.FieldSecurityMaskingHelper;
import java.util.Objects;

/**
 * Pure Java domain event listener broadcasting tenant-isolated, field-masked real-time updates
 * via Server-Sent Events after transaction commit.
 *
 * <p>Contains zero compile-time Spring imports, delegating after-commit synchronization to {@link
 * TransactionRuntimeBridge}.
 *
 * @author NatswarChuan
 * @version 0.1.1
 * @since 2026-11-08
 */
@AutoComponent
public class EntityEventSseBroadcasterListener
    implements io.github.natswarchuan.module.event.listener.EntityDomainEventListener {

  private final SseEmitterRegistryHelper sseEmitterRegistryHelper;
  private final EntityCloneSnapshotHelper entityCloneSnapshotHelper;
  private final FieldSecurityMaskingHelper fieldSecurityMaskingHelper;

  /**
   * Backward-compatible constructor initializing broadcaster without masking helpers.
   *
   * @param sseEmitterRegistryHelper SSE registry helper
   */
  public EntityEventSseBroadcasterListener(
      final SseEmitterRegistryHelper sseEmitterRegistryHelper) {
    this(sseEmitterRegistryHelper, null, null);
  }

  /**
   * Primary DI constructor cloning and masking sensitive fields prior to tenant-scoped SSE
   * emission.
   *
   * @param sseEmitterRegistryHelper SSE registry helper
   * @param entityCloneSnapshotHelper detached clone helper
   * @param fieldSecurityMaskingHelper field-level masking helper
   */
  public EntityEventSseBroadcasterListener(
      final SseEmitterRegistryHelper sseEmitterRegistryHelper,
      final EntityCloneSnapshotHelper entityCloneSnapshotHelper,
      final FieldSecurityMaskingHelper fieldSecurityMaskingHelper) {
    this.sseEmitterRegistryHelper = sseEmitterRegistryHelper;
    this.entityCloneSnapshotHelper = entityCloneSnapshotHelper;
    this.fieldSecurityMaskingHelper = fieldSecurityMaskingHelper;
  }

  /** {@inheritDoc} */
  @Override
  public void onEntityEvent(final io.github.natswarchuan.module.event.BaseEntityEvent<?> event) {
    if (event instanceof EntityCreatedEvent<?> created) {
      onEntityCreated(created);
      return;
    }
    if (event instanceof EntityUpdatedEvent<?> updated) {
      onEntityUpdated(updated);
      return;
    }
    if (event instanceof EntityDeletedEvent<?> deleted) {
      onEntityDeleted(deleted);
      return;
    }
    if (event instanceof EntityStateChangedEvent<?> stateChanged) {
      onEntityStateChanged(stateChanged);
    }
  }

  /** {@inheritDoc} */
  @Override
  public int getOrder() {
    return 30;
  }

  /**
   * Listens for entity creation event and broadcasts SSE to clients after transaction commit.
   *
   * @param event creation event descriptor
   */
  public void onEntityCreated(final EntityCreatedEvent<?> event) {
    if (Objects.isNull(event)) {
      return;
    }
    publishAfterCommit(event.getEntityClass(), event.getEventType(), event.getEntity());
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
    publishAfterCommit(event.getEntityClass(), event.getEventType(), event.getEntity());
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
    publishAfterCommit(event.getEntityClass(), event.getEventType(), event.getEntity());
  }

  /**
   * Listens for entity state transition event and broadcasts SSE to clients after transaction
   * commit.
   *
   * @param event state change event descriptor
   */
  public void onEntityStateChanged(final EntityStateChangedEvent<?> event) {
    if (Objects.isNull(event)) {
      return;
    }
    publishAfterCommit(event.getEntityClass(), event.getEventType(), event.getEntity());
  }

  /**
   * Schedules a tenant-scoped, cloned, field-masked SSE broadcast immediately after TX commit.
   *
   * @param entityClass domain entity class
   * @param eventType event type identifier
   * @param rawEntity event payload entity
   */
  public void publishAfterCommit(
      final Class<?> entityClass, final String eventType, final Object rawEntity) {
    final String entityName = entityClass.getSimpleName();
    final String activeTenant = SseEmitterReflectionUtil.captureActiveTenantId();
    final Object sanitizedPayload = sanitizeBroadcastPayload(rawEntity);
    TransactionRuntimeBridge.executeAfterCommit(
        () ->
            sseEmitterRegistryHelper.broadcastToTenant(
                io.github.natswarchuan.module.realtime.dto.SseTenantBroadcastDto.builder()
                    .entityName(entityName)
                    .tenantId(activeTenant)
                    .eventType(eventType)
                    .data(sanitizedPayload)
                    .build()));
  }

  /**
   * Creates a detached clone and masks sensitive fields using least-privilege authorities before
   * sending over SSE.
   *
   * @param rawEntity original event entity payload
   * @return detached, masked payload safe for shared SSE channels
   */
  public Object sanitizeBroadcastPayload(final Object rawEntity) {
    if (Objects.isNull(rawEntity)) {
      return null;
    }
    Object candidate = rawEntity;
    if (Objects.nonNull(entityCloneSnapshotHelper)) {
      candidate = entityCloneSnapshotHelper.createDetachedShallowCopy(rawEntity);
    } else {
      candidate =
          io.github.natswarchuan.module.security.util.FieldDetachedCopyUtil.createDetachedCopy(
              rawEntity);
    }
    if (Objects.nonNull(fieldSecurityMaskingHelper)) {
      candidate = fieldSecurityMaskingHelper.applyBroadcastMasking(candidate);
    }
    return candidate;
  }
}
