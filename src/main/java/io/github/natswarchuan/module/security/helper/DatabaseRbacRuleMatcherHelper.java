package io.github.natswarchuan.module.security.helper;

import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.core.annotation.AutoComponent;
import io.github.natswarchuan.core.proxy.util.ControllerDtoContractUtil;
import io.github.natswarchuan.module.security.constant.DatabaseRbacConstant;
import io.github.natswarchuan.module.security.dto.DatabasePermissionDefinitionDto;
import io.github.natswarchuan.module.security.dto.DatabasePolicyRuleDto;
import io.github.natswarchuan.module.security.dto.DatabaseRbacSnapshotDto;
import io.github.natswarchuan.module.security.dto.DatabaseRbacTargetDto;
import io.github.natswarchuan.module.security.util.ControllerOperationVerbUtil;
import io.github.natswarchuan.module.security.util.DatabaseRbacPropertyUtil;
import java.util.Collection;
import java.util.Locale;
import java.util.Objects;
import java.util.Set;

/**
 * Pure Java rule matching helper evaluating policy rules, role expansion, tenant scopes, and
 * field-mask permissions within strict three-parameter signatures.
 *
 * @author NatswarChuan
 * @version 0.0.3
 * @since 2026-11-15
 */
@AutoComponent
public final class DatabaseRbacRuleMatcherHelper {

  /**
   * Evaluates whether a policy rule carries {@code DENY}, targets the resource, and matches caller.
   *
   * @param policy compiled policy rule
   * @param target target entity and method descriptor
   * @param callerAuthorities active caller authorities
   * @return {@code true} if caller is denied
   */
  public boolean isMatchingDenyRuleForCaller(
      final DatabasePolicyRuleDto policy,
      final DatabaseRbacTargetDto target,
      final Collection<String> callerAuthorities) {
    if (!DatabaseRbacConstant.EFFECT_DENY.equals(policy.getEffect())) {
      return false;
    }
    if (!matchesTarget(policy.getResource(), policy.getAction(), target)) {
      return false;
    }
    return matchesAnyAuthority(policy.getAllowedRoles(), callerAuthorities);
  }

  /**
   * Adds roles/permissions from a matching {@code ALLOW} policy rule.
   *
   * @param policy compiled policy rule
   * @param target target entity and method descriptor
   * @param allowed target authority set
   */
  public void collectMatchingAllowRule(
      final DatabasePolicyRuleDto policy,
      final DatabaseRbacTargetDto target,
      final Set<String> allowed) {
    if (!DatabaseRbacConstant.EFFECT_ALLOW.equals(policy.getEffect())) {
      return;
    }
    if (!matchesTarget(policy.getResource(), policy.getAction(), target)) {
      return;
    }
    allowed.addAll(policy.getAllowedRoles());
  }

  /**
   * Adds a permission code when its resource and action match the requested operation.
   *
   * @param permission compiled permission definition
   * @param target target entity and method descriptor
   * @param allowed target authority set
   */
  public void collectMatchingPermission(
      final DatabasePermissionDefinitionDto permission,
      final DatabaseRbacTargetDto target,
      final Set<String> allowed) {
    if (!matchesTarget(permission.getResource(), permission.getAction(), target)) {
      return;
    }
    allowed.add(permission.getCode());
  }

  /**
   * Adds a permission code when its field mask covers the target attribute.
   *
   * @param permission compiled permission definition
   * @param target target entity and field descriptor
   * @param codes target permission code set
   */
  public void collectMatchingFieldMaskPermission(
      final DatabasePermissionDefinitionDto permission,
      final DatabaseRbacTargetDto target,
      final Set<String> codes) {
    if (Objects.isNull(target.getEntityClass())) {
      return;
    }
    if (!DatabaseRbacPropertyUtil.matchesPattern(
        permission.getResource(), target.getEntityClass().getSimpleName())) {
      return;
    }
    if (matchesMaskedFieldToken(
        permission.getFieldMasks(), target.getEntityClass(), target.getFieldName())) {
      codes.add(permission.getCode());
    }
  }

  /**
   * Evaluates whether a configured resource/action pattern pair applies to an entity method.
   *
   * @param resourcePattern configured resource or {@code *}
   * @param actionPattern configured action, method name, or {@code *}
   * @param target target entity and method descriptor
   * @return {@code true} when matched
   */
  public boolean matchesTarget(
      final String resourcePattern,
      final String actionPattern,
      final DatabaseRbacTargetDto target) {
    if (Objects.isNull(target.getEntityClass())) {
      return false;
    }
    if (!DatabaseRbacPropertyUtil.matchesPattern(
        resourcePattern, target.getEntityClass().getSimpleName())) {
      return false;
    }
    final String category = resolveActionCategory(target.getMethodName());
    if (DatabaseRbacPropertyUtil.matchesPattern(actionPattern, category)) {
      return true;
    }
    return DatabaseRbacPropertyUtil.matchesPattern(actionPattern, target.getMethodName());
  }

  /**
   * Expands a role code and its associated permissions into the caller authority set.
   *
   * @param roleCode role code string
   * @param snapshot cached RBAC snapshot
   * @param authorities mutable authority target set
   */
  public void addRoleAndExpandedPermissions(
      final String roleCode,
      final DatabaseRbacSnapshotDto snapshot,
      final Set<String> authorities) {
    if (Objects.isNull(roleCode)) {
      return;
    }
    final String trimmed = roleCode.trim();
    if (trimmed.isEmpty()) {
      return;
    }
    authorities.add(trimmed);
    final String upper = trimmed.toUpperCase(Locale.ROOT);
    if (!upper.startsWith(DatabaseRbacConstant.ROLE_PREFIX)) {
      authorities.add(DatabaseRbacConstant.ROLE_PREFIX + upper);
    }
    final Set<String> perms = lookupRolePermissionsNormalized(snapshot, upper);
    if (Objects.nonNull(perms)) {
      authorities.addAll(perms);
    }
  }

  /** Looks up permissions matching either exact or {@code ROLE_}-normalized role keys. */
  public Set<String> lookupRolePermissionsNormalized(
      final DatabaseRbacSnapshotDto snapshot, final String upperRole) {
    final Set<String> exact = snapshot.getRoleToPermissions().get(upperRole);
    if (Objects.nonNull(exact)) {
      return exact;
    }
    if (upperRole.startsWith(DatabaseRbacConstant.ROLE_PREFIX)) {
      final String bare = upperRole.substring(DatabaseRbacConstant.ROLE_PREFIX.length());
      return snapshot.getRoleToPermissions().get(bare);
    }
    return snapshot.getRoleToPermissions().get(DatabaseRbacConstant.ROLE_PREFIX + upperRole);
  }

  /**
   * Checks whether an assignment's optional tenant identifier matches the active request tenant,
   * failing closed when a tenant-scoped assignment is evaluated without an active request tenant.
   *
   * @param assignmentTenant DB tenant column value
   * @param activeTenant current tenant context identifier
   * @return {@code true} when global or matching tenant
   */
  public boolean matchesTenantScope(final String assignmentTenant, final String activeTenant) {
    if (Objects.isNull(assignmentTenant)) {
      return true;
    }
    final String trimmedAssignment = assignmentTenant.trim();
    if (trimmedAssignment.isEmpty()) {
      return true;
    }
    if (DatabaseRbacConstant.WILDCARD_TOKEN.equals(trimmedAssignment)) {
      return true;
    }
    if (Objects.isNull(activeTenant)) {
      return false;
    }
    final String trimmedActive = activeTenant.trim();
    if (trimmedActive.isEmpty()) {
      return false;
    }
    return trimmedAssignment.equals(trimmedActive);
  }

  /**
   * Evaluates whether a field mask set references a specific entity attribute.
   *
   * @param tokens field mask tokens
   * @param entityClass target entity class
   * @param fieldName attribute name
   * @return {@code true} when covered
   */
  public boolean matchesMaskedFieldToken(
      final Set<String> tokens, final Class<?> entityClass, final String fieldName) {
    if (Objects.isNull(fieldName)) {
      return false;
    }
    if (tokens.contains(fieldName)) {
      return true;
    }
    final String qualified = entityClass.getSimpleName() + CommonConstant.DOT_SEPARATOR + fieldName;
    return tokens.contains(qualified);
  }

  /**
   * Checks whether any caller authority overlaps with a rule's authority set or {@code *}.
   *
   * @param ruleAuthorities allowed or denied role tokens
   * @param callerAuthorities active caller authorities
   * @return {@code true} when matched
   */
  public boolean matchesAnyAuthority(
      final Collection<String> ruleAuthorities, final Collection<String> callerAuthorities) {
    if (ruleAuthorities.contains(DatabaseRbacConstant.WILDCARD_TOKEN)) {
      return true;
    }
    if (Objects.isNull(callerAuthorities)) {
      return false;
    }
    for (final String candidate : ruleAuthorities) {
      if (callerAuthorities.contains(candidate)) {
        return true;
      }
    }
    return false;
  }

  /**
   * Classifies a controller method name into READ, WRITE, or DELETE action category.
   *
   * @param methodName controller method name
   * @return normalized action category
   */
  public String resolveActionCategory(final String methodName) {
    return ControllerOperationVerbUtil.resolveActionCategory(
        ControllerDtoContractUtil.resolveActiveInvokedMethod(), methodName);
  }
}
