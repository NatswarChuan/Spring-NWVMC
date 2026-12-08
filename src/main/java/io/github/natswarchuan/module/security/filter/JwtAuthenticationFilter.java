package io.github.natswarchuan.module.security.filter;

import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.common.constant.HttpHeaderConstant;
import io.github.natswarchuan.common.constant.LogConstant;
import io.github.natswarchuan.common.constant.SecurityConstant;
import io.github.natswarchuan.common.context.DynamicFilterChain;
import io.github.natswarchuan.common.context.DynamicHttpRequest;
import io.github.natswarchuan.common.context.DynamicHttpResponse;
import io.github.natswarchuan.core.annotation.AutoComponent;
import io.github.natswarchuan.core.bridge.DynamicServletFilterBridge;
import io.github.natswarchuan.core.bridge.SecurityRuntimeBridge;
import io.github.natswarchuan.core.bridge.handler.HttpFilterHandler;
import io.github.natswarchuan.customization.helper.SpringEcosystemCustomizerRegistryHelper;
import io.github.natswarchuan.module.security.context.TenantContextHolder;
import io.github.natswarchuan.module.security.helper.DynamicDatabaseRbacProviderHelper;
import io.github.natswarchuan.module.security.helper.JwtTokenProviderHelper;
import io.github.natswarchuan.module.security.model.EnterpriseUserPrincipal;
import io.github.natswarchuan.module.security.model.SecurityGrantedAuthority;
import io.github.natswarchuan.module.security.util.JwtTenantClaimUtil;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import lombok.extern.slf4j.Slf4j;

/**
 * Pure Java filter authenticating Bearer JWT tokens and enriching live authorities from database
 * RBAC entities and {@link
 * io.github.natswarchuan.customization.customizer.SecurityIdentityCustomizer}.
 *
 * @author NatswarChuan
 * @version 0.0.3
 * @since 2026-11-02
 */
@Slf4j
@AutoComponent
public class JwtAuthenticationFilter implements HttpFilterHandler {

  private final JwtTokenProviderHelper jwtTokenProviderHelper;
  private final DynamicDatabaseRbacProviderHelper databaseRbacProviderHelper;
  private final SpringEcosystemCustomizerRegistryHelper customizerRegistryHelper;

  /**
   * Backward-compatible constructor initializing filter with JWT token validation only.
   *
   * @param jwtTokenProviderHelper JWT token validation and parsing helper
   */
  public JwtAuthenticationFilter(final JwtTokenProviderHelper jwtTokenProviderHelper) {
    this(jwtTokenProviderHelper, null, null);
  }

  /**
   * Full constructor wiring live database RBAC authority expansion and security customizers.
   *
   * @param jwtTokenProviderHelper JWT token validation and parsing helper
   * @param databaseRbacProviderHelper dynamic database RBAC evaluator
   * @param customizerRegistryHelper security customizer registry
   */
  public JwtAuthenticationFilter(
      final JwtTokenProviderHelper jwtTokenProviderHelper,
      final DynamicDatabaseRbacProviderHelper databaseRbacProviderHelper,
      final SpringEcosystemCustomizerRegistryHelper customizerRegistryHelper) {
    this.jwtTokenProviderHelper = jwtTokenProviderHelper;
    this.databaseRbacProviderHelper = databaseRbacProviderHelper;
    this.customizerRegistryHelper = customizerRegistryHelper;
  }

  @Override
  public void doFilterInternal(
      final DynamicHttpRequest request,
      final DynamicHttpResponse response,
      final DynamicFilterChain filterChain)
      throws Exception {
    final boolean alreadyBound = TenantContextHolder.isTenantBound();
    final String previousTenant = JwtTenantClaimUtil.captureBoundTenant(alreadyBound);
    final String headerTenant = JwtTenantClaimUtil.resolveEffectiveTenantId(request);
    try {
      final String token = extractBearerToken(request);
      authenticateOrBindHeaderTenant(token, alreadyBound, headerTenant);
      filterChain.doFilter(request, response);
    } finally {
      JwtTenantClaimUtil.restorePreviousTenant(alreadyBound, previousTenant);
    }
  }

  /**
   * Authenticates the Bearer JWT (enforcing claim-level tenant binding) or falls back to binding
   * the request header tenant when unauthenticated.
   *
   * @param token Bearer token string or {@code null}
   * @param alreadyBound whether {@link TenantContextHolder} was already bound upstream
   * @param headerTenant normalized {@code X-Tenant-ID} header value or {@code null}
   */
  public void authenticateOrBindHeaderTenant(
      final String token, final boolean alreadyBound, final String headerTenant) {
    if (Objects.nonNull(token)) {
      authenticateUserWithTokenAndTenant(token, alreadyBound, headerTenant);
      return;
    }
    JwtTenantClaimUtil.bindTenantIfMissing(alreadyBound, headerTenant);
  }

  /**
   * Universal adapter method compatible with native servlet requests (jakarta or javax).
   *
   * @param request raw servlet request
   * @param response raw servlet response
   * @param filterChain raw filter chain
   * @throws Exception on filter error
   */
  public void doFilterInternal(
      final Object request, final Object response, final Object filterChain) throws Exception {
    final DynamicHttpRequest req = DynamicServletFilterBridge.wrapRequest(request);
    final DynamicHttpResponse resp = DynamicServletFilterBridge.wrapResponse(response);
    final DynamicFilterChain chain = DynamicServletFilterBridge.wrapChain(filterChain);
    doFilterInternal(req, resp, chain);
  }

  /**
   * Extracts Bearer token string from framework HTTP request.
   *
   * @param request framework HTTP request
   * @return extracted token string or null
   */
  public String extractBearerToken(final DynamicHttpRequest request) {
    if (Objects.isNull(request)) {
      return null;
    }
    final String authHeader = request.getHeader(HttpHeaderConstant.HEADER_AUTHORIZATION);
    if (Objects.isNull(authHeader)) {
      return null;
    }
    if (!authHeader.startsWith(SecurityConstant.TOKEN_PREFIX_BEARER)) {
      return null;
    }
    return authHeader.substring(SecurityConstant.TOKEN_PREFIX_BEARER.length()).trim();
  }

  /**
   * Extracts Bearer token string from raw servlet request.
   *
   * @param request raw servlet request
   * @return token string or null
   */
  public String extractBearerToken(final Object request) {
    if (Objects.isNull(request)) {
      return null;
    }
    return extractBearerToken(DynamicServletFilterBridge.wrapRequest(request));
  }

  /**
   * Authenticates caller with token, merges DB RBAC authorities, and populates security context.
   *
   * @param token JWT token string
   */
  public void authenticateUserWithToken(final String token) {
    authenticateUserWithTokenAndTenant(token, TenantContextHolder.isTenantBound(), null);
  }

  /**
   * Authenticates caller with token, enforces signed {@code tenantId} claim alignment before DB
   * RBAC resolution, and populates security context.
   *
   * @param token JWT token string
   * @param alreadyBound whether upstream tenant context was already set
   * @param headerTenant optional {@code X-Tenant-ID} request header value
   */
  public void authenticateUserWithTokenAndTenant(
      final String token, final boolean alreadyBound, final String headerTenant) {
    final EnterpriseUserPrincipal principal = resolveValidPrincipal(token);
    if (Objects.isNull(principal)) {
      log.warn(CommonConstant.STR_INVALID_OR_EXPIRED_JWT_TOKEN_DETECTE);
      JwtTenantClaimUtil.bindTenantIfMissing(alreadyBound, headerTenant);
      return;
    }
    JwtTenantClaimUtil.assertTenantClaimPresentIfRequired(
        principal, jwtTokenProviderHelper.getFrameworkProperties());
    JwtTenantClaimUtil.enforceAndBindTenantClaim(principal, alreadyBound, headerTenant);
    final EnterpriseUserPrincipal enriched = enrichPrincipalAuthorities(principal);
    SecurityRuntimeBridge.setAuthentication(enriched, null, enriched.getAuthorities());
    log.info(
        LogConstant.START_METHOD_WITH_PARAM,
        LogConstant.OP_AUTHENTICATE_JWT,
        enriched.getUsername());
  }

  /**
   * Enriches principal authorities with live database RBAC roles/permissions and customizer hooks.
   *
   * @param basePrincipal validated JWT principal
   * @return enriched principal retaining JWT claims plus dynamic authorities
   */
  public EnterpriseUserPrincipal enrichPrincipalAuthorities(
      final EnterpriseUserPrincipal basePrincipal) {
    if (isAuthorityEnrichmentDisabled()) {
      return basePrincipal;
    }
    final Set<String> merged = JwtTenantClaimUtil.collectExistingAuthorities(basePrincipal);
    if (Objects.nonNull(this.databaseRbacProviderHelper)) {
      merged.addAll(
          this.databaseRbacProviderHelper.resolveAuthoritiesForSubject(
              basePrincipal.getUsername(), TenantContextHolder.getTenantId()));
    }
    final Set<String> finalAuthorities = applyCustomizerAugmentation(basePrincipal, merged);
    final List<SecurityGrantedAuthority> grantedList = new ArrayList<>(finalAuthorities.size());
    for (final String auth : finalAuthorities) {
      grantedList.add(new SecurityGrantedAuthority(auth));
    }
    return basePrincipal.toBuilder()
        .roles(Collections.unmodifiableSet(finalAuthorities))
        .authorities(Collections.unmodifiableList(grantedList))
        .build();
  }

  /**
   * Returns {@code true} when neither DB RBAC nor security customizer enrichment is active.
   *
   * @return {@code true} if enrichment can be skipped
   */
  public boolean isAuthorityEnrichmentDisabled() {
    if (Objects.nonNull(this.databaseRbacProviderHelper)) {
      return false;
    }
    return Objects.isNull(this.customizerRegistryHelper);
  }

  /**
   * Runs authority augmentation hooks across registered customizers when available.
   *
   * @param basePrincipal decoded principal
   * @param merged accumulated JWT + DB RBAC authorities
   * @return final unmodifiable authority set
   */
  public Set<String> applyCustomizerAugmentation(
      final EnterpriseUserPrincipal basePrincipal, final Set<String> merged) {
    if (Objects.isNull(this.customizerRegistryHelper)) {
      return Collections.unmodifiableSet(merged);
    }
    return this.customizerRegistryHelper.augmentSubjectAuthorities(
        basePrincipal.getUsername(), merged);
  }

  /**
   * Resolves a validated {@link EnterpriseUserPrincipal} from the JWT token via single-pass
   * signature and expiration parsing, or returns {@code null}.
   *
   * @param token JWT token string
   * @return resolved principal or {@code null}
   */
  public EnterpriseUserPrincipal resolveValidPrincipal(final String token) {
    return jwtTokenProviderHelper.extractPrincipalIfValid(token);
  }
}
