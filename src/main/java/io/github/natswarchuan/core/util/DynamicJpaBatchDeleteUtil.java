package io.github.natswarchuan.core.util;

import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.core.dto.DynamicBatchDeleteContextDto;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

/**
 * Pure stateless utility executing batch deletions with {@code beforeDelete}/{@code afterDelete}
 * lifecycle hooks and batched domain deletion events.
 *
 * @author NatswarChuan
 * @version 0.1.5
 * @since 2026-12-22
 */
public final class DynamicJpaBatchDeleteUtil {

  private DynamicJpaBatchDeleteUtil() {
    throw new UnsupportedOperationException(CommonConstant.MSG_UTILITY_CLASS);
  }

  /**
   * Executes batch deletion invoking lifecycle hooks around each record and publishing a single
   * batched deletion event after all deletions complete.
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
    final List<E> deletedEntities = new ArrayList<>();
    for (final UUID id : ids) {
      deleteSingleWithHooks(
          io.github.natswarchuan.core.dto.EntityRuleCheckContextDto.builder()
              .entityClass(entityClass).currentId(id).build(),
          context,
          deletedEntities);
    }
    publishIfPresent(entityClass, deletedEntities, context);
  }

  /** Deletes one record while invoking registered {@code beforeDelete}/{@code afterDelete} hooks. */
  @SuppressWarnings(CommonConstant.SUPPRESS_UNCHECKED)
  public static <E> void deleteSingleWithHooks(
      final io.github.natswarchuan.core.dto.EntityRuleCheckContextDto target,
      final DynamicBatchDeleteContextDto context,
      final List<E> deletedEntities) {
    final UUID id = target.getCurrentId();
    if (Objects.isNull(id)) {
      return;
    }
    final Class<E> entityClass = (Class<E>) target.getEntityClass();
    final Optional<E> existing =
        context.getJpaExecutionHelper().findByIdWithEagerRelations(entityClass, id);
    if (existing.isPresent()) {
      context.getHooks().executeBeforeDelete(entityClass, existing.get());
    }
    context.getEnterpriseOperationsHelper().executeSoftOrHardDelete(entityClass, id);
    if (existing.isPresent()) {
      context.getHooks().executeAfterDelete(entityClass, existing.get());
      deletedEntities.add(existing.get());
    }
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
