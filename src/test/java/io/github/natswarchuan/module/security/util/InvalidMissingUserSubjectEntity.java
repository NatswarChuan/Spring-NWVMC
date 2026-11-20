package io.github.natswarchuan.module.security.util;

import io.github.natswarchuan.core.annotation.SecurityUserRoleEntity;
import io.github.natswarchuan.core.annotation.UserRoleCode;
import lombok.Getter;
import lombok.Setter;

/**
 * Invalid RBAC user-role fixture missing {@code @UserRoleSubject} to verify Fail-Fast diagnostics.
 *
 * @author NatswarChuan
 * @version 0.0.3
 * @since 2026-11-15
 */
@SecurityUserRoleEntity
@Getter
@Setter
public class InvalidMissingUserSubjectEntity {

  @UserRoleCode private String roleCode;
}
