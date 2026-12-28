package io.github.natswarchuan.core.helper;


import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.common.dto.AuditDiffRequestDto;
import io.github.natswarchuan.common.dto.EntityAuditRecordDto;
import io.github.natswarchuan.common.dto.EntityFieldDiffDto;
import io.github.natswarchuan.common.util.JpaProxyUnwrapUtil;
import io.github.natswarchuan.common.util.ReflectionMetadataCacheUtil;
import io.github.natswarchuan.core.annotation.AutoComponent;
import io.github.natswarchuan.module.aop.util.AuditSnapshotMaskingUtil;
import jakarta.persistence.Persistence;
import jakarta.persistence.PersistenceUtil;
import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

/**
 * Universal enterprise change data capture (CDC) helper inspecting entity state diffs, accelerated
 * by {@link ReflectionMetadataCacheUtil}.
 *
 * <p>Compares pre-mutation and post-mutation entity states to generate structured {@link
 * EntityAuditRecordDto} entries with individual {@link EntityFieldDiffDto} deltas.
 *
 * @author NatswarChuan
 * @version 0.0.1
 * @since 2026-11-07
 */
@Slf4j
@AutoComponent
@RequiredArgsConstructor
public final class AuditTrailDiffHelper {

  /**
   * Constructs an immutable {@link EntityAuditRecordDto} capturing field mutations between two
   * snapshots.
   *
   * @param request audit diff request containing entity snapshots and actor metadata
   * @return structured audit record DTO
   */
  public EntityAuditRecordDto createAuditRecord(final AuditDiffRequestDto request) {
    final List<EntityFieldDiffDto> diffs =
        computeFieldDiffs(request.getOldEntity(), request.getNewEntity());
    final String entityName = resolveEntityClassName(request.getNewEntity(), request.getOldEntity());

    return EntityAuditRecordDto.builder()
        .entityType(entityName)
        .entityId(request.getEntityId())
        .action(request.getAction())
        .performedBy(request.getPerformedBy())
        .timestamp(Instant.now().toString())
        .fieldDiffs(diffs)
        .build();
  }

  /**
   * Computes individual field differences between two entity instances of the same type using O(1)
   * cached field metadata.
   *
   * @param <T> entity type
   * @param oldEntity prior snapshot
   * @param newEntity updated snapshot
   * @return list of captured field differences
   */
  public <T> List<EntityFieldDiffDto> computeFieldDiffs(final T oldEntity, final T newEntity) {
    final List<EntityFieldDiffDto> diffs = new ArrayList<>();
    if (Objects.isNull(oldEntity)) {
      return diffs;
    }
    if (Objects.isNull(newEntity)) {
      return diffs;
    }
    final Object unwrappedOld = JpaProxyUnwrapUtil.unwrapIfProxy(oldEntity);
    final Object unwrappedNew = JpaProxyUnwrapUtil.unwrapIfProxy(newEntity);
    final AuditDiffRequestDto pair =
        AuditDiffRequestDto.builder().oldEntity(unwrappedOld).newEntity(unwrappedNew).build();
    final Class<?> targetClass = unwrappedNew.getClass();
    final PersistenceUtil persistenceUtil = Persistence.getPersistenceUtil();
    for (final Field field : ReflectionMetadataCacheUtil.resolveAllHierarchyFields(targetClass)) {
      if (!isAuditableField(field)) {
        continue;
      }
      if (!persistenceUtil.isLoaded(unwrappedNew, field.getName())) {
        continue;
      }
      if (!persistenceUtil.isLoaded(unwrappedOld, field.getName())) {
        continue;
      }
      processFieldDiff(field, pair, diffs);
    }
    return diffs;
  }

  /**
   * Evaluates and records a difference on a single field if values differ.
   *
   * @param field reflection field
   * @param pair snapshot pair request DTO
   * @param diffs destination diff list
   */
  public void processFieldDiff(
      final Field field,
      final AuditDiffRequestDto pair,
      final List<EntityFieldDiffDto> diffs) {
    field.trySetAccessible();
    final String oldVal = extractFieldValueAsString(field, pair.getOldEntity());
    final String newVal = extractFieldValueAsString(field, pair.getNewEntity());

    if (!Objects.equals(oldVal, newVal)) {
      diffs.add(
          EntityFieldDiffDto.builder()
              .fieldName(field.getName())
              .oldValue(oldVal)
              .newValue(newVal)
              .build());
    }
  }

  /**
   * Extracts string representation of a field value, handling null safely.
   *
   * @param <T> entity type
   * @param field reflection field
   * @param target target entity
   * @return string representation or empty string
   */
  public <T> String extractFieldValueAsString(final Field field, final T target) {
    try {
      return AuditSnapshotMaskingUtil.formatSafeAuditValue(field, field.get(target));
    } catch (final IllegalAccessException ex) {
      return CommonConstant.STR_INACCESSIBLE;
    }
  }

  /**
   * Filters out static, transient, and synthetic fields from audit capture.
   *
   * @param field reflection field
   * @return {@code true} if field is a persistent business attribute
   */
  public boolean isAuditableField(final Field field) {
    final int modifiers = field.getModifiers();
    if (Modifier.isStatic(modifiers)) {
      return false;
    }
    if (Modifier.isTransient(modifiers)) {
      return false;
    }
    return !field.isSynthetic();
  }

  /**
   * Resolves safe class name from non-null entity snapshot.
   *
   * @param <T> entity type
   * @param entity1 first candidate
   * @param entity2 second candidate
   * @return entity simple name
   */
  public <T> String resolveEntityClassName(final T entity1, final T entity2) {
    if (Objects.nonNull(entity1)) {
      return entity1.getClass().getSimpleName();
    }
    if (Objects.nonNull(entity2)) {
      return entity2.getClass().getSimpleName();
    }
    return CommonConstant.STR_UNKNOWN_ENTITY;
  }
}
