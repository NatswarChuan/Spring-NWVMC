package io.github.natswarchuan.module.security.helper;

import io.github.natswarchuan.common.util.UuidUtil;
import io.github.natswarchuan.core.annotation.AutoComponent;
import io.github.natswarchuan.module.security.constant.DatabaseRbacConstant;
import io.github.natswarchuan.module.security.dto.DatabasePermissionDefinitionDto;
import io.github.natswarchuan.module.security.dto.DatabasePolicyRuleDto;
import io.github.natswarchuan.module.security.dto.DatabaseRbacEntityDescriptorDto;
import io.github.natswarchuan.module.security.dto.DatabaseRbacSnapshotDto;
import io.github.natswarchuan.module.security.dto.DatabaseRbacTargetDto;
import io.github.natswarchuan.module.security.dto.DatabaseUserRoleAssignmentDto;
import io.github.natswarchuan.module.security.event.DatabaseRbacChangedEvent;
import io.github.natswarchuan.module.security.util.DatabaseRbacMetadataUtil;
import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Set;
import lombok.extern.slf4j.Slf4j;

/**
 * Runtime database-driven RBAC evaluator resolving subject authorities, ALLOW/DENY policies, and
 * field mask permissions backed by {@link DatabaseRbacSnapshotLoaderHelper}.
 *
 * @author NatswarChuan
 * @version 0.0.3
 * @since 2026-11-15
 */
@Slf4j
@AutoComponent
public final class DynamicDatabaseRbacProviderHelper {

  private final DatabaseRbacSnapshotLoaderHelper snapshotLoaderHelper;
  private final DatabaseRbacRuleMatcherHelper ruleMatcherHelper;

  /**
   * Constructs provider helper with snapshot loader and rule matcher helpers.
   *
   * @param snapshotLoaderHelper snapshot cache loader helper
   * @param ruleMatcherHelper rule matching evaluator helper
   */
  public DynamicDatabaseRbacProviderHelper(
      final DatabaseRbacSnapshotLoaderHelper snapshotLoaderHelper,
      final DatabaseRbacRuleMatcherHelper ruleMatcherHelper) {
    this.snapshotLoaderHelper = snapshotLoaderHelper;
    this.ruleMatcherHelper = resolveMatcher(ruleMatcherHelper);
  }

  /**
   * Backward-compatible constructor initializing a default {@link DatabaseRbacRuleMatcherHelper}.
   *
   * @param snapshotLoaderHelper snapshot cache loader helper
   */
  public DynamicDatabaseRbacProviderHelper(
      final DatabaseRbacSnapshotLoaderHelper snapshotLoaderHelper) {
    this(snapshotLoaderHelper, new DatabaseRbacRuleMatcherHelper());
  }

  /**
   * Returns a non-null rule matcher instance when callers supply null in unit tests.
   *
   * @param candidate candidate matcher instance
   * @return resolved {@link DatabaseRbacRuleMatcherHelper}
   */
  public DatabaseRbacRuleMatcherHelper resolveMatcher(
      final DatabaseRbacRuleMatcherHelper candidate) {
    if (Objects.nonNull(candidate)) {
      return candidate;
    }
    return new DatabaseRbacRuleMatcherHelper();
  }

  /** Invalidates all cached database RBAC snapshots immediately after mutation. */
  public void invalidateCache() {
    this.snapshotLoaderHelper.invalidateAll();
  }

  /**
   * Returns whether entities lacking explicit annotations should be denied by default.
   *
   * @return {@code true} when default-deny posture is active
   */
  public boolean isDefaultDenyUnannotatedEntities() {
    if (Objects.isNull(this.snapshotLoaderHelper)) {
      return false;
    }
    return this.snapshotLoaderHelper.isDefaultDenyUnannotatedEntities();
  }

  /**
   * Invalidates cached snapshots when the mutated entity class participates in DB RBAC.
   *
   * @param entityClass mutated JPA entity class
   */
  public void onEntityMutation(final Class<?> entityClass) {
    if (Objects.isNull(entityClass)) {
      return;
    }
    if (!isRbacEntityClass(entityClass)) {
      return;
    }
    log.info(DatabaseRbacConstant.LOG_CACHE_INVALIDATED, entityClass.getSimpleName());
    this.snapshotLoaderHelper.invalidateAll();
  }

  /**
   * Checks whether an entity class participates in declarative database RBAC scanning.
   *
   * @param candidate candidate class
   * @return {@code true} if tracked or annotated as a database RBAC entity
   */
  public boolean isRbacEntityClass(final Class<?> candidate) {
    if (Objects.isNull(candidate)) {
      return false;
    }
    final DatabaseRbacEntityDescriptorDto descriptor =
        this.snapshotLoaderHelper.resolveDescriptor();
    if (descriptor.getTrackedClasses().contains(candidate)) {
      return true;
    }
    return DatabaseRbacMetadataUtil.isAnyRbacEntity(candidate);
  }

  /**
   * Resolves all live database roles and transitive permission authorities granted to a subject.
   *
   * @param subject authenticated principal username or identifier
   * @param tenantId active tenant identifier (may be null)
   * @return immutable set of resolved roles and permission codes
   */
  public Set<String> resolveAuthoritiesForSubject(
      final String subject, final String tenantId) {
    if (Objects.isNull(subject)) {
      return Collections.emptySet();
    }
    if (!this.snapshotLoaderHelper.isDatabaseRbacEnabled()) {
      return Collections.emptySet();
    }
    final DatabaseRbacSnapshotDto snapshot = this.snapshotLoaderHelper.getOrLoadSnapshot();
    final List<DatabaseUserRoleAssignmentDto> assignments =
        snapshot.getSubjectAssignments().get(subject.trim().toLowerCase(Locale.ROOT));
    if (Objects.isNull(assignments)) {
      return Collections.emptySet();
    }
    final Set<String> authorities = new LinkedHashSet<>();
    for (final DatabaseUserRoleAssignmentDto assignment : assignments) {
      if (this.ruleMatcherHelper.matchesTenantScope(assignment.getTenantId(), tenantId)) {
        this.ruleMatcherHelper.addRoleAndExpandedPermissions(
            assignment.getRoleCode(), snapshot, authorities);
      }
    }
    return Collections.unmodifiableSet(authorities);
  }

  /**
   * Checks whether any {@code DENY} policy explicitly blocks caller execution for this target.
   *
   * @param entityClass target domain entity class
   * @param methodName invoked controller method name
   * @param callerAuthorities active caller authorities
   * @return {@code true} when blocked by explicit DENY rule
   */
  public boolean hasExplicitPolicyDeny(
      final Class<?> entityClass,
      final String methodName,
      final Collection<String> callerAuthorities) {
    if (!this.snapshotLoaderHelper.isDatabaseRbacEnabled()) {
      return false;
    }
    if (Objects.isNull(entityClass)) {
      return false;
    }
    final DatabaseRbacTargetDto target =
        DatabaseRbacTargetDto.builder().entityClass(entityClass).methodName(methodName).build();
    final DatabaseRbacSnapshotDto snapshot = this.snapshotLoaderHelper.getOrLoadSnapshot();
    for (final DatabasePolicyRuleDto policy : snapshot.getPolicies()) {
      if (this.ruleMatcherHelper.isMatchingDenyRuleForCaller(policy, target, callerAuthorities)) {
        return true;
      }
    }
    return false;
  }

  /**
   * Checks whether database RBAC defines any active policy or permission restriction on this target.
   *
   * @param entityClass target domain entity class
   * @param methodName invoked controller method name
   * @return {@code true} when database rules restrict this resource and operation
   */
  public boolean hasDatabasePolicyForResource(
      final Class<?> entityClass, final String methodName) {
    if (!this.snapshotLoaderHelper.isDatabaseRbacEnabled()) {
      return false;
    }
    if (Objects.isNull(entityClass)) {
      return false;
    }
    return !resolveDatabaseRequiredAuthorities(entityClass, methodName).isEmpty();
  }

  /**
   * Resolves all role and permission codes accepted for the target resource operation from database
   * policies and permissions.
   *
   * @param entityClass target domain entity class
   * @param methodName invoked controller method name
   * @return immutable set of allowed role and permission codes
   */
  public Set<String> resolveDatabaseRequiredAuthorities(
      final Class<?> entityClass, final String methodName) {
    if (!this.snapshotLoaderHelper.isDatabaseRbacEnabled()) {
      return Collections.emptySet();
    }
    if (Objects.isNull(entityClass)) {
      return Collections.emptySet();
    }
    final DatabaseRbacTargetDto target =
        DatabaseRbacTargetDto.builder().entityClass(entityClass).methodName(methodName).build();
    final DatabaseRbacSnapshotDto snapshot = this.snapshotLoaderHelper.getOrLoadSnapshot();
    final Set<String> allowed = new LinkedHashSet<>();
    for (final DatabasePolicyRuleDto policy : snapshot.getPolicies()) {
      this.ruleMatcherHelper.collectMatchingAllowRule(policy, target, allowed);
    }
    for (final DatabasePermissionDefinitionDto permission : snapshot.getPermissions()) {
      this.ruleMatcherHelper.collectMatchingPermission(permission, target, allowed);
    }
    return Collections.unmodifiableSet(allowed);
  }

  /**
   * Resolves database permission codes granting unmasked access to a specific entity attribute.
   *
   * @param entityClass target entity class
   * @param fieldName masked entity field name
   * @return immutable set of unmasked permission codes
   */
  public Set<String> resolveDatabaseFieldMaskPermissions(
      final Class<?> entityClass, final String fieldName) {
    if (!this.snapshotLoaderHelper.isDatabaseRbacEnabled()) {
      return Collections.emptySet();
    }
    if (Objects.isNull(entityClass)) {
      return Collections.emptySet();
    }
    final DatabaseRbacTargetDto target =
        DatabaseRbacTargetDto.builder().entityClass(entityClass).fieldName(fieldName).build();
    final DatabaseRbacSnapshotDto snapshot = this.snapshotLoaderHelper.getOrLoadSnapshot();
    final Set<String> codes = new LinkedHashSet<>();
    for (final DatabasePermissionDefinitionDto permission : snapshot.getPermissions()) {
      this.ruleMatcherHelper.collectMatchingFieldMaskPermission(permission, target, codes);
    }
    return Collections.unmodifiableSet(codes);
  }

  /**
   * Builds a {@link DatabaseRbacChangedEvent} correlating mutation audit trails with UUIDv7.
   *
   * @param <E> entity type
   * @param entity mutated entity instance
   * @param entityClass target entity class
   * @param eventType event type descriptor
   * @return constructed event instance
   */
  public <E> DatabaseRbacChangedEvent<E> createChangedEvent(
      final E entity, final Class<E> entityClass, final String eventType) {
    return new DatabaseRbacChangedEvent<>(
        entity,
        entityClass,
        eventType,
        UuidUtil.generateUuidV7().toString(),
        System.currentTimeMillis());
  }
}
