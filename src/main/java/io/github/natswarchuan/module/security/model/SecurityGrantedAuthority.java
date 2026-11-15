package io.github.natswarchuan.module.security.model;


import io.github.natswarchuan.common.constant.CommonConstant;
import java.io.Serializable;
import java.util.Objects;

/**
 * Pure Java granted authority representation replacing {@code GrantedAuthority}.
 *
 * @author NatswarChuan
 * @version 0.0.1
 * @since 2026-11-07
 */
public class SecurityGrantedAuthority implements Serializable {
private final String authority;

  /**
   * Initializes authority with role string.
   *
   * @param authority authority string (e.g. ROLE_USER)
   */
  public SecurityGrantedAuthority(final String authority) {
    this.authority = Objects.requireNonNull(authority, CommonConstant.STR_AUTHORITY_CANNOT_BE_NULL);
  }

  /**
   * Gets the authority name string.
   *
   * @return authority name
   */
  public String getAuthority() {
    return this.authority;
  }

  @Override
  public boolean equals(final Object other) {
    if (this == other) {
      return true;
    }
    if (Objects.isNull(other)) {
      return false;
    }
    if (getClass() != other.getClass()) {
      return false;
    }
    final SecurityGrantedAuthority that = (SecurityGrantedAuthority) other;
    return Objects.equals(this.authority, that.authority);
  }

  @Override
  public int hashCode() {
    return Objects.hashCode(this.authority);
  }

  @Override
  public String toString() {
    return this.authority;
  }
}
