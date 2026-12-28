package io.github.natswarchuan.module.security.util;

import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.module.security.dto.DatabasePermissionDefinitionDto;
import io.github.natswarchuan.module.security.dto.DatabasePolicyRuleDto;
import io.github.natswarchuan.module.security.dto.DatabaseRbacEntityDescriptorDto;
import io.github.natswarchuan.module.security.dto.DatabaseRbacSnapshotDto;
import io.github.natswarchuan.module.security.dto.DatabaseUserRoleAssignmentDto;
import io.github.natswarchuan.module.security.helper.DatabaseRbacRowMapperHelper;
import jakarta.persistence.EntityManager;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Pure stateless builder querying database RBAC tables through {@link DatabaseRbacRowMapperHelper}
 * and packaging immutable {@link DatabaseRbacSnapshotDto} instances.
 *
 * @author NatswarChuan
 * @version 0.1.5
 * @since 2026-12-22
 */
public final class DatabaseRbacSnapshotBuilderUtil {

  private DatabaseRbacSnapshotBuilderUtil() {
    throw new UnsupportedOperationException(CommonConstant.MSG_UTILITY_CLASS);
  }

  /** Queries RBAC permission, role, assignment, and policy tables into one immutable snapshot. */
  public static DatabaseRbacSnapshotDto queryAndBuildSnapshot(
      final EntityManager entityManager,
      final DatabaseRbacRowMapperHelper rowMapperHelper,
      final DatabaseRbacEntityDescriptorDto descriptor) {
    final Map<String, Set<String>> rolePerms =
        rowMapperHelper.queryRolePermissions(entityManager, descriptor);
    final List<DatabasePermissionDefinitionDto> perms =
        rowMapperHelper.queryPermissions(entityManager, descriptor);
    final Map<String, List<DatabaseUserRoleAssignmentDto>> assignments =
        rowMapperHelper.queryUserRoleAssignments(entityManager, descriptor);
    final List<DatabasePolicyRuleDto> policies =
        rowMapperHelper.queryPolicyRules(entityManager, descriptor);
    return DatabaseRbacSnapshotDto.builder()
        .loadedAtEpochMillis(System.currentTimeMillis())
        .roleToPermissions(Collections.unmodifiableMap(rolePerms))
        .permissions(Collections.unmodifiableList(perms))
        .subjectAssignments(Collections.unmodifiableMap(assignments))
        .policies(Collections.unmodifiableList(policies))
        .trackedClasses(descriptor.getTrackedClasses())
        .build();
  }
}
