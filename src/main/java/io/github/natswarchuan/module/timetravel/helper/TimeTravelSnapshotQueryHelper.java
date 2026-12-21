package io.github.natswarchuan.module.timetravel.helper;

import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.common.dto.EntityAuditRecordDto;
import io.github.natswarchuan.common.util.JpaProxyUnwrapUtil;
import io.github.natswarchuan.common.util.ReflectionMetadataCacheUtil;
import io.github.natswarchuan.core.annotation.AutoComponent;
import io.github.natswarchuan.core.helper.EntityMetadataIntrospectorHelper;
import io.github.natswarchuan.module.security.helper.EntitySecurityEvaluatorHelper;
import io.github.natswarchuan.module.security.helper.FieldSecurityMaskingHelper;
import io.github.natswarchuan.module.security.helper.RowLevelSecurityFilterHelper;
import io.github.natswarchuan.module.security.helper.TenantSecurityFilterHelper;
import io.github.natswarchuan.module.timetravel.dto.HistoricalEntitySnapshotDto;
import io.github.natswarchuan.module.timetravel.provider.AuditTrailStoreProvider;
import jakarta.persistence.EntityManager;
import java.lang.reflect.Field;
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
    final HistoricalEntitySnapshotDto snapshot =
        reconstructionHelper.reconstructStateAtTimestamp(
            entityId, entityName, liveFields, records, targetInstant);
    return maskSnapshotFields(entityClass, snapshot);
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

  /** Reads non-null declared and inherited field values into a string map safely. */
  public void captureFields(
      final Class<?> entityClass, final Object entity, final Map<String, String> target) {
    for (final Field field : ReflectionMetadataCacheUtil.resolveAllHierarchyFields(entityClass)) {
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
