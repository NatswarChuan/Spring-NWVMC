package io.github.natswarchuan.module.security.dto;

import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Set;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

/**
 * Immutable cached snapshot of database-driven RBAC roles, permissions, subject bindings, and
 * policy rules.
 *
 * @author NatswarChuan
 * @version 0.0.3
 * @since 2026-11-15
 */
@Getter
@Builder(toBuilder = true)
@NoArgsConstructor
@AllArgsConstructor
public class DatabaseRbacSnapshotDto {

  private long loadedAtEpochMillis;
  private long ttlSeconds;

  @Builder.Default private Map<String, Set<String>> roleToPermissions = Collections.emptyMap();

  @Builder.Default
  private Map<String, List<DatabaseUserRoleAssignmentDto>> subjectAssignments =
      Collections.emptyMap();

  @Builder.Default private List<DatabasePermissionDefinitionDto> permissions = Collections.emptyList();
  @Builder.Default private List<DatabasePolicyRuleDto> policies = Collections.emptyList();
  @Builder.Default private Set<Class<?>> trackedClasses = Collections.emptySet();
}
