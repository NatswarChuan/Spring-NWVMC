package io.github.natswarchuan.core.bridge;

import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.common.util.ReflectionMetadataCacheUtil;
import io.github.natswarchuan.module.event.BaseEntityEvent;
import io.github.natswarchuan.module.event.EntityCreatedEvent;
import io.github.natswarchuan.module.event.EntityDeletedEvent;
import io.github.natswarchuan.module.event.EntityStateChangedEvent;
import io.github.natswarchuan.module.event.EntityUpdatedEvent;
import io.github.natswarchuan.module.event.helper.TransactionalOutboxHelper;
import io.github.natswarchuan.module.realtime.listener.EntityEventSseBroadcasterListener;
import io.github.natswarchuan.module.realtime.websocket.listener.EntityEventWebSocketBroadcasterListener;
import io.github.natswarchuan.module.security.listener.DatabaseRbacCacheInvalidationListener;
import io.github.natswarchuan.module.webhook.listener.EntityEventWebhookDispatcherListener;
import java.lang.reflect.Method;
import java.util.Objects;
import lombok.extern.slf4j.Slf4j;

/**
 * Pure Java bridge routing domain entity lifecycle events from Spring {@code
 * PayloadApplicationEvent} instances to transactional outbox, SSE, WebSocket, and webhook
 * listeners without compile-time Spring imports.
 *
 * @author NatswarChuan
 * @version 0.0.1
 * @since 2026-11-15
 */
@Slf4j
public final class EntityDomainEventRoutingBridge {

  private EntityDomainEventRoutingBridge() {
    throw new UnsupportedOperationException(CommonConstant.MSG_UTILITY_CLASS);
  }

  /**
   * Extracts payload from a PayloadApplicationEvent via cached reflection and routes {@link
   * BaseEntityEvent} instances to listeners.
   *
   * @param applicationContext host ApplicationContext
   * @param payloadEvent PayloadApplicationEvent instance
   */
  public static void dispatchPayloadDomainEvent(
      final Object applicationContext, final Object payloadEvent) {
    try {
      final Method getPayloadMethod = ReflectionMetadataCacheUtil.resolveMethod(
          payloadEvent.getClass(), CommonConstant.STR_GET_PAYLOAD);
      if (Objects.isNull(getPayloadMethod)) {
        return;
      }
      final Object payload = getPayloadMethod.invoke(payloadEvent);
      if (payload instanceof BaseEntityEvent<?> domainEvent) {
        routeEntityDomainEvent(applicationContext, domainEvent);
      }
    } catch (final Exception ex) {
      log.debug(CommonConstant.STR_DOMAIN_EVENT_PAYLOAD_ROUTING_SKIPPED, ex.getMessage(), ex);
    }
  }

  /**
   * Routes a {@link BaseEntityEvent} to all registered {@link
   * io.github.natswarchuan.module.event.listener.EntityDomainEventListener} beans sorted by
   * ascending {@code getOrder()}.
   *
   * @param applicationContext host ApplicationContext
   * @param domainEvent BaseEntityEvent instance
   */
  public static void routeEntityDomainEvent(
      final Object applicationContext, final BaseEntityEvent<?> domainEvent) {
    if (Objects.isNull(applicationContext)) {
      return;
    }
    if (Objects.isNull(domainEvent)) {
      return;
    }
    final java.util.Map<String, io.github.natswarchuan.module.event.listener.EntityDomainEventListener>
        listenerMap =
            SpringRuntimeBridge.getBeansOfType(
                applicationContext,
                io.github.natswarchuan.module.event.listener.EntityDomainEventListener.class);
    final java.util.List<io.github.natswarchuan.module.event.listener.EntityDomainEventListener>
        ordered = new java.util.ArrayList<>(listenerMap.values());
    ordered.sort(
        java.util.Comparator.comparingInt(
            io.github.natswarchuan.module.event.listener.EntityDomainEventListener::getOrder));
    for (final io.github.natswarchuan.module.event.listener.EntityDomainEventListener listener :
        ordered) {
      invokeListenerSafely(listener, domainEvent);
    }
  }

  /** Invokes one domain event listener safely so sibling listeners still receive the event. */
  public static void invokeListenerSafely(
      final io.github.natswarchuan.module.event.listener.EntityDomainEventListener listener,
      final BaseEntityEvent<?> domainEvent) {
    if (Objects.isNull(listener)) {
      return;
    }
    try {
      listener.onEntityEvent(domainEvent);
    } catch (final RuntimeException ex) {
      if (listener instanceof TransactionalOutboxHelper) {
        throw ex;
      }
      log.warn(CommonConstant.STR_DOMAIN_EVENT_PAYLOAD_ROUTING_SKIPPED, ex.getMessage(), ex);
    }
  }

  /**
   * Routes EntityCreatedEvent to SSE, WebSocket, and Webhook listeners.
   *
   * @param applicationContext host ApplicationContext
   * @param created EntityCreatedEvent instance
   */
  public static void routeCreatedEvent(
      final Object applicationContext, final EntityCreatedEvent<?> created) {
    final EntityEventSseBroadcasterListener sse =
        SpringRuntimeBridge.getBean(applicationContext, EntityEventSseBroadcasterListener.class);
    if (Objects.nonNull(sse)) {
      sse.onEntityCreated(created);
    }
    final EntityEventWebSocketBroadcasterListener ws = SpringRuntimeBridge.getBean(
        applicationContext, EntityEventWebSocketBroadcasterListener.class);
    if (Objects.nonNull(ws)) {
      ws.onEntityCreated(created);
    }
    final EntityEventWebhookDispatcherListener webhook = SpringRuntimeBridge.getBean(
        applicationContext, EntityEventWebhookDispatcherListener.class);
    if (Objects.nonNull(webhook)) {
      webhook.handleEntityCreated(created);
    }
  }

  /**
   * Routes EntityUpdatedEvent to SSE, WebSocket, and Webhook listeners.
   *
   * @param applicationContext host ApplicationContext
   * @param updated EntityUpdatedEvent instance
   */
  public static void routeUpdatedEvent(
      final Object applicationContext, final EntityUpdatedEvent<?> updated) {
    final EntityEventSseBroadcasterListener sse =
        SpringRuntimeBridge.getBean(applicationContext, EntityEventSseBroadcasterListener.class);
    if (Objects.nonNull(sse)) {
      sse.onEntityUpdated(updated);
    }
    final EntityEventWebSocketBroadcasterListener ws = SpringRuntimeBridge.getBean(
        applicationContext, EntityEventWebSocketBroadcasterListener.class);
    if (Objects.nonNull(ws)) {
      ws.onEntityUpdated(updated);
    }
    final EntityEventWebhookDispatcherListener webhook = SpringRuntimeBridge.getBean(
        applicationContext, EntityEventWebhookDispatcherListener.class);
    if (Objects.nonNull(webhook)) {
      webhook.handleEntityUpdated(updated);
    }
  }

  /**
   * Routes EntityDeletedEvent to SSE, WebSocket, and Webhook listeners.
   *
   * @param applicationContext host ApplicationContext
   * @param deleted EntityDeletedEvent instance
   */
  public static void routeDeletedEvent(
      final Object applicationContext, final EntityDeletedEvent<?> deleted) {
    final EntityEventSseBroadcasterListener sse =
        SpringRuntimeBridge.getBean(applicationContext, EntityEventSseBroadcasterListener.class);
    if (Objects.nonNull(sse)) {
      sse.onEntityDeleted(deleted);
    }
    final EntityEventWebSocketBroadcasterListener ws = SpringRuntimeBridge.getBean(
        applicationContext, EntityEventWebSocketBroadcasterListener.class);
    if (Objects.nonNull(ws)) {
      ws.onEntityDeleted(deleted);
    }
    final EntityEventWebhookDispatcherListener webhook = SpringRuntimeBridge.getBean(
        applicationContext, EntityEventWebhookDispatcherListener.class);
    if (Objects.nonNull(webhook)) {
      webhook.handleEntityDeleted(deleted);
    }
  }

  /**
   * Routes EntityStateChangedEvent to SSE, WebSocket, and Webhook listeners.
   *
   * @param applicationContext host ApplicationContext
   * @param stateChanged EntityStateChangedEvent instance
   */
  public static void routeStateChangedEvent(
      final Object applicationContext, final EntityStateChangedEvent<?> stateChanged) {
    final EntityEventSseBroadcasterListener sse =
        SpringRuntimeBridge.getBean(applicationContext, EntityEventSseBroadcasterListener.class);
    if (Objects.nonNull(sse)) {
      sse.onEntityStateChanged(stateChanged);
    }
    final EntityEventWebSocketBroadcasterListener ws = SpringRuntimeBridge.getBean(
        applicationContext, EntityEventWebSocketBroadcasterListener.class);
    if (Objects.nonNull(ws)) {
      ws.onEntityStateChanged(stateChanged);
    }
    final EntityEventWebhookDispatcherListener webhook = SpringRuntimeBridge.getBean(
        applicationContext, EntityEventWebhookDispatcherListener.class);
    if (Objects.nonNull(webhook)) {
      webhook.handleStateChanged(stateChanged);
    }
  }
}

