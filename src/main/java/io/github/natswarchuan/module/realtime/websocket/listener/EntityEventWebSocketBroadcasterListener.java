package io.github.natswarchuan.module.realtime.websocket.listener;


import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.core.annotation.AutoComponent;
import io.github.natswarchuan.core.bridge.TransactionRuntimeBridge;
import io.github.natswarchuan.module.event.EntityCreatedEvent;
import io.github.natswarchuan.module.event.EntityDeletedEvent;
import io.github.natswarchuan.module.event.EntityStateChangedEvent;
import io.github.natswarchuan.module.event.EntityUpdatedEvent;
import io.github.natswarchuan.module.realtime.websocket.helper.WebSocketEntityBroadcasterHelper;
import io.github.natswarchuan.module.security.helper.FieldSecurityMaskingHelper;
import io.github.natswarchuan.module.security.util.FieldDetachedCopyUtil;
import java.util.Objects;
import lombok.extern.slf4j.Slf4j;

/**
 * Domain event listener broadcasting committed entity changes to STOMP WebSocket topics.
 *
 * <p>Executes strictly after transaction commitment via {@link TransactionRuntimeBridge} and
 * applies detached {@code @FieldSecurity} response masking prior to broadcast.
 *
 * @author NatswarChuan
 * @version 0.1.2
 * @since 2026-11-07
 */
@Slf4j
@AutoComponent
public class EntityEventWebSocketBroadcasterListener {

  private final WebSocketEntityBroadcasterHelper broadcasterHelper;
  private final FieldSecurityMaskingHelper fieldSecurityMaskingHelper;

  /**
   * Backward-compatible constructor for tests without field-security masking helper.
   *
   * @param broadcasterHelper STOMP WebSocket entity broadcaster helper
   */
  public EntityEventWebSocketBroadcasterListener(
      final WebSocketEntityBroadcasterHelper broadcasterHelper) {
    this(broadcasterHelper, null);
  }

  /**
   * Primary DI constructor masking restricted entity fields prior to WebSocket broadcasts.
   *
   * @param broadcasterHelper STOMP WebSocket entity broadcaster helper
   * @param fieldSecurityMaskingHelper detached field-security masking helper
   */
  public EntityEventWebSocketBroadcasterListener(
      final WebSocketEntityBroadcasterHelper broadcasterHelper,
      final FieldSecurityMaskingHelper fieldSecurityMaskingHelper) {
    this.broadcasterHelper = broadcasterHelper;
    this.fieldSecurityMaskingHelper = fieldSecurityMaskingHelper;
  }

  /**
   * Masks restricted entity attributes on a detached copy using least-privilege anonymous
   * authorities so multi-subscriber WebSocket topics never receive actor-privileged data.
   *
   * @param payload source entity payload
   * @return detached, anonymized payload copy
   */
  public Object maskBroadcastPayload(final Object payload) {
    if (Objects.isNull(this.fieldSecurityMaskingHelper)) {
      return FieldDetachedCopyUtil.createDetachedCopy(payload);
    }
    return this.fieldSecurityMaskingHelper.maskBroadcastDetachedCopy(payload);
  }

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
    final Object sanitizedPayload = maskBroadcastPayload(event.getEntity());
    TransactionRuntimeBridge.executeAfterCommit(() ->
        broadcasterHelper.broadcastEntityEvent(entityName, event.getEventType(), sanitizedPayload)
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
    final Object sanitizedPayload = maskBroadcastPayload(event.getEntity());
    TransactionRuntimeBridge.executeAfterCommit(() ->
        broadcasterHelper.broadcastEntityEvent(entityName, event.getEventType(), sanitizedPayload)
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
    final Object sanitizedPayload = maskBroadcastPayload(event.getEntity());
    TransactionRuntimeBridge.executeAfterCommit(() ->
        broadcasterHelper.broadcastEntityEvent(entityName, event.getEventType(), sanitizedPayload)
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
    final Object sanitizedPayload = maskBroadcastPayload(event.getEntity());
    TransactionRuntimeBridge.executeAfterCommit(() ->
        broadcasterHelper.broadcastEntityEvent(entityName, CommonConstant.STR_STATE_CHANGED, sanitizedPayload)
    );
  }
}
