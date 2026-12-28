package io.github.natswarchuan.module.timetravel.util;

import io.github.natswarchuan.common.constant.AopConstant;
import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.common.dto.AuditRecordBuildRequestDto;
import io.github.natswarchuan.common.dto.EntityAuditRecordDto;
import io.github.natswarchuan.common.dto.EntityFieldDiffDto;
import io.github.natswarchuan.module.timetravel.constant.TimeTravelConstant;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.TreeSet;

/**
 * Pure stateless builder synthesizing {@link EntityFieldDiffDto} entries and {@link
 * EntityAuditRecordDto} snapshots for CREATE, UPDATE, and DELETE tombstones.
 *
 * @author NatswarChuan
 * @version 0.1.4
 * @since 2026-12-21
 */
public final class AuditFieldDiffUtil {

  private AuditFieldDiffUtil() {
    throw new UnsupportedOperationException(CommonConstant.MSG_UTILITY_CLASS);
  }

  /** Builds a complete {@link EntityAuditRecordDto} with computed field diffs. */
  public static EntityAuditRecordDto buildAuditRecord(final AuditRecordBuildRequestDto request) {
    final List<EntityFieldDiffDto> diffs =
        computeFieldDiffs(request.getAction(), request.getBeforeState(), request.getAfterState());
    String safeId = CommonConstant.EMPTY_STRING;
    if (Objects.nonNull(request.getEntityId())) {
      safeId = request.getEntityId().toString();
    }
    return EntityAuditRecordDto.builder()
        .entityType(request.getEntityName())
        .entityId(safeId)
        .action(request.getAction())
        .performedBy(request.getPerformedBy())
        .timestamp(Instant.now().toString())
        .fieldDiffs(diffs)
        .build();
  }

  /** Computes field-level diffs across before and after state maps without using ternaries. */
  public static List<EntityFieldDiffDto> computeFieldDiffs(
      final String action,
      final Map<String, String> beforeState,
      final Map<String, String> afterState) {
    final List<EntityFieldDiffDto> diffs = new ArrayList<>();
    if (Objects.equals(action, AopConstant.AUDIT_ACTION_CREATE)) {
      appendAddedDiffs(diffs, afterState);
      return diffs;
    }
    if (Objects.equals(action, AopConstant.AUDIT_ACTION_DELETE)) {
      appendRemovedDiffs(diffs, beforeState);
      return diffs;
    }
    appendModifiedDiffs(diffs, beforeState, afterState);
    return diffs;
  }

  /** Appends ADDED diff entries for all populated fields on CREATE. */
  public static void appendAddedDiffs(
      final List<EntityFieldDiffDto> diffs, final Map<String, String> afterState) {
    if (Objects.isNull(afterState)) {
      return;
    }
    for (final Map.Entry<String, String> entry : afterState.entrySet()) {
      diffs.add(
          EntityFieldDiffDto.builder()
              .fieldName(entry.getKey())
              .oldValue(null)
              .newValue(entry.getValue())
              .changeType(TimeTravelConstant.CHANGE_TYPE_ADDED)
              .build());
    }
  }

  /** Appends REMOVED tombstone diff entries retaining {@code oldValue} for DELETE replay. */
  public static void appendRemovedDiffs(
      final List<EntityFieldDiffDto> diffs, final Map<String, String> beforeState) {
    if (Objects.isNull(beforeState)) {
      return;
    }
    for (final Map.Entry<String, String> entry : beforeState.entrySet()) {
      diffs.add(
          EntityFieldDiffDto.builder()
              .fieldName(entry.getKey())
              .oldValue(entry.getValue())
              .newValue(null)
              .changeType(TimeTravelConstant.CHANGE_TYPE_REMOVED)
              .build());
    }
  }

  /** Appends MODIFIED diff entries for every attribute whose value changed between snapshots. */
  public static void appendModifiedDiffs(
      final List<EntityFieldDiffDto> diffs,
      final Map<String, String> beforeState,
      final Map<String, String> afterState) {
    final Set<String> keys = new TreeSet<>();
    if (Objects.nonNull(beforeState)) {
      keys.addAll(beforeState.keySet());
    }
    if (Objects.nonNull(afterState)) {
      keys.addAll(afterState.keySet());
    }
    for (final String key : keys) {
      final String beforeVal = readValueOrNull(beforeState, key);
      final String afterVal = readValueOrNull(afterState, key);
      if (!Objects.equals(beforeVal, afterVal)) {
        diffs.add(
            EntityFieldDiffDto.builder()
                .fieldName(key)
                .oldValue(beforeVal)
                .newValue(afterVal)
                .changeType(TimeTravelConstant.CHANGE_TYPE_MODIFIED)
                .build());
      }
    }
  }

  /** Builds and records an audit entry enriched with resolved tenant and owner scope metadata. */
  public static void recordScopedAudit(
      final io.github.natswarchuan.module.timetravel.provider.AuditTrailStoreProvider store,
      final EntityAuditRecordDto baseRecord,
      final Map<String, String> scopeMeta) {
    if (Objects.isNull(store)) {
      return;
    }
    store.recordAudit(
        baseRecord.toBuilder()
            .tenantId(scopeMeta.get(io.github.natswarchuan.common.constant.BatchCopyConstant.FIELD_TENANT_ID))
            .ownerId(scopeMeta.get(io.github.natswarchuan.common.constant.BatchCopyConstant.FIELD_OWNER_ID))
            .build());
  }

  /** Reads a map entry safely when the map itself may be {@code null}. */
  public static String readValueOrNull(final Map<String, String> state, final String key) {
    if (Objects.isNull(state)) {
      return null;
    }
    return state.get(key);
  }
}
