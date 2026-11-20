package io.github.natswarchuan.common.util;

import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.common.constant.RoleConstant;
import io.github.natswarchuan.common.constant.SecurityConstant;
import io.github.natswarchuan.config.properties.ControllerToApiProperties;
import io.github.natswarchuan.config.properties.DevStudioProperties;
import io.github.natswarchuan.core.bridge.SecurityRuntimeBridge;
import io.github.natswarchuan.exception.AccessDeniedBusinessException;
import io.github.natswarchuan.exception.UnauthorizedBusinessException;
import java.util.List;
import java.util.Objects;

/**
 * Pure Java utility enforcing Secure-by-Default surface gating and RBAC authorization checks
 * across Developer Studio, Code Ejection, and system telemetry endpoints.
 *
 * <p>Permits unauthenticated inspection when {@code app.framework.studio.enabled=true} in isolated
 * development setups while still rejecting authenticated non-admin principals (HTTP 403), and
 * strictly mandates authenticated {@code ROLE_ADMIN} or {@code ROLE_SUPER_ADMIN} credentials when
 * running in production mode ({@code app.framework.studio.enabled=false}).
 *
 * @author NatswarChuan
 * @version 0.0.3
 * @since 2026-11-15
 */
public final class SurfaceAccessGuardrailUtil {

  private SurfaceAccessGuardrailUtil() {
    throw new UnsupportedOperationException(CommonConstant.MSG_UTILITY_CLASS);
  }

  /**
   * Enforces Studio surface enablement together with admin RBAC authorization for Dev Studio routes.
   *
   * @param properties bound framework properties (may be {@code null} in isolated tests)
   */
  public static void assertStudioAndAdminAccess(final ControllerToApiProperties properties) {
    StartupDiagnosticsUtil.assertStudioEnabled(properties);
    assertAdminOrDevModeAccess(properties, SecurityConstant.RESOURCE_ADMIN_STUDIO);
  }

  /**
   * Enforces admin role authorization on protected system surfaces according to runtime mode.
   *
   * @param properties bound framework properties (may be {@code null} in isolated unit mocks)
   * @param resourceName surface identifier recorded when denying access
   * @throws UnauthorizedBusinessException when unauthenticated in production mode
   * @throws AccessDeniedBusinessException when authenticated principal lacks admin authority
   */
  public static void assertAdminOrDevModeAccess(
      final ControllerToApiProperties properties, final String resourceName) {
    final boolean authenticated = SecurityRuntimeBridge.isAuthenticated();
    if (isDevStudioMode(properties)) {
      assertAdminIfAuthenticated(authenticated, resourceName);
      return;
    }
    if (!authenticated) {
      throw new UnauthorizedBusinessException(SecurityConstant.MSG_UNAUTHORIZED);
    }
    assertAdminAuthority(resourceName);
  }

  /**
   * Verifies admin authority when a principal is already authenticated in dev Studio mode.
   *
   * @param authenticated authentication state flag
   * @param resourceName protected Studio surface identifier
   */
  public static void assertAdminIfAuthenticated(
      final boolean authenticated, final String resourceName) {
    if (authenticated) {
      assertAdminAuthority(resourceName);
    }
  }

  /**
   * Evaluates whether Studio dev-mode exemption is active in properties or absent in unit mocks.
   *
   * @param properties bound framework properties (may be {@code null})
   * @return {@code true} when running in isolated unit mock or explicit Studio dev mode
   */
  public static boolean isDevStudioMode(final ControllerToApiProperties properties) {
    if (Objects.isNull(properties)) {
      return true;
    }
    final DevStudioProperties studio = properties.getStudio();
    if (Objects.isNull(studio)) {
      return false;
    }
    return studio.isEnabled();
  }

  /**
   * Asserts that the active security principal holds administrative authority.
   *
   * @param resourceName protected resource identifier
   * @throws AccessDeniedBusinessException when principal lacks admin privileges
   */
  public static void assertAdminAuthority(final String resourceName) {
    if (hasAdminAuthority(SecurityRuntimeBridge.getCurrentAuthorities())) {
      return;
    }
    throw new AccessDeniedBusinessException(
        resourceName, SecurityConstant.OP_ACCESS_ADMIN_SURFACE);
  }

  /**
   * Checks whether an authority list contains {@code ROLE_ADMIN} or {@code ROLE_SUPER_ADMIN}.
   *
   * @param authorities active authority names from security context
   * @return {@code true} when principal possesses administrative authority
   */
  public static boolean hasAdminAuthority(final List<String> authorities) {
    if (Objects.isNull(authorities)) {
      return false;
    }
    if (authorities.contains(RoleConstant.ROLE_ADMIN)) {
      return true;
    }
    return authorities.contains(RoleConstant.ROLE_SUPER_ADMIN);
  }
}
