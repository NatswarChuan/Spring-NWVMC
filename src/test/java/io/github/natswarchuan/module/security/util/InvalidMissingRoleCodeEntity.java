package io.github.natswarchuan.module.security.util;

import io.github.natswarchuan.core.annotation.RoleName;
import io.github.natswarchuan.core.annotation.SecurityRoleEntity;
import lombok.Getter;
import lombok.Setter;

/**
 * Invalid RBAC role fixture missing {@code @RoleCode} to verify Fail-Fast diagnostics.
 *
 * @author NatswarChuan
 * @version 0.0.3
 * @since 2026-11-15
 */
@SecurityRoleEntity
@Getter
@Setter
public class InvalidMissingRoleCodeEntity {

  @RoleName private String name;
}
