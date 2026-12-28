package io.github.natswarchuan.module.timetravel.helper;

import io.github.natswarchuan.common.constant.BatchCopyConstant;
import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.common.dto.EntityAuditRecordDto;
import io.github.natswarchuan.common.dto.EntityFieldDiffDto;
import io.github.natswarchuan.common.util.JpaProxyUnwrapUtil;
import io.github.natswarchuan.common.util.ReflectionMetadataCacheUtil;
import io.github.natswarchuan.core.annotation.AutoComponent;
import io.github.natswarchuan.core.annotation.EntitySecurity;
import io.github.natswarchuan.core.annotation.MultiTenant;
import io.github.natswarchuan.core.bridge.SecurityRuntimeBridge;
import io.github.natswarchuan.core.helper.EntityMetadataIntrospectorHelper;
import io.github.natswarchuan.exception.AccessDeniedBusinessException;
import io.github.natswarchuan.module.security.context.TenantContextHolder;
import io.github.natswarchuan.module.security.helper.EntitySecurityEvaluatorHelper;
import io.github.natswarchuan.module.security.helper.FieldSecurityMaskingHelper;
import io.github.natswarchuan.module.security.helper.RowLevelSecurityFilterHelper;
import io.github.natswarchuan.module.security.helper.TenantSecurityFilterHelper;
import io.github.natswarchuan.module.timetravel.dto.HistoricalEntitySnapshotDto;
import io.github.natswarchuan.module.timetravel.dto.TimeTravelReconstructionRequestDto;
import io.github.natswarchuan.module.timetravel.provider.AuditTrailStoreProvider;
import jakarta.persistence.EntityManager;
import jakarta.persistence.Persistence;
import jakarta.persistence.PersistenceUtil;
import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.time.Instant;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import lombok.RequiredArgsConstructor;

/**
 * Helper loading live entity state and stored audit trail entries for time-travel queries while
 * enforcing {@code @EntitySecurity}, {@code @MultiTenant}, RLS, and {@code @FieldSecurity} masking.
 *
 * @author NatswarChuan
 * @version 0.1.4
 * @since 2026-12-21
 */
@AutoComponent
@RequiredArgsConstructor
public final class TimeTravelSnapshotQueryHelper {

  private final EntityTimeTravelReconstructionHelper reconstructionHelper;
  private final AuditTrailStoreProvider auditTrailStoreProvider;
  private final EntityMetadataIntrospectorHelper introspectorHelper;
  private final EntityManager entityManager;
  private final EntitySecurityEvaluatorHelper entitySecurityEvaluatorHelper;
  private final TenantSecurityFilterHelper tenantSecurityFilterHelper;
  private final RowLevelSecurityFilterHelper rowLevelSecurityFilterHelper;
  private final FieldSecurityMaskingHelper fieldSecurityMaskingHelper;

  /** Loads authorized entity state, stored diffs, reconstructs snapshot, and strips restricted fields. */
  public HistoricalEntitySnapshotDto querySecuredSnapshot(
      final String entityName, final UUID entityId, final Instant targetInstant) {
    final Class<?> entityClass = resolveEntityClassOrNull(entityName);
    enforceReadAccess(entityClass);
    final Map<String, String> liveFields = loadSecuredLiveFields(entityClass, entityId);
    final List<EntityAuditRecordDto> records =
        auditTrailStoreProvider.findAuditRecords(entityName, entityId);
    if (liveFields.isEmpty()) {
      assertDeletedRecordScopeAccess(entityClass, records);
    }
    final HistoricalEntitySnapshotDto snapshot =
        reconstructionHelper.reconstructStateAtTimestamp(
            TimeTravelReconstructionRequestDto.builder()
                .entityId(entityId)
                .entityName(entityName)
                .currentState(liveFields)
                .auditRecords(records)
                .asOf(targetInstant)
                .build());
    return maskSnapshotFields(entityClass, snapshot);
  }

  /** Enforces tenant and owner ACL checks against audit metadata when the live row was deleted. */
  public void assertDeletedRecordScopeAccess(
      final Class<?> entityClass, final List<EntityAuditRecordDto> records) {
    if (Objects.isNull(entityClass)) {
      return;
    }
    if (Objects.isNull(records)) {
      return;
    }
    if (records.isEmpty()) {
      return;
    }
    assertDeletedTenantMatches(entityClass, records);
    assertDeletedOwnerMatches(entityClass, records);
  }

  /** Verifies active tenant matches latest stored audit tenant for {@code @MultiTenant} deletes. */
  public void assertDeletedTenantMatches(
      final Class<?> entityClass, final List<EntityAuditRecordDto> records) {
    if (!entityClass.isAnnotationPresent(MultiTenant.class)) {
      return;
    }
    final String storedTenant = extractLatestScopeValue(records, BatchCopyConstant.FIELD_TENANT_ID);
    final String activeTenant = resolveActiveTenantOrNull();
    if (Objects.isNull(storedTenant)) {
      throw new AccessDeniedBusinessException(entityClass.getSimpleName(), BatchCopyConstant.FIELD_TENANT_ID);
    }
    if (!Objects.equals(storedTenant, activeTenant)) {
      throw new AccessDeniedBusinessException(entityClass.getSimpleName(), BatchCopyConstant.FIELD_TENANT_ID);
    }
  }

  /** Verifies active principal matches latest stored audit owner for {@code ownerField} deletes. */
  public void assertDeletedOwnerMatches(
      final Class<?> entityClass, final List<EntityAuditRecordDto> records) {
    final EntitySecurity security = entityClass.getAnnotation(EntitySecurity.class);
    if (Objects.isNull(security)) {
      return;
    }
    final String ownerField = security.ownerField();
    if (ownerField.isBlank()) {
      return;
    }
    final String storedOwner = extractLatestScopeValue(records, ownerField);
    final String activePrincipal = SecurityRuntimeBridge.getCurrentPrincipal();
    if (Objects.isNull(storedOwner)) {
      throw new AccessDeniedBusinessException(entityClass.getSimpleName(), ownerField);
    }
    if (!Objects.equals(storedOwner, activePrincipal)) {
      throw new AccessDeniedBusinessException(entityClass.getSimpleName(), ownerField);
    }
  }

  /** Resolves bound tenant ID or {@code null} when no tenant is attached. */
  public String resolveActiveTenantOrNull() {
    if (!TenantContextHolder.isTenantBound()) {
      return null;
    }
    return TenantContextHolder.getTenantId();
  }

  /** Reads latest stored tenant/owner identifier across audit records and their diff entries. */
  public String extractLatestScopeValue(
      final List<EntityAuditRecordDto> records, final String scopeKey) {
    for (int i = records.size() - CommonConstant.ONE; i >= CommonConstant.ZERO; i--) {
      final EntityAuditRecordDto rec = records.get(i);
      final String direct = readDirectScopeField(rec, scopeKey);
      if (Objects.nonNull(direct)) {
        return direct;
      }
      final String fromDiff = readDiffScopeField(rec.getFieldDiffs(), scopeKey);
      if (Objects.nonNull(fromDiff)) {
        return fromDiff;
      }
    }
    return null;
  }

  /** Reads direct tenantId or ownerId metadata stored on an audit record DTO. */
  public String readDirectScopeField(final EntityAuditRecordDto rec, final String scopeKey) {
    if (Objects.equals(scopeKey, BatchCopyConstant.FIELD_TENANT_ID)) {
      return rec.getTenantId();
    }
    return rec.getOwnerId();
  }

  /** Falls back to oldValue/newValue inside recorded field diffs for scope keys. */
  public String readDiffScopeField(final List<EntityFieldDiffDto> diffs, final String scopeKey) {
    if (Objects.isNull(diffs)) {
      return null;
    }
    for (final EntityFieldDiffDto diff : diffs) {
      if (!Objects.equals(diff.getFieldName(), scopeKey)) {
        continue;
      }
      if (Objects.nonNull(diff.getOldValue())) {
        return diff.getOldValue();
      }
      if (Objects.nonNull(diff.getNewValue())) {
        return diff.getNewValue();
      }
    }
    return null;
  }

  /** Resolves entity class from metamodel when available without throwing on synthetic tests. */
  public Class<?> resolveEntityClassOrNull(final String entityName) {
    if (Objects.isNull(introspectorHelper)) {
      return null;
    }
    return introspectorHelper.getAllRegisteredEntities().get(entityName);
  }

  /** Enforces entity-level RBAC read checks when security evaluator is active. */
  public void enforceReadAccess(final Class<?> entityClass) {
    if (Objects.isNull(entityClass)) {
      return;
    }
    if (Objects.nonNull(entitySecurityEvaluatorHelper)) {
      entitySecurityEvaluatorHelper.evaluateSecurity(entityClass, CommonConstant.METHOD_GET_BY_ID);
    }
  }

  /** Loads current managed state, checks tenant/RLS ownership, and snapshots scalar fields. */
  public Map<String, String> loadSecuredLiveFields(
      final Class<?> entityClass, final UUID entityId) {
    final Map<String, String> fields = new HashMap<>();
    if (Objects.isNull(entityClass)) {
      return fields;
    }
    if (Objects.isNull(entityManager)) {
      return fields;
    }
    final Object rawEntity = entityManager.find(entityClass, entityId);
    if (Objects.isNull(rawEntity)) {
      return fields;
    }
    final Object entity = JpaProxyUnwrapUtil.unwrapIfProxy(rawEntity);
    if (Objects.nonNull(tenantSecurityFilterHelper)) {
      tenantSecurityFilterHelper.assertTenantOwnership(entity, entityClass);
    }
    if (Objects.nonNull(rowLevelSecurityFilterHelper)) {
      rowLevelSecurityFilterHelper.assertOwnership(entity, entityClass);
    }
    captureFields(entityClass, entity, fields);
    return fields;
  }

  /** Reads non-null, non-static, loaded field values into a string map safely. */
  public void captureFields(
      final Class<?> entityClass, final Object entity, final Map<String, String> target) {
    final PersistenceUtil persistenceUtil = Persistence.getPersistenceUtil();
    for (final Field field : ReflectionMetadataCacheUtil.resolveAllHierarchyFields(entityClass)) {
      if (Modifier.isStatic(field.getModifiers())) {
        continue;
      }
      if (!persistenceUtil.isLoaded(entity, field.getName())) {
        continue;
      }
      try {
        field.trySetAccessible();
        final Object value = field.get(entity);
        if (Objects.nonNull(value)) {
          target.put(field.getName(), value.toString());
        }
      } catch (final IllegalAccessException ignored) {
        // Skip unreadable synthetic field cleanly
      }
    }
  }

  /** Strips {@code @FieldSecurity}-restricted keys from reconstructed historical snapshots. */
  public HistoricalEntitySnapshotDto maskSnapshotFields(
      final Class<?> entityClass, final HistoricalEntitySnapshotDto snapshot) {
    if (Objects.isNull(entityClass)) {
      return snapshot;
    }
    if (Objects.isNull(fieldSecurityMaskingHelper)) {
      return snapshot;
    }
    final Map<String, String> visible = new HashMap<>();
    for (final Map.Entry<String, String> entry : snapshot.getReconstructedFields().entrySet()) {
      if (fieldSecurityMaskingHelper.canCallerViewField(entityClass, entry.getKey())) {
        visible.put(entry.getKey(), entry.getValue());
      }
    }
    return snapshot.toBuilder().reconstructedFields(visible).build();
  }
}
