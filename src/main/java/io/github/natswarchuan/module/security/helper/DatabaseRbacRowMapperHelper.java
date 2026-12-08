package io.github.natswarchuan.module.security.helper;

import io.github.natswarchuan.common.entity.BaseAuditEntity;
import io.github.natswarchuan.core.annotation.AutoComponent;
import io.github.natswarchuan.module.security.constant.DatabaseRbacConstant;
import io.github.natswarchuan.module.security.dto.DatabasePermissionDefinitionDto;
import io.github.natswarchuan.module.security.dto.DatabasePolicyRuleDto;
import io.github.natswarchuan.module.security.dto.DatabaseRbacEntityDescriptorDto;
import io.github.natswarchuan.module.security.dto.DatabaseRbacPolicyEntityMetaDto;
import io.github.natswarchuan.module.security.dto.DatabaseUserRoleAssignmentDto;
import io.github.natswarchuan.module.security.util.DatabaseRbacPropertyUtil;
import jakarta.persistence.EntityManager;
import jakarta.persistence.Query;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

/**
 * Helper executing metamodel-verified JPQL reads and mapping database RBAC entity rows into
 * compiled immutable role, permission, subject assignment, and policy DTOs.
 *
 * @author NatswarChuan
 * @version 0.0.3
 * @since 2026-11-15
 */
@AutoComponent
public final class DatabaseRbacRowMapperHelper {

  /**
   * Queries role-to-permission mappings from {@code @SecurityRoleEntity}.
   *
   * @param entityManager container EntityManager
   * @param descriptor compiled DB RBAC descriptor
   * @return map keyed by uppercase role code
   */
  public Map<String, Set<String>> queryRolePermissions(
      final EntityManager entityManager, final DatabaseRbacEntityDescriptorDto descriptor) {
    if (Objects.isNull(descriptor.getRoleEntityClass())) {
      return Collections.emptyMap();
    }
    final Map<String, Set<String>> roleMap = new HashMap<>();
    for (final Object row : executeEntitySelect(entityManager, descriptor.getRoleEntityClass())) {
      appendRolePermissionRow(row, descriptor, roleMap);
    }
    return roleMap;
  }

  /**
   * Queries permission definitions from {@code @SecurityPermissionEntity}.
   *
   * @param entityManager container EntityManager
   * @param descriptor compiled DB RBAC descriptor
   * @return list of compiled permission definitions
   */
  public List<DatabasePermissionDefinitionDto> queryPermissions(
      final EntityManager entityManager, final DatabaseRbacEntityDescriptorDto descriptor) {
    if (Objects.isNull(descriptor.getPermissionEntityClass())) {
      return Collections.emptyList();
    }
    final List<DatabasePermissionDefinitionDto> result = new ArrayList<>();
    for (final Object row :
        executeEntitySelect(entityManager, descriptor.getPermissionEntityClass())) {
      appendPermissionRow(row, descriptor, result);
    }
    return result;
  }

  /**
   * Queries subject-to-role assignments from {@code @SecurityUserRoleEntity}.
   *
   * @param entityManager container EntityManager
   * @param descriptor compiled DB RBAC descriptor
   * @return assignment lists keyed by lowercase subject
   */
  public Map<String, List<DatabaseUserRoleAssignmentDto>> queryUserRoleAssignments(
      final EntityManager entityManager, final DatabaseRbacEntityDescriptorDto descriptor) {
    if (Objects.isNull(descriptor.getUserRoleEntityClass())) {
      return Collections.emptyMap();
    }
    if (!descriptor.isUserRoleEnabled()) {
      return Collections.emptyMap();
    }
    final Map<String, List<DatabaseUserRoleAssignmentDto>> bySubject = new HashMap<>();
    for (final Object row :
        executeEntitySelect(entityManager, descriptor.getUserRoleEntityClass())) {
      appendUserRoleRow(row, descriptor, bySubject);
    }
    return bySubject;
  }

  /**
   * Queries policy rules from all {@code @SecurityPolicyEntity} tables sorted by priority.
   *
   * @param entityManager container EntityManager
   * @param descriptor compiled DB RBAC descriptor
   * @return priority-sorted policy rules
   */
  public List<DatabasePolicyRuleDto> queryPolicyRules(
      final EntityManager entityManager, final DatabaseRbacEntityDescriptorDto descriptor) {
    if (descriptor.getPolicyEntities().isEmpty()) {
      return Collections.emptyList();
    }
    final List<DatabasePolicyRuleDto> collected = new ArrayList<>();
    for (final DatabaseRbacPolicyEntityMetaDto meta : descriptor.getPolicyEntities()) {
      for (final Object row : executeEntitySelect(entityManager, meta.getPolicyEntityClass())) {
        collected.add(buildPolicyRuleFromRow(row, meta));
      }
    }
    collected.sort(Comparator.comparingInt(DatabasePolicyRuleDto::getPriority));
    return collected;
  }

  /**
   * Executes a JPQL select across active records of a verified metamodel entity, filtering out
   * soft-deleted rows when {@link BaseAuditEntity} is inherited.
   *
   * @param entityManager container EntityManager
   * @param entityClass verified JPA entity class
   * @return active query result rows
   */
  public List<?> executeEntitySelect(
      final EntityManager entityManager, final Class<?> entityClass) {
    final StringBuilder jpqlBuilder =
        new StringBuilder(DatabaseRbacConstant.JPQL_SELECT_PREFIX)
            .append(entityClass.getSimpleName())
            .append(DatabaseRbacConstant.JPQL_SELECT_SUFFIX);
    if (BaseAuditEntity.class.isAssignableFrom(entityClass)) {
      jpqlBuilder.append(DatabaseRbacConstant.JPQL_SOFT_DELETE_FILTER);
    }
    final Query query = entityManager.createQuery(jpqlBuilder.toString());
    return query.getResultList();
  }

  /**
   * Normalizes policy effect text to {@code ALLOW} or {@code DENY}.
   *
   * @param rawEffect raw effect text
   * @return normalized effect constant
   */
  public String normalizeEffect(final String rawEffect) {
    if (Objects.isNull(rawEffect)) {
      return DatabaseRbacConstant.EFFECT_ALLOW;
    }
    final String upper = rawEffect.trim().toUpperCase(Locale.ROOT);
    if (DatabaseRbacConstant.EFFECT_DENY.equals(upper)) {
      return DatabaseRbacConstant.EFFECT_DENY;
    }
    return DatabaseRbacConstant.EFFECT_ALLOW;
  }

  /**
   * Extracts a role entry and its granted permissions from one {@code @SecurityRoleEntity} row.
   *
   * @param <R> role entity row type
   * @param row entity row instance
   * @param descriptor compiled entity descriptor
   * @param roleMap target role-to-permissions map
   */
  public <R> void appendRolePermissionRow(
      final R row,
      final DatabaseRbacEntityDescriptorDto descriptor,
      final Map<String, Set<String>> roleMap) {
    final String roleCode =
        DatabaseRbacPropertyUtil.extractStringProperty(row, descriptor.getRoleCodeProperty());
    if (Objects.isNull(roleCode)) {
      return;
    }
    roleMap.put(
        roleCode.toUpperCase(Locale.ROOT),
        DatabaseRbacPropertyUtil.extractTokensProperty(row, descriptor.getRolePermissionsProperty()));
  }

  /**
   * Appends one permission row when its unique code is non-null.
   *
   * @param <P> permission entity row type
   * @param row entity row
   * @param descriptor entity descriptor
   * @param result target list
   */
  public <P> void appendPermissionRow(
      final P row,
      final DatabaseRbacEntityDescriptorDto descriptor,
      final List<DatabasePermissionDefinitionDto> result) {
    final String code =
        DatabaseRbacPropertyUtil.extractStringProperty(row, descriptor.getPermissionCodeProperty());
    if (Objects.isNull(code)) {
      return;
    }
    result.add(
        DatabasePermissionDefinitionDto.builder()
            .code(code)
            .resource(
                DatabaseRbacPropertyUtil.extractStringProperty(
                    row, descriptor.getPermissionResourceProperty()))
            .action(
                DatabaseRbacPropertyUtil.extractStringProperty(
                    row, descriptor.getPermissionActionProperty()))
            .fieldMasks(
                DatabaseRbacPropertyUtil.extractTokensProperty(
                    row, descriptor.getPermissionFieldMaskProperty()))
            .build());
  }

  /**
   * Appends subject assignment entries extracted from one {@code @SecurityUserRoleEntity} row.
   *
   * @param <U> user-role entity row type
   * @param row entity row
   * @param descriptor entity descriptor
   * @param bySubject target lookup index
   */
  public <U> void appendUserRoleRow(
      final U row,
      final DatabaseRbacEntityDescriptorDto descriptor,
      final Map<String, List<DatabaseUserRoleAssignmentDto>> bySubject) {
    final String subject =
        DatabaseRbacPropertyUtil.extractStringProperty(
            row, descriptor.getUserRoleSubjectProperty());
    if (Objects.isNull(subject)) {
      return;
    }
    final Set<String> roles =
        DatabaseRbacPropertyUtil.extractTokensProperty(row, descriptor.getUserRoleCodeProperty());
    final String tenantId =
        DatabaseRbacPropertyUtil.extractStringProperty(row, descriptor.getUserRoleTenantProperty());
    final List<DatabaseUserRoleAssignmentDto> list =
        bySubject.computeIfAbsent(
            subject.trim().toLowerCase(Locale.ROOT), ignored -> new ArrayList<>());
    for (final String role : roles) {
      list.add(
          DatabaseUserRoleAssignmentDto.builder()
              .subject(subject)
              .roleCode(role)
              .tenantId(tenantId)
              .build());
    }
  }

  /**
   * Builds one {@link DatabasePolicyRuleDto} from a policy entity row.
   *
   * @param <E> policy entity row type
   * @param row entity row
   * @param meta policy entity metadata
   * @return compiled rule DTO
   */
  public <E> DatabasePolicyRuleDto buildPolicyRuleFromRow(
      final E row, final DatabaseRbacPolicyEntityMetaDto meta) {
    return DatabasePolicyRuleDto.builder()
        .resource(DatabaseRbacPropertyUtil.extractStringProperty(row, meta.getResourceProperty()))
        .action(DatabaseRbacPropertyUtil.extractStringProperty(row, meta.getActionProperty()))
        .allowedRoles(
            DatabaseRbacPropertyUtil.extractTokensProperty(row, meta.getAllowedRolesProperty()))
        .effect(
            normalizeEffect(
                DatabaseRbacPropertyUtil.extractStringProperty(row, meta.getEffectProperty())))
        .priority(meta.getPriority())
        .build();
  }
}
