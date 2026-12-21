package io.github.natswarchuan.module.realtime.websocket.util;

import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.core.bridge.SecurityRuntimeBridge;
import io.github.natswarchuan.module.realtime.websocket.constant.WebSocketStompConstant;
import io.github.natswarchuan.module.security.context.TenantContextHolder;
import io.github.natswarchuan.module.security.helper.JwtTokenProviderHelper;
import io.github.natswarchuan.module.security.model.EnterpriseUserPrincipal;
import java.util.Map;
import java.util.Objects;

/**
 * Pure stateless utility capturing authenticated identity and tenant scope in WebSocket handshake
 * session attributes and resolving them cleanly on inbound STOMP channel threads.
 *
 * @author NatswarChuan
 * @version 0.1.4
 * @since 2026-12-22
 */
public final class WebSocketStompSessionUtil {

  private WebSocketStompSessionUtil() {
    throw new UnsupportedOperationException(CommonConstant.MSG_UTILITY_CLASS);
  }

  /**
   * Stores authenticated principal, roles, and tenant ID inside WebSocket handshake session map.
   *
   * @param request raw {@code ServerHttpRequest}
   * @param args {@code HandshakeInterceptor#beforeHandshake} argument array
   * @param jwtHelper optional JWT validation helper
   */
  @SuppressWarnings(CommonConstant.SUPPRESS_UNCHECKED)
  public static void populateHandshakeAttributes(
      final Object request, final Object[] args, final JwtTokenProviderHelper jwtHelper) {
    if (Objects.isNull(args)) {
      return;
    }
    if (args.length < CommonConstant.FOUR) {
      return;
    }
    if (!(args[CommonConstant.THREE] instanceof Map<?, ?> rawMap)) {
      return;
    }
    final Map<String, Object> attrs = (Map<String, Object>) rawMap;
    final EnterpriseUserPrincipal jwtPrincipal = resolveJwtPrincipal(request, jwtHelper);
    if (Objects.nonNull(jwtPrincipal)) {
      applyPrincipalAttributes(attrs, jwtPrincipal);
      return;
    }
    applyContextAttributes(attrs);
  }

  /** Extracts validated {@link EnterpriseUserPrincipal} from upgrade headers or query JWT. */
  public static EnterpriseUserPrincipal resolveJwtPrincipal(
      final Object request, final JwtTokenProviderHelper jwtHelper) {
    if (Objects.isNull(jwtHelper)) {
      return null;
    }
    final String token = WebSocketSecurityUtil.extractHandshakeJwt(request);
    if (Objects.isNull(token)) {
      return null;
    }
    return jwtHelper.extractPrincipalIfValid(token);
  }

  /** Copies principal username, roles, and tenant ID from JWT principal into session attributes. */
  public static void applyPrincipalAttributes(
      final Map<String, Object> attrs, final EnterpriseUserPrincipal principal) {
    if (Objects.nonNull(principal.getUsername())) {
      attrs.put(WebSocketStompConstant.ATTR_WS_PRINCIPAL, principal.getUsername());
    }
    if (Objects.nonNull(principal.getRoles())) {
      attrs.put(WebSocketStompConstant.ATTR_WS_ROLES, principal.getRoles());
    }
    putIfNonBlankTenant(attrs, principal.getTenantId());
  }

  /** Falls back to active runtime security context when handshake authenticated without raw JWT. */
  public static void applyContextAttributes(final Map<String, Object> attrs) {
    if (SecurityRuntimeBridge.isAuthenticated()) {
      final String principal = SecurityRuntimeBridge.getCurrentPrincipal();
      if (Objects.nonNull(principal)) {
        attrs.put(WebSocketStompConstant.ATTR_WS_PRINCIPAL, principal);
      }
    }
    if (TenantContextHolder.isTenantBound()) {
      putIfNonBlankTenant(attrs, TenantContextHolder.getTenantId());
    }
  }

  /** Stores non-blank tenant identifier into WebSocket session attributes. */
  public static void putIfNonBlankTenant(final Map<String, Object> attrs, final String tenantId) {
    if (Objects.isNull(tenantId)) {
      return;
    }
    final String trimmed = tenantId.trim();
    if (!trimmed.isEmpty()) {
      attrs.put(WebSocketStompConstant.ATTR_WS_TENANT_ID, trimmed);
    }
  }

  /** Returns session attributes map from {@code StompHeaderAccessor}, or {@code null}. */
  @SuppressWarnings(CommonConstant.SUPPRESS_UNCHECKED)
  public static Map<String, Object> readSessionAttributes(final Object accessor) {
    final Object raw =
        WebSocketStompChannelAuthUtil.invokeNoArg(
            accessor, WebSocketStompConstant.METHOD_GET_SESSION_ATTRIBUTES);
    if (raw instanceof Map<?, ?> map) {
      return (Map<String, Object>) map;
    }
    return null;
  }

  /** Returns {@code true} when WebSocket handshake recorded an authenticated principal. */
  public static boolean hasSessionPrincipal(final Object accessor) {
    final Map<String, Object> attrs = readSessionAttributes(accessor);
    if (Objects.isNull(attrs)) {
      return false;
    }
    final Object principal = attrs.get(WebSocketStompConstant.ATTR_WS_PRINCIPAL);
    return Objects.nonNull(principal);
  }

  /** Resolves bound tenant from session attributes first, then bound ThreadLocal (never public). */
  public static String resolveBoundTenantOrNull(final Object accessor) {
    final Map<String, Object> attrs = readSessionAttributes(accessor);
    if (Objects.nonNull(attrs)) {
      final Object rawTenant = attrs.get(WebSocketStompConstant.ATTR_WS_TENANT_ID);
      if (rawTenant instanceof String sessionTenant) {
        if (!sessionTenant.isBlank()) {
          return sessionTenant.trim();
        }
      }
    }
    if (!TenantContextHolder.isTenantBound()) {
      return null;
    }
    final String threadTenant = TenantContextHolder.getTenantId();
    if (Objects.isNull(threadTenant)) {
      return null;
    }
    if (threadTenant.isBlank()) {
      return null;
    }
    return threadTenant.trim();
  }
}
