package io.github.natswarchuan.module.realtime.websocket.helper;

import io.github.natswarchuan.common.constant.BridgeConstant;
import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.common.util.ReflectionMetadataCacheUtil;
import io.github.natswarchuan.core.annotation.AutoComponent;
import io.github.natswarchuan.core.annotation.EntitySecurity;
import io.github.natswarchuan.core.annotation.MultiTenant;
import io.github.natswarchuan.core.bridge.RuntimeContext;
import io.github.natswarchuan.module.realtime.websocket.constant.WebSocketStompConstant;
import io.github.natswarchuan.module.security.context.TenantContextHolder;
import java.lang.reflect.Method;
import java.util.Locale;
import java.util.Objects;
import lombok.extern.slf4j.Slf4j;

/**
 * Helper component broadcasting domain entity events to subscribed STOMP WebSocket topics with lazy
 * {@code SimpMessagingTemplate} resolution and owner-scoped broadcast suppression.
 *
 * @author NatswarChuan
 * @version 0.1.5
 * @since 2026-11-07
 */
@Slf4j
@AutoComponent
public final class WebSocketEntityBroadcasterHelper {

  private final RuntimeContext runtimeContext;
  private volatile Object messagingTemplate;

  /** Default public constructor for standalone tests. */
  public WebSocketEntityBroadcasterHelper() {
    this.runtimeContext = null;
    this.messagingTemplate = null;
  }

  /** Constructor initializing broadcaster with an explicit messaging template instance. */
  public WebSocketEntityBroadcasterHelper(final Object messagingTemplate) {
    this.runtimeContext = null;
    this.messagingTemplate = messagingTemplate;
  }

  /** Primary DI constructor lazily resolving host {@code SimpMessagingTemplate} when present. */
  public WebSocketEntityBroadcasterHelper(final RuntimeContext runtimeContext) {
    this.runtimeContext = runtimeContext;
    this.messagingTemplate = null;
  }

  /** Binds host messaging template instance explicitly. */
  public void setMessagingTemplate(final Object messagingTemplate) {
    this.messagingTemplate = messagingTemplate;
  }

  /** Returns explicit or lazily resolved {@code SimpMessagingTemplate}, or {@code null}. */
  public Object resolveMessagingTemplate() {
    final Object current = this.messagingTemplate;
    if (Objects.nonNull(current)) {
      return current;
    }
    if (Objects.isNull(this.runtimeContext)) {
      return null;
    }
    final Class<?> templateClass =
        ReflectionMetadataCacheUtil.resolveClass(BridgeConstant.CLASS_SIMP_MESSAGING_TEMPLATE);
    if (Objects.isNull(templateClass)) {
      return null;
    }
    try {
      final Object resolved = this.runtimeContext.getBean(templateClass);
      if (Objects.nonNull(resolved)) {
        this.messagingTemplate = resolved;
      }
      return resolved;
    } catch (final Exception ex) {
      return null;
    }
  }

  /** Discovers the {@code convertAndSend} method on messaging template via cached reflection. */
  public Method findConvertAndSendMethod(final Class<?> targetClass) {
    if (Objects.isNull(targetClass)) {
      return null;
    }
    final Method primary =
        ReflectionMetadataCacheUtil.resolveMethod(
            targetClass, CommonConstant.STR_CONVERT_AND_SEND, String.class, Object.class);
    if (Objects.nonNull(primary)) {
      return primary;
    }
    return ReflectionMetadataCacheUtil.resolveMethod(
        targetClass, CommonConstant.STR_CONVERT_AND_SEND, Object.class, Object.class);
  }

  /**
   * Returns {@code true} when {@code entityClass} declares an {@code ownerField} RLS constraint
   * that must not leak onto tenant-wide or global STOMP broadcast topics.
   */
  public boolean isOwnerScopedBroadcastSuppressed(final Class<?> entityClass) {
    final EntitySecurity security = entityClass.getAnnotation(EntitySecurity.class);
    if (Objects.isNull(security)) {
      return false;
    }
    final String ownerField = security.ownerField();
    if (Objects.isNull(ownerField)) {
      return false;
    }
    return !ownerField.isBlank();
  }

  /** Broadcasts an entity lifecycle event using tenant-namespaced topics when {@link MultiTenant}. */
  public void broadcastEntityEvent(
      final Class<?> entityClass, final String eventType, final Object payload) {
    if (Objects.isNull(entityClass)) {
      return;
    }
    if (Objects.isNull(eventType)) {
      return;
    }
    if (isOwnerScopedBroadcastSuppressed(entityClass)) {
      log.debug(
          WebSocketStompConstant.LOG_OWNER_BROADCAST_SUPPRESSED,
          entityClass.getSimpleName(),
          eventType);
      return;
    }
    if (Objects.isNull(resolveMessagingTemplate())) {
      return;
    }
    final String topicDestination = buildTopicDestination(entityClass, eventType);
    if (Objects.isNull(topicDestination)) {
      log.debug(
          WebSocketStompConstant.LOG_OWNER_BROADCAST_SUPPRESSED,
          entityClass.getSimpleName(),
          eventType);
      return;
    }
    dispatchToDestination(topicDestination, entityClass.getSimpleName(), payload);
  }

  /**
   * Broadcasts an entity lifecycle event to the corresponding STOMP topic destination.
   *
   * @deprecated Prefer {@code broadcastEntityEvent(Class, String, Object)} so tenant scoping applies.
   */
  @Deprecated(since = "0.1.6", forRemoval = true)
  public void broadcastEntityEvent(
      final String entityName, final String eventType, final Object payload) {
    if (Objects.isNull(entityName)) {
      return;
    }
    if (Objects.isNull(eventType)) {
      return;
    }
    if (Objects.isNull(resolveMessagingTemplate())) {
      return;
    }
    final String topicDestination = buildTopicDestination(entityName, eventType);
    dispatchToDestination(topicDestination, entityName, payload);
  }

  /** Dispatches serialized payload onto the computed STOMP destination reflectively. */
  public void dispatchToDestination(
      final String topicDestination, final String entityName, final Object payload) {
    final Object template = resolveMessagingTemplate();
    if (Objects.isNull(template)) {
      return;
    }
    log.info(WebSocketStompConstant.LOG_START_WS_BROADCAST, topicDestination, entityName);
    try {
      final Method sendMethod = findConvertAndSendMethod(template.getClass());
      if (Objects.nonNull(sendMethod)) {
        sendMethod.invoke(template, topicDestination, payload);
      }
    } catch (final Exception ex) {
      log.debug(CommonConstant.STR_WEB_SOCKET_BROADCAST_REFLECTION_SKIP, ex.getMessage(), ex);
    }
    log.info(WebSocketStompConstant.LOG_FINISH_WS_BROADCAST, topicDestination);
  }

  /** Builds {@code /topic/{tenantId}/{entity}/{event}} for {@link MultiTenant} entities, or null. */
  public String buildTopicDestination(final Class<?> entityClass, final String eventType) {
    final String baseSuffix = buildRelativeTopicSuffix(entityClass.getSimpleName(), eventType);
    if (!entityClass.isAnnotationPresent(MultiTenant.class)) {
      return WebSocketStompConstant.TOPIC_PREFIX + CommonConstant.SLASH_SEPARATOR + baseSuffix;
    }
    if (!TenantContextHolder.isTenantBound()) {
      return null;
    }
    final String tenantId = TenantContextHolder.getTenantId();
    return WebSocketStompConstant.TOPIC_PREFIX
        + CommonConstant.SLASH_SEPARATOR
        + tenantId.trim()
        + CommonConstant.SLASH_SEPARATOR
        + baseSuffix;
  }

  /** Constructs the full topic destination path for an entity lifecycle event. */
  public String buildTopicDestination(final String entityName, final String eventType) {
    return WebSocketStompConstant.TOPIC_PREFIX
        + CommonConstant.SLASH_SEPARATOR
        + buildRelativeTopicSuffix(entityName, eventType);
  }

  /** Builds lowercase {@code {entity}/{event}} suffix stripping redundant {@code entity} prefix. */
  public String buildRelativeTopicSuffix(final String entityName, final String eventType) {
    final String lowerEntity = entityName.toLowerCase(Locale.ROOT);
    String lowerEvent = eventType.toLowerCase(Locale.ROOT);
    if (lowerEvent.startsWith(CommonConstant.STR_ENTITY)) {
      lowerEvent = lowerEvent.substring(CommonConstant.STR_ENTITY.length());
    }
    return lowerEntity + CommonConstant.SLASH_SEPARATOR + lowerEvent;
  }
}
