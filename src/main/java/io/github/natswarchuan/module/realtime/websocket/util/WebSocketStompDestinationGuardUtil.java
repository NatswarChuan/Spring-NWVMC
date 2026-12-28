package io.github.natswarchuan.module.realtime.websocket.util;

import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.core.annotation.EntitySecurity;
import io.github.natswarchuan.core.annotation.MultiTenant;
import io.github.natswarchuan.core.bridge.SecurityRuntimeBridge;
import io.github.natswarchuan.exception.AccessDeniedBusinessException;
import io.github.natswarchuan.module.realtime.websocket.constant.WebSocketStompConstant;
import java.util.List;
import java.util.Locale;
import java.util.Objects;

/**
 * Pure stateless STOMP destination guard blocking wildcards, traversal tokens, direct client sends
 * to {@code /topic/**}, cross-tenant access, unbound-tenant {@code @MultiTenant} subscriptions, and
 * unauthorized {@code @EntitySecurity} topic reads.
 *
 * @author NatswarChuan
 * @version 0.1.5
 * @since 2026-12-22
 */
public final class WebSocketStompDestinationGuardUtil {

  private WebSocketStompDestinationGuardUtil() {
    throw new UnsupportedOperationException(CommonConstant.MSG_UTILITY_CLASS);
  }

  /** Blocks direct client {@code SEND} frames targeting broker {@code /topic/**} destinations. */
  public static void assertClientSendForbiddenOnTopic(
      final Object accessor, final String command) {
    if (!Objects.equals(command, WebSocketStompConstant.CMD_SEND)) {
      return;
    }
    final String destination = WebSocketStompChannelAuthUtil.readDestination(accessor);
    final String topicPrefix = WebSocketStompConstant.TOPIC_PREFIX + CommonConstant.SLASH_SEPARATOR;
    if (destination.startsWith(topicPrefix)) {
      throw new AccessDeniedBusinessException(
          WebSocketStompConstant.OP_STOMP_FRAME_AUTH,
          WebSocketStompConstant.MSG_STOMP_CLIENT_SEND_FORBIDDEN);
    }
  }

  /** Validates wildcard/traversal guards, tenant namespace isolation, and optional entity RBAC. */
  public static void assertTenantTopicAllowed(final Object accessor, final String command) {
    if (Objects.equals(command, WebSocketStompConstant.CMD_CONNECT)) {
      return;
    }
    final String destination = WebSocketStompChannelAuthUtil.readDestination(accessor);
    final String topicPrefix = WebSocketStompConstant.TOPIC_PREFIX + CommonConstant.SLASH_SEPARATOR;
    if (!destination.startsWith(topicPrefix)) {
      return;
    }
    assertNoWildcardsOrTraversal(destination);
    final String activeTenant = WebSocketStompSessionUtil.resolveBoundTenantOrNull(accessor);
    if (Objects.isNull(activeTenant)) {
      return;
    }
    if (!WebSocketStompConstant.PATTERN_SAFE_TENANT_SEGMENT.matcher(activeTenant).matches()) {
      throw new AccessDeniedBusinessException(
          WebSocketStompConstant.OP_STOMP_FRAME_AUTH, destination);
    }
    final String remainder = destination.substring(topicPrefix.length());
    final String[] segments = remainder.split(CommonConstant.SLASH_SEPARATOR);
    if (segments.length < CommonConstant.THREE) {
      throw new AccessDeniedBusinessException(
          WebSocketStompConstant.OP_STOMP_FRAME_AUTH, destination);
    }
    if (!Objects.equals(segments[CommonConstant.ZERO], activeTenant)) {
      throw new AccessDeniedBusinessException(
          WebSocketStompConstant.OP_STOMP_FRAME_AUTH, destination);
    }
  }

  /** Rejects STOMP topic wildcard and traversal metacharacters fail-closed. */
  public static void assertNoWildcardsOrTraversal(final String destination) {
    final String lower = destination.toLowerCase(Locale.ROOT);
    for (final String token : WebSocketStompConstant.DISALLOWED_DESTINATION_TOKENS) {
      if (lower.contains(token)) {
        throw new AccessDeniedBusinessException(
            WebSocketStompConstant.OP_STOMP_FRAME_AUTH, destination);
      }
    }
  }

  /** Enforces {@code @MultiTenant} bound-tenant and {@code @EntitySecurity} read-role checks. */
  public static void assertEntityTopicSubscriptionAllowed(
      final Class<?> entityClass, final String activeTenant, final List<String> callerRoles) {
    if (Objects.isNull(entityClass)) {
      return;
    }
    assertTenantBoundIfMultiTenant(entityClass, activeTenant);
    final EntitySecurity security = entityClass.getAnnotation(EntitySecurity.class);
    if (Objects.isNull(security)) {
      return;
    }
    if (security.permitAll()) {
      return;
    }
    final String[] readRoles = security.readRoles();
    if (readRoles.length == CommonConstant.ZERO) {
      return;
    }
    final List<String> active = resolveCallerRoles(callerRoles);
    for (final String required : readRoles) {
      if (active.contains(required)) {
        return;
      }
    }
    throw new AccessDeniedBusinessException(
        WebSocketStompConstant.OP_STOMP_FRAME_AUTH,
        WebSocketStompConstant.MSG_STOMP_ENTITY_ROLE_DENIED);
  }

  /** Rejects {@code @MultiTenant} subscriptions when no tenant is bound to the session. */
  public static void assertTenantBoundIfMultiTenant(
      final Class<?> entityClass, final String activeTenant) {
    if (!entityClass.isAnnotationPresent(MultiTenant.class)) {
      return;
    }
    if (Objects.isNull(activeTenant)) {
      throw new AccessDeniedBusinessException(
          WebSocketStompConstant.OP_STOMP_FRAME_AUTH,
          WebSocketStompConstant.MSG_STOMP_UNBOUND_TENANT_DENIED);
    }
  }

  /** Resolves explicit caller role list or falls back to active runtime security authorities. */
  public static List<String> resolveCallerRoles(final List<String> callerRoles) {
    if (Objects.nonNull(callerRoles)) {
      return callerRoles;
    }
    return SecurityRuntimeBridge.getCurrentAuthorities();
  }

  /** Enforces {@code @MultiTenant} and {@code @EntitySecurity} read roles on SUBSCRIBE frames. */
  public static void assertSubscribedEntityTopicAllowed(
      final Object accessor,
      final String command,
      final java.util.function.Function<String, Class<?>> entityResolver) {
    if (!Objects.equals(command, WebSocketStompConstant.CMD_SUBSCRIBE)) {
      return;
    }
    if (Objects.isNull(entityResolver)) {
      return;
    }
    final String destination = WebSocketStompChannelAuthUtil.readDestination(accessor);
    final String topicPrefix = WebSocketStompConstant.TOPIC_PREFIX + CommonConstant.SLASH_SEPARATOR;
    if (!destination.startsWith(topicPrefix)) {
      return;
    }
    final String[] segments =
        destination.substring(topicPrefix.length()).split(CommonConstant.SLASH_SEPARATOR);
    final String entitySegment = resolveEntitySegment(segments);
    if (Objects.isNull(entitySegment)) {
      return;
    }
    final String activeTenant = WebSocketStompSessionUtil.resolveBoundTenantOrNull(accessor);
    assertEntityTopicSubscriptionAllowed(
        entityResolver.apply(entitySegment),
        activeTenant,
        WebSocketStompSessionUtil.resolveSessionRoles(accessor));
  }

  /** Extracts entity topic segment from 2-segment or 3-segment STOMP destinations. */
  public static String resolveEntitySegment(final String[] segments) {
    if (segments.length >= CommonConstant.THREE) {
      return segments[CommonConstant.ONE];
    }
    if (segments.length == CommonConstant.TWO) {
      return segments[CommonConstant.ZERO];
    }
    return null;
  }
}
