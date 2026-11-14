package io.github.natswarchuan.module.security.model;

import io.github.natswarchuan.common.constant.CommonConstant;
import java.io.Serializable;
import java.security.Principal;
import java.util.Collection;
import java.util.Collections;
import java.util.Objects;
import java.util.Set;
import lombok.Builder;
import lombok.Getter;
import lombok.ToString;

/**
 * Pure Java enterprise user principal model implementing {@link Principal} and {@link Serializable}.
 *
 * <p>Exposes complete standard UserDetails API contracts without compile-time Spring Security dependencies.
 *
 * @author NatswarChuan
 * @version 0.0.1
 * @since 2026-11-06
 */
@Getter
@Builder
@ToString
public class EnterpriseUserPrincipal implements Principal, Serializable {

  private static final long serialVersionUID = 1L;

  private final String userId;
  private final String username;
  private final Set<String> roles;
  private final Collection<?> authorities;

  @Override
  public String getName() {
    return this.username;
  }

  /**
   * Gets granted authorities collection.
   *
   * @return collection of authorities
   */
  public Collection<?> getAuthorities() {
    if (Objects.isNull(this.authorities)) {
      return Collections.emptyList();
    }
    return this.authorities;
  }

  /**
   * Gets user password credential placeholder.
   *
   * @return empty string
   */
  public String getPassword() {
    return CommonConstant.EMPTY_STRING;
  }

  /**
   * Gets username.
   *
   * @return username
   */
  public String getUsername() {
    return this.username;
  }

  /**
   * Checks if account has not expired.
   *
   * @return true
   */
  public boolean isAccountNonExpired() {
    return true;
  }

  /**
   * Checks if account is not locked.
   *
   * @return true
   */
  public boolean isAccountNonLocked() {
    return true;
  }

  /**
   * Checks if credentials have not expired.
   *
   * @return true
   */
  public boolean isCredentialsNonExpired() {
    return true;
  }

  /**
   * Checks if user account is enabled.
   *
   * @return true
   */
  public boolean isEnabled() {
    return true;
  }
}
