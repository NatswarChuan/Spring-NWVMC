package io.github.natswarchuan.core.util;

import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.common.constant.ErrorConstant;
import io.github.natswarchuan.common.constant.FilterOperatorConstant;
import io.github.natswarchuan.common.dto.DynamicQueryRequestDto;
import io.github.natswarchuan.common.dto.FilterCriteriaDto;
import io.github.natswarchuan.common.entity.BaseAuditEntity;
import io.github.natswarchuan.core.dto.DynamicBatchDeleteContextDto;
import io.github.natswarchuan.exception.InvalidParameterException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

/**
 * Pure stateless utility executing bounded batch deletions with a single {@code IN (...)}
 * pre-fetch, lifecycle hooks, and batched domain deletion events.
 *
 * @author NatswarChuan
 * @version 0.1.8
 * @since 2026-12-22
 */
public final class DynamicJpaBatchDeleteUtil {

  private DynamicJpaBatchDeleteUtil() {
    throw new UnsupportedOperationException(CommonConstant.MSG_UTILITY_CLASS);
  }

  /**
   * Executes batch deletion enforcing {@link CommonConstant#MAX_BATCH_DELETE_SIZE}, pre-fetching
   * existing rows in one query when supported, invoking hooks, and emitting one batched event.
   */
  public static <E> void executeBatchDeleteWithHooks(
      final Class<E> entityClass,
      final List<UUID> ids,
      final DynamicBatchDeleteContextDto context) {
    if (Objects.isNull(ids)) {
      return;
    }
    if (Objects.isNull(context)) {
      return;
    }
    if (ids.size() > CommonConstant.MAX_BATCH_DELETE_SIZE) {
      throw new InvalidParameterException(
          CommonConstant.FIELD_ID, ErrorConstant.MSG_INVALID_PARAMETER);
    }
    final Map<UUID, E> prefetched = prefetchExistingMap(entityClass, ids, context);
    final List<E> deletedEntities = new ArrayList<>();
    for (final UUID id : ids) {
      deleteSingleWithPrefetch(entityClass, id, prefetched, context, deletedEntities);
    }
    publishIfPresent(entityClass, deletedEntities, context);
  }

  /** Pre-fetches matching rows in a single {@code IN (...)} query, returning empty map on stubs. */
  public static <E> Map<UUID, E> prefetchExistingMap(
      final Class<E> entityClass,
      final List<UUID> ids,
      final DynamicBatchDeleteContextDto context) {
    final Map<UUID, E> byId = new HashMap<>();
    if (ids.isEmpty()) {
      return byId;
    }
    final StringBuilder joinedIds = new StringBuilder();
    for (final UUID id : ids) {
      if (Objects.isNull(id)) {
        continue;
      }
      if (!joinedIds.isEmpty()) {
        joinedIds.append(io.github.natswarchuan.common.constant.RateLimitConstant.DELIMITER_COMMA);
      }
      joinedIds.append(id);
    }
    if (joinedIds.isEmpty()) {
      return byId;
    }
    final DynamicQueryRequestDto req =
        DynamicQueryRequestDto.builder()
            .filters(
                List.of(
                    FilterCriteriaDto.builder()
                        .fieldPath(CommonConstant.FIELD_ID)
                        .operator(FilterOperatorConstant.OP_IN)
                        .rawValue(joinedIds.toString())
                        .build()))
            .build();
    final List<E> rows =
        context.getJpaExecutionHelper().fetchMatchingRecords(entityClass, req, false);
    if (Objects.isNull(rows)) {
      return byId;
    }
    for (final E row : rows) {
      putIfIdentifiable(byId, row);
    }
    return byId;
  }

  /** Indexes an entity instance by UUID identifier when it extends {@link BaseAuditEntity}. */
  public static <E> void putIfIdentifiable(final Map<UUID, E> byId, final E entity) {
    if (entity instanceof BaseAuditEntity auditEntity) {
      if (Objects.nonNull(auditEntity.getId())) {
        byId.put(auditEntity.getId(), entity);
      }
    }
  }

  /** Deletes one record using pre-fetched snapshot (or single-row lookup fallback for unit stubs). */
  public static <E> void deleteSingleWithPrefetch(
      final Class<E> entityClass,
      final UUID id,
      final Map<UUID, E> prefetched,
      final DynamicBatchDeleteContextDto context,
      final List<E> deletedEntities) {
    if (Objects.isNull(id)) {
      return;
    }
    Optional<E> existing = Optional.ofNullable(prefetched.get(id));
    if (prefetched.isEmpty()) {
      existing = context.getJpaExecutionHelper().findByIdWithEagerRelations(entityClass, id);
    }
    if (existing.isPresent()) {
      context.getHooks().executeBeforeDelete(entityClass, existing.get());
    }
    context.getEnterpriseOperationsHelper().executeSoftOrHardDelete(entityClass, id);
    if (existing.isPresent()) {
      context.getHooks().executeAfterDelete(entityClass, existing.get());
      deletedEntities.add(existing.get());
    }
  }

  /** Deletes one record while invoking registered {@code beforeDelete}/{@code afterDelete} hooks. */
  @SuppressWarnings(CommonConstant.SUPPRESS_UNCHECKED)
  public static <E> void deleteSingleWithHooks(
      final io.github.natswarchuan.core.dto.EntityRuleCheckContextDto target,
      final DynamicBatchDeleteContextDto context,
      final List<E> deletedEntities) {
    deleteSingleWithPrefetch(
        (Class<E>) target.getEntityClass(),
        target.getCurrentId(),
        Map.of(),
        context,
        deletedEntities);
  }

  /** Publishes batched deletion event when a publisher is configured and records were removed. */
  public static <E> void publishIfPresent(
      final Class<E> entityClass,
      final List<E> deletedEntities,
      final DynamicBatchDeleteContextDto context) {
    if (Objects.isNull(context.getPublisher())) {
      return;
    }
    if (deletedEntities.isEmpty()) {
      return;
    }
    context.getPublisher().publishBatchDeleted(deletedEntities, entityClass);
  }
}
