package io.github.natswarchuan.module.security.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

/**
 * Subject-to-role assignment descriptor loaded from a {@code @SecurityUserRoleEntity} row.
 *
 * @author NatswarChuan
 * @version 0.0.3
 * @since 2026-11-15
 */
@Getter
@Builder(toBuilder = true)
@NoArgsConstructor
@AllArgsConstructor
public class DatabaseUserRoleAssignmentDto {

  private String subject;
  private String roleCode;
  private String tenantId;
}
