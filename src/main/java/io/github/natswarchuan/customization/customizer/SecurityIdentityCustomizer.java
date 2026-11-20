package io.github.natswarchuan.customization.customizer;

import io.github.natswarchuan.customization.dto.SecurityAuthorizationRequestDto;
import io.github.natswarchuan.customization.dto.SecurityCustomizerContextDto;
import java.util.Set;

/**
 * Pure Java SPI Customizer for Group 3: Security &amp; Identity.
 *
 * <p>Provides Spring Security {@code HttpSecurity} filter-chain customization hooks, custom subject
 * authority enrichment (compatible with custom {@code UserDetailsService}, OAuth2/OIDC claims,
 * LDAP), and programmatic entity authorization voter overrides.
 *
 * @author NatswarChuan
 * @version 0.0.3
 * @since 2026-11-07
 */
public interface SecurityIdentityCustomizer {

  /**
   * Customizes the host Spring Security {@code HttpSecurity} builder prior to {@code build()}.
   *
   * @param http host {@code HttpSecurity} builder instance
   * @throws Exception if customization fails
   */
  default void customizeSecurityFilterChain(final Object http) throws Exception {
    // Default no-op
  }

  /**
   * Customizes security and identity configuration telemetry context.
   *
   * @param contextDto security customization context DTO
   */
  default void customizeSecurityIdentityContext(final SecurityCustomizerContextDto contextDto) {
    // Default no-op
  }

  /**
   * Augments or overrides resolved subject authorities after JWT and database RBAC resolution.
   *
   * @param subject authenticated principal username
   * @param currentAuthorities merged roles and permissions prior to augmentation
   * @return resulting authority set (defaults to {@code currentAuthorities})
   */
  default Set<String> augmentSubjectAuthorities(
      final String subject, final Set<String> currentAuthorities) {
    return currentAuthorities;
  }

  /**
   * Participates in entity authorization like a Spring Security {@code AccessDecisionVoter} or
   * {@code PermissionEvaluator}.
   *
   * @param requestDto entity, method, principal, tenant, and caller authorities context
   * @return {@code Boolean.TRUE} to grant, {@code Boolean.FALSE} to deny, or {@code null} to
   *     abstain and fall back to {@code @EntitySecurity} / database RBAC rules
   */
  default Boolean evaluateCustomAuthorization(final SecurityAuthorizationRequestDto requestDto) {
    return null;
  }
}
