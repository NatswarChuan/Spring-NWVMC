package io.github.natswarchuan.module.security.util;

import io.github.natswarchuan.core.annotation.RoleCode;
import io.github.natswarchuan.core.annotation.SecurityRoleEntity;

/**
 * Invalid DB RBAC test fixture declaring duplicate {@link RoleCode} markers on two distinct fields.
 *
 * @author NatswarChuan
 * @version 0.0.3
 * @since 2026-11-24
 */
@SecurityRoleEntity
public class InvalidDuplicateRoleCodeEntity {

  @RoleCode private String primaryCode;

  @RoleCode private String secondaryCode;

  /**
   * Returns primary role code.
   *
   * @return primary code
   */
  public String getPrimaryCode() {
    return primaryCode;
  }

  /**
   * Returns secondary role code.
   *
   * @return secondary code
   */
  public String getSecondaryCode() {
    return secondaryCode;
  }
}
