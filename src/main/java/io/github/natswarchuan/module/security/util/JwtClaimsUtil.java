package io.github.natswarchuan.module.security.util;

import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.common.constant.SecurityConstant;
import io.github.natswarchuan.module.security.model.SecurityGrantedAuthority;
import io.jsonwebtoken.JwtBuilder;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;

/**
 * Pure Java stateless utility handling JWT claim packing and authority extraction for {@link
 * io.github.natswarchuan.module.security.helper.JwtTokenProviderHelper}.
 *
 * @author NatswarChuan
 * @version 0.1.1
 * @since 2026-12-03
 */
public final class JwtClaimsUtil {

  private JwtClaimsUtil() {
    throw new UnsupportedOperationException(CommonConstant.MSG_UTILITY_CLASS);
  }

  /**
   * Copies assigned role strings into an ordered claim list safely when roles are non-null.
   *
   * @param roles caller role set
   * @return non-null role claim list
   */
  public static List<String> buildRoleList(final Set<String> roles) {
    final List<String> roleList = new ArrayList<>();
    if (Objects.nonNull(roles)) {
      roleList.addAll(roles);
    }
    return roleList;
  }

  /**
   * Embeds the authoritative tenant identifier claim into the JWT builder when non-blank.
   *
   * @param builder active JJWT builder
   * @param tenantId optional tenant identifier
   */
  public static void appendTenantClaimIfPresent(final JwtBuilder builder, final String tenantId) {
    if (Objects.isNull(tenantId)) {
      return;
    }
    final String trimmedTenant = tenantId.trim();
    if (trimmedTenant.isEmpty()) {
      return;
    }
    builder.claim(SecurityConstant.CLAIM_TENANT_ID, trimmedTenant);
  }

  /**
   * Safely extracts assigned role strings from raw JWT claim values without nested conditionals.
   *
   * @param rawRoles raw claim value
   * @return non-null set of role strings
   */
  public static Set<String> extractRolesFromClaim(final Object rawRoles) {
    if (!(rawRoles instanceof Collection<?> rawCollection)) {
      return Collections.emptySet();
    }
    final Set<String> roles = new HashSet<>();
    for (final Object roleItem : rawCollection) {
      if (Objects.nonNull(roleItem)) {
        roles.add(String.valueOf(roleItem));
      }
    }
    return roles;
  }

  /**
   * Converts assigned role strings to {@link SecurityGrantedAuthority} instances safely.
   *
   * @param roles collection of role identifiers
   * @return non-null authority list
   */
  public static Collection<SecurityGrantedAuthority> extractAuthorities(
      final Collection<String> roles) {
    if (Objects.isNull(roles)) {
      return Collections.emptyList();
    }
    final List<SecurityGrantedAuthority> authorities = new ArrayList<>();
    for (final String role : roles) {
      if (Objects.nonNull(role)) {
        authorities.add(new SecurityGrantedAuthority(role));
      }
    }
    return authorities;
  }
}
