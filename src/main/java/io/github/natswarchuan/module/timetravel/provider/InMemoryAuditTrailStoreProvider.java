package io.github.natswarchuan.module.timetravel.provider;

import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.common.dto.EntityAuditRecordDto;
import io.github.natswarchuan.core.annotation.AutoComponent;
import io.github.natswarchuan.module.timetravel.constant.TimeTravelConstant;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Deque;
import java.util.List;
import java.util.Objects;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentLinkedDeque;
import java.util.concurrent.ConcurrentMap;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Default bounded in-memory {@link AuditTrailStoreProvider} retaining up to {@link
 * TimeTravelConstant#MAX_IN_MEMORY_AUDIT_ENTRIES} chronological audit records and evicting oldest
 * records once capacity is reached.
 *
 * @author NatswarChuan
 * @version 0.1.4
 * @since 2026-12-21
 */
@AutoComponent
public final class InMemoryAuditTrailStoreProvider implements AuditTrailStoreProvider {

  private final ConcurrentMap<String, Deque<EntityAuditRecordDto>> recordsByEntity =
      new ConcurrentHashMap<>();
  private final Deque<String> insertionOrderKeys = new ConcurrentLinkedDeque<>();
  private final AtomicInteger totalCount = new AtomicInteger(CommonConstant.ZERO);

  @Override
  public void recordAudit(final EntityAuditRecordDto record) {
    if (Objects.isNull(record)) {
      return;
    }
    if (Objects.isNull(record.getEntityType())) {
      return;
    }
    if (Objects.isNull(record.getEntityId())) {
      return;
    }
    final String key = buildCompositeKey(record.getEntityType(), record.getEntityId());
    recordsByEntity.compute(
        key,
        (ignored, existing) -> {
          final Deque<EntityAuditRecordDto> target =
              Objects.requireNonNullElseGet(existing, ConcurrentLinkedDeque::new);
          target.addLast(record);
          return target;
        });
    insertionOrderKeys.addLast(key);
    if (totalCount.incrementAndGet() > TimeTravelConstant.MAX_IN_MEMORY_AUDIT_ENTRIES) {
      evictOldestRecord();
    }
  }

  @Override
  public List<EntityAuditRecordDto> findAuditRecords(
      final String entityName, final UUID entityId) {
    if (Objects.isNull(entityName)) {
      return Collections.emptyList();
    }
    if (Objects.isNull(entityId)) {
      return Collections.emptyList();
    }
    final Deque<EntityAuditRecordDto> bucket =
        recordsByEntity.get(buildCompositeKey(entityName, entityId.toString()));
    if (Objects.isNull(bucket)) {
      return Collections.emptyList();
    }
    return Collections.unmodifiableList(new ArrayList<>(bucket));
  }

  /** Evicts the globally oldest audit entry and prunes empty entity buckets atomically. */
  public void evictOldestRecord() {
    final String oldestKey = insertionOrderKeys.pollFirst();
    if (Objects.isNull(oldestKey)) {
      return;
    }
    recordsByEntity.computeIfPresent(
        oldestKey,
        (ignored, bucket) -> {
          if (Objects.nonNull(bucket.pollFirst())) {
            totalCount.decrementAndGet();
          }
          if (bucket.isEmpty()) {
            return null;
          }
          return bucket;
        });
  }

  /** Builds a deterministic entity-and-id lookup key. */
  public String buildCompositeKey(final String entityName, final String entityId) {
    return entityName + CommonConstant.COLON_SEPARATOR + entityId;
  }
}
