package io.github.natswarchuan.module.security.helper;

import io.github.natswarchuan.common.constant.TestSecurityRbacConstant;
import io.github.natswarchuan.core.annotation.EntitySecurity;
import io.github.natswarchuan.core.annotation.FieldSecurity;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * Sample entity fixture protected by permission-based {@link EntitySecurity} and role-based {@link
 * FieldSecurity} paired with database {@code @PermissionFieldMask} rules.
 *
 * @author NatswarChuan
 * @version 0.0.3
 * @since 2026-11-15
 */
@EntitySecurity(
    readRoles = {TestSecurityRbacConstant.ROLE_USER},
    permissions = {TestSecurityRbacConstant.PERM_DOC_EXPORT})
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SampleDbProtectedEntity {

  private String title;

  @FieldSecurity(viewRoles = {TestSecurityRbacConstant.ROLE_AUDITOR})
  private String ssn;
}
