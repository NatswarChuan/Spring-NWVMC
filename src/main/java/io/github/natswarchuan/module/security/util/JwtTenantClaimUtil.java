package io.github.natswarchuan.module.security.util;

import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.common.constant.RoleConstant;
import io.github.natswarchuan.common.constant.SecurityConstant;
import io.github.natswarchuan.common.context.DynamicHttpRequest;
import io.github.natswarchuan.config.properties.ControllerToApiProperties;
import io.github.natswarchuan.config.properties.SecurityPolicyProperties;
import io.github.natswarchuan.core.bridge.SecurityRuntimeBridge;
import io.github.natswarchuan.exception.AccessDeniedBusinessException;
import io.github.natswarchuan.module.security.constant.TenantConstant;
import io.github.natswarchuan.module.security.context.TenantContextHolder;
import io.github.natswarchuan.module.security.model.EnterpriseUserPrincipal;
import java.util.LinkedHashSet;
import java.util.Objects;
import java.util.Set;

/**
 * Pure Java stateless utility enforcing JWT {@code tenantId} claim consistency, {@code
 * X-Tenant-ID} header resolution, {@link TenantContextHolder} lifecycle restoration, and authority
 * extraction for {@link io.github.natswarchuan.module.security.filter.JwtAuthenticationFilter}.
 *
 * @author NatswarChuan
 * @version 0.1.1
 * @since 2026-12-03
 */
public final class JwtTenantClaimUtil {

  private JwtTenantClaimUtil() {
    throw new UnsupportedOperationException(CommonConstant.MSG_UTILITY_CLASS);
  }

  /**
   * Captures the currently bound tenant identifier when inherited from an upstream filter.
   *
   * @param alreadyBound whether {@link TenantContextHolder} was bound prior to this filter
   * @return bound tenant ID or {@code null}
   */
  public static String captureBoundTenant(final boolean alreadyBound) {
    if (!alreadyBound) {
      return null;
    }
    return TenantContextHolder.getTenantId();
  }

  /**
   * Restores the previous {@link TenantContextHolder} state or clears it if unbound upstream.
   *
   * @param alreadyBound whether a tenant was bound before this filter executed
   * @param previousTenant previously bound tenant identifier
   */
  public static void restorePreviousTenant(
      final boolean alreadyBound, final String previousTenant) {
    if (!alreadyBound) {
      TenantContextHolder.clear();
      return;
    }
    if (Objects.isNull(previousTenant)) {
      TenantContextHolder.clear();
      return;
    }
    TenantContextHolder.setTenantId(previousTenant);
  }

  /**
   * Resolves active tenant ID from {@code X-Tenant-ID} request header or prior context.
   *
   * @param request current HTTP request adapter
   * @return normalized tenant identifier or {@code null}
   */
  public static String resolveEffectiveTenantId(final DynamicHttpRequest request) {
    final String headerTenant = resolveRequestHeaderTenant(request);
    if (Objects.nonNull(headerTenant)) {
      return headerTenant;
    }
    if (TenantContextHolder.isTenantBound()) {
      return TenantContextHolder.getTenantId();
    }
    return null;
  }

  /**
   * Extracts and normalizes {@code X-Tenant-ID} from request headers cleanly with flat guards.
   *
   * @param request HTTP request adapter
   * @return trimmed non-blank tenant ID or {@code null}
   */
  public static String resolveRequestHeaderTenant(final DynamicHttpRequest request) {
    if (Objects.isNull(request)) {
      return null;
    }
    final String header = normalizeNonBlank(request.getHeader(TenantConstant.HEADER_TENANT_ID));
    if (Objects.isNull(header)) {
      return null;
    }
    return TenantIdentifierValidatorUtil.assertValidTenantId(header);
  }

  /**
   * Trims a candidate text value and returns {@code null} when null or blank.
   *
   * @param candidate input string
   * @return trimmed non-blank string or {@code null}
   */
  public static String normalizeNonBlank(final String candidate) {
    if (Objects.isNull(candidate)) {
      return null;
    }
    final String trimmed = candidate.trim();
    if (trimmed.isEmpty()) {
      return null;
    }
    return trimmed;
  }

  /**
   * Binds effective tenant into {@link TenantContextHolder} only when unbound upstream.
   *
   * @param alreadyBound whether tenant context was bound upstream
   * @param effectiveTenant candidate tenant identifier
   * @return {@code true} when bound during this call
   */
  public static boolean bindTenantIfMissing(
      final boolean alreadyBound, final String effectiveTenant) {
    if (alreadyBound) {
      return false;
    }
    if (Objects.isNull(effectiveTenant)) {
      return false;
    }
    TenantContextHolder.setTenantId(effectiveTenant);
    return true;
  }

  /**
   * Enforces consistency between signed JWT {@code tenantId} claim and incoming {@code X-Tenant-ID}
   * headers, binding the authoritative tenant into {@link TenantContextHolder} prior to DB-RBAC.
   *
   * @param principal decoded JWT principal
   * @param alreadyBound whether upstream tenant context was already bound
   * @param headerTenant normalized {@code X-Tenant-ID} header value or {@code null}
   */
  public static void enforceAndBindTenantClaim(
      final EnterpriseUserPrincipal principal,
      final boolean alreadyBound,
      final String headerTenant) {
    final String jwtTenant = normalizeNonBlank(principal.getTenantId());
    if (Objects.isNull(jwtTenant)) {
      bindTenantIfMissing(alreadyBound, headerTenant);
      return;
    }
    TenantIdentifierValidatorUtil.assertValidTenantId(jwtTenant);
    if (Objects.nonNull(headerTenant)) {
      TenantIdentifierValidatorUtil.assertValidTenantId(headerTenant);
    }
    if (hasSuperAdminRole(principal)) {
      bindSuperAdminTenant(jwtTenant, headerTenant);
      return;
    }
    assertHeaderMatchesJwtTenant(jwtTenant, headerTenant);
    TenantContextHolder.setTenantId(jwtTenant);
  }

  /** Overload reading {@code require-jwt-tenant-claim} from bound framework properties. */
  public static void assertTenantClaimPresentIfRequired(
      final EnterpriseUserPrincipal principal, final ControllerToApiProperties properties) {
    if (Objects.isNull(properties)) {
      return;
    }
    final SecurityPolicyProperties sec = properties.getSecurity();
    if (Objects.isNull(sec)) {
      return;
    }
    assertTenantClaimPresentIfRequired(principal, sec.isRequireJwtTenantClaim());
  }

  /**
   * Rejects authenticated non-super-admin principals lacking a signed {@code tenantId} claim when
   * {@code app.framework.security.require-jwt-tenant-claim=true}.
   *
   * @param principal decoded JWT principal
   * @param requireJwtTenantClaim configuration enforcement toggle
   */
  public static void assertTenantClaimPresentIfRequired(
      final EnterpriseUserPrincipal principal, final boolean requireJwtTenantClaim) {
    if (!requireJwtTenantClaim) {
      return;
    }
    if (Objects.isNull(principal)) {
      return;
    }
    if (hasSuperAdminRole(principal)) {
      return;
    }
    if (Objects.nonNull(normalizeNonBlank(principal.getTenantId()))) {
      return;
    }
    throw new AccessDeniedBusinessException(
        SecurityConstant.ERR_MISSING_TENANT_CLAIM,
        SecurityConstant.MSG_MISSING_TENANT_CLAIM,
        SecurityConstant.ERR_MISSING_TENANT_CLAIM);
  }

  /**
   * Rejects mismatched {@code X-Tenant-ID} header values when a signed JWT carries an authoritative
   * tenant claim for non-super-admin callers.
   *
   * @param jwtTenant authoritative tenant claim from signed JWT
   * @param headerTenant incoming {@code X-Tenant-ID} header value or {@code null}
   */
  public static void assertHeaderMatchesJwtTenant(
      final String jwtTenant, final String headerTenant) {
    if (Objects.isNull(headerTenant)) {
      return;
    }
    if (Objects.equals(jwtTenant, headerTenant)) {
      return;
    }
    throw new AccessDeniedBusinessException(
        SecurityConstant.ERR_TENANT_CLAIM_MISMATCH,
        SecurityConstant.MSG_TENANT_CLAIM_MISMATCH,
        SecurityConstant.ERR_TENANT_CLAIM_MISMATCH);
  }

  /**
   * Binds target tenant override for {@code ROLE_SUPER_ADMIN} callers, falling back to JWT tenant.
   *
   * @param jwtTenant tenant claim inside JWT
   * @param headerTenant requested tenant override header
   */
  public static void bindSuperAdminTenant(final String jwtTenant, final String headerTenant) {
    if (Objects.nonNull(headerTenant)) {
      TenantContextHolder.setTenantId(headerTenant);
      return;
    }
    TenantContextHolder.setTenantId(jwtTenant);
  }

  /**
   * Returns {@code true} when decoded principal holds {@code ROLE_SUPER_ADMIN}.
   *
   * @param principal decoded JWT principal
   * @return {@code true} if super-admin role is present
   */
  public static boolean hasSuperAdminRole(final EnterpriseUserPrincipal principal) {
    if (Objects.isNull(principal.getRoles())) {
      return false;
    }
    return principal.getRoles().contains(RoleConstant.ROLE_SUPER_ADMIN);
  }

  /**
   * Collects existing roles and granted authority strings from the decoded JWT principal.
   *
   * @param basePrincipal decoded JWT principal
   * @return mutable set of authority tokens
   */
  public static Set<String> collectExistingAuthorities(
      final EnterpriseUserPrincipal basePrincipal) {
    final Set<String> collected = new LinkedHashSet<>();
    if (Objects.nonNull(basePrincipal.getRoles())) {
      collected.addAll(basePrincipal.getRoles());
    }
    for (final Object authority : basePrincipal.getAuthorities()) {
      final String text = SecurityRuntimeBridge.extractAuthorityString(authority);
      if (Objects.nonNull(text)) {
        collected.add(text);
      }
    }
    return collected;
  }
}
