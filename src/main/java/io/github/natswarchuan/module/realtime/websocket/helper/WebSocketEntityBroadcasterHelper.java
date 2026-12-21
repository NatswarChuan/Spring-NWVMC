package io.github.natswarchuan.module.realtime.websocket.helper;


import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.common.util.ReflectionMetadataCacheUtil;
import io.github.natswarchuan.core.annotation.AutoComponent;
import io.github.natswarchuan.core.annotation.MultiTenant;
import io.github.natswarchuan.module.realtime.websocket.constant.WebSocketStompConstant;
import io.github.natswarchuan.module.security.context.TenantContextHolder;
import java.lang.reflect.Method;
import java.util.Objects;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

/**
 * Helper component broadcasting domain entity events to subscribed STOMP WebSocket topics.
 *
 * <p>Enables reactive frontend dashboards, live notifications, and real-time collaboration
 * by publishing events to {@code /topic/{entityName}/created}, {@code /topic/{entityName}/updated}, etc.
 *
 * @author NatswarChuan
 * @version 0.0.1
 * @since 2026-11-07
 */
@Slf4j
@AutoComponent
public final class WebSocketEntityBroadcasterHelper {

  private Object messagingTemplate;

  /**
   * Default public constructor for container discovery.
   */
  public WebSocketEntityBroadcasterHelper() {
    this.messagingTemplate = null;
  }

  /**
   * Public constructor initializing broadcaster with messaging template instance.
   *
   * @param messagingTemplate messaging template instance
   */
  public WebSocketEntityBroadcasterHelper(final Object messagingTemplate) {
    this.messagingTemplate = messagingTemplate;
  }

  /**
   * Binds host messaging template instance.
   *
   * @param messagingTemplate messaging template instance
   */
  public void setMessagingTemplate(final Object messagingTemplate) {
    this.messagingTemplate = messagingTemplate;
  }

  /**
   * Discovers the convertAndSend method on messaging template instance via reflection.
   *
   * @param targetClass template class
   * @return matching Method or null
   */
  public Method findConvertAndSendMethod(final Class<?> targetClass) {
    if (Objects.isNull(targetClass)) {
      return null;
    }
    final Method primary = ReflectionMetadataCacheUtil.resolveMethod(
        targetClass, CommonConstant.STR_CONVERT_AND_SEND, String.class, Object.class);
    if (Objects.nonNull(primary)) {
      return primary;
    }
    return ReflectionMetadataCacheUtil.resolveMethod(
        targetClass, CommonConstant.STR_CONVERT_AND_SEND, Object.class, Object.class);
  }

  /**
   * Broadcasts an entity lifecycle event using tenant-namespaced topics when {@code entityClass}
   * carries {@link MultiTenant} and a tenant context is bound.
   */
  public void broadcastEntityEvent(
      final Class<?> entityClass, final String eventType, final Object payload) {
    if (Objects.isNull(entityClass)) {
      return;
    }
    if (Objects.isNull(eventType)) {
      return;
    }
    if (Objects.isNull(messagingTemplate)) {
      return;
    }
    final String topicDestination = buildTopicDestination(entityClass, eventType);
    dispatchToDestination(topicDestination, entityClass.getSimpleName(), payload);
  }

  /**
   * Broadcasts an entity lifecycle event to the corresponding STOMP topic destination.
   *
   * @param entityName simple entity class name (e.g. Product, Order)
   * @param eventType lifecycle event action (created, updated, deleted, state-changed)
   * @param payload event payload object
   */
  public void broadcastEntityEvent(
      final String entityName,
      final String eventType,
      final Object payload) {
    if (Objects.isNull(entityName)) {
      return;
    }
    if (Objects.isNull(eventType)) {
      return;
    }
    if (Objects.isNull(messagingTemplate)) {
      return;
    }
    final String topicDestination = buildTopicDestination(entityName, eventType);
    dispatchToDestination(topicDestination, entityName, payload);
  }

  /** Dispatches serialized payload onto the computed STOMP destination reflectively. */
  public void dispatchToDestination(
      final String topicDestination, final String entityName, final Object payload) {
    log.info(WebSocketStompConstant.LOG_START_WS_BROADCAST, topicDestination, entityName);
    try {
      final Method sendMethod = findConvertAndSendMethod(messagingTemplate.getClass());
      if (Objects.nonNull(sendMethod)) {
        sendMethod.invoke(messagingTemplate, topicDestination, payload);
      }
    } catch (final Exception ex) {
      log.debug(CommonConstant.STR_WEB_SOCKET_BROADCAST_REFLECTION_SKIP, ex.getMessage(), ex);
    }
    log.info(WebSocketStompConstant.LOG_FINISH_WS_BROADCAST, topicDestination);
  }

  /**
   * Builds {@code /topic/{tenantId}/{entity}/{event}} for {@link MultiTenant} entities with a
   * bound tenant, or {@code /topic/{entity}/{event}} for global entities.
   */
  public String buildTopicDestination(final Class<?> entityClass, final String eventType) {
    final String baseSuffix = buildRelativeTopicSuffix(entityClass.getSimpleName(), eventType);
    if (!entityClass.isAnnotationPresent(MultiTenant.class)) {
      return WebSocketStompConstant.TOPIC_PREFIX + CommonConstant.SLASH_SEPARATOR + baseSuffix;
    }
    final String tenantId = TenantContextHolder.getTenantId();
    if (Objects.isNull(tenantId)) {
      return WebSocketStompConstant.TOPIC_PREFIX + CommonConstant.SLASH_SEPARATOR + baseSuffix;
    }
    if (tenantId.isBlank()) {
      return WebSocketStompConstant.TOPIC_PREFIX + CommonConstant.SLASH_SEPARATOR + baseSuffix;
    }
    return WebSocketStompConstant.TOPIC_PREFIX
        + CommonConstant.SLASH_SEPARATOR
        + tenantId.trim()
        + CommonConstant.SLASH_SEPARATOR
        + baseSuffix;
  }

  /**
   * Constructs the full topic destination path for an entity lifecycle event.
   *
   * @param entityName simple entity class name
   * @param eventType event action identifier
   * @return formatted STOMP topic URI path
   */
  public String buildTopicDestination(final String entityName, final String eventType) {
    return WebSocketStompConstant.TOPIC_PREFIX
        + CommonConstant.SLASH_SEPARATOR
        + buildRelativeTopicSuffix(entityName, eventType);
  }

  /** Builds lowercase {@code {entity}/{event}} suffix stripping redundant {@code entity} prefix. */
  public String buildRelativeTopicSuffix(final String entityName, final String eventType) {
    final String lowerEntity = entityName.toLowerCase();
    String lowerEvent = eventType.toLowerCase();
    if (lowerEvent.startsWith(CommonConstant.STR_ENTITY)) {
      lowerEvent = lowerEvent.substring(CommonConstant.STR_ENTITY.length());
    }
    return lowerEntity + CommonConstant.SLASH_SEPARATOR + lowerEvent;
  }
}
