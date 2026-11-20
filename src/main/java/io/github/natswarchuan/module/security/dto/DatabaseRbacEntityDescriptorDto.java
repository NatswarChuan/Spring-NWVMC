package io.github.natswarchuan.module.security.dto;

import java.util.Collections;
import java.util.List;
import java.util.Set;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

/**
 * Compiled metadata descriptor capturing consumer entities annotated for database-driven RBAC.
 *
 * @author NatswarChuan
 * @version 0.0.3
 * @since 2026-11-15
 */
@Getter
@Builder(toBuilder = true)
@NoArgsConstructor
@AllArgsConstructor
public class DatabaseRbacEntityDescriptorDto {

  private Class<?> roleEntityClass;
  private String roleCodeProperty;
  private String roleNameProperty;
  private String rolePermissionsProperty;

  private Class<?> permissionEntityClass;
  private String permissionCodeProperty;
  private String permissionResourceProperty;
  private String permissionActionProperty;
  private String permissionFieldMaskProperty;

  private Class<?> userRoleEntityClass;
  private String userRoleSubjectProperty;
  private String userRoleCodeProperty;
  private String userRoleTenantProperty;
  private boolean userRoleEnabled;

  @Builder.Default private List<DatabaseRbacPolicyEntityMetaDto> policyEntities = Collections.emptyList();
  @Builder.Default private Set<Class<?>> trackedClasses = Collections.emptySet();
}
