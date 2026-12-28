package io.github.natswarchuan.core.service.impl;

import io.github.natswarchuan.common.constant.CacheConstant;
import io.github.natswarchuan.common.constant.LogConstant;
import io.github.natswarchuan.common.dto.DynamicQueryRequestDto;
import io.github.natswarchuan.common.dto.JsonPatchOperationDto;
import io.github.natswarchuan.common.response.PageResponse;
import io.github.natswarchuan.core.annotation.AutoCacheEvict;
import io.github.natswarchuan.core.annotation.AutoCacheable;
import io.github.natswarchuan.core.annotation.AutoService;
import io.github.natswarchuan.core.helper.DynamicJpaBatchAndCloneHelper;
import io.github.natswarchuan.core.helper.DynamicJpaEnterpriseOperationsHelper;
import io.github.natswarchuan.core.helper.DynamicJpaExecutionHelper;
import io.github.natswarchuan.core.helper.DynamicJpaPatchHelper;
import io.github.natswarchuan.core.helper.EntityBusinessRuleEngineHelper;
import io.github.natswarchuan.core.hook.helper.EntityLifecycleHookRegistryHelper;
import io.github.natswarchuan.core.service.DynamicEntityCrudService;
import io.github.natswarchuan.module.security.util.FieldDetachedCopyUtil;
import io.github.natswarchuan.exception.ResourceNotFoundException;
import io.github.natswarchuan.module.event.helper.EntityEventPublisherHelper;
import jakarta.persistence.EntityManager;
import org.springframework.transaction.annotation.Transactional;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

/**
 * Service implementation executing core CRUD, upsert, pagination, soft-delete, and restoration
 * operations for {@link DynamicEntityCrudService}.
 *
 * @author NatswarChuan
 * @version 0.0.1
 * @since 2026-11-06
 */
@Slf4j
@AutoService
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class DynamicEntityCrudServiceImpl implements DynamicEntityCrudService {

  private final EntityManager entityManager;
  private final DynamicJpaExecutionHelper jpaExecutionHelper;
  private final DynamicJpaEnterpriseOperationsHelper enterpriseOperationsHelper;
  private final DynamicJpaBatchAndCloneHelper batchAndCloneHelper;
  private final EntityBusinessRuleEngineHelper businessRuleEngineHelper;
  private final EntityLifecycleHookRegistryHelper lifecycleHookRegistryHelper;
  private final EntityEventPublisherHelper eventPublisherHelper;
  private final DynamicJpaPatchHelper jpaPatchHelper;

  /** {@inheritDoc} */
  @Override
  public <E> PageResponse<E> findPage(
      final Class<E> entityClass, final DynamicQueryRequestDto queryRequest) {
    Objects.requireNonNull(entityClass);
    Objects.requireNonNull(queryRequest);
    log.info(LogConstant.START_ENTITY_OPERATION,
        LogConstant.OP_FIND_PAGE, entityClass.getSimpleName(), queryRequest.getPage());
    final PageResponse<E> result = jpaExecutionHelper.executePagedQuery(entityClass, queryRequest);
    log.info(LogConstant.FINISH_ENTITY_OPERATION, LogConstant.OP_FIND_PAGE, entityClass.getSimpleName());
    return result;
  }
  /** {@inheritDoc} */
  @Override
  public <E> PageResponse<E> findKeysetPage(
      final Class<E> entityClass, final DynamicQueryRequestDto queryRequest) {
    Objects.requireNonNull(entityClass);
    Objects.requireNonNull(queryRequest);
    log.info(LogConstant.START_ENTITY_OPERATION, LogConstant.OP_FIND_KEYSET_PAGE, entityClass.getSimpleName(), queryRequest.getAfterCursorId());
    final PageResponse<E> result = jpaExecutionHelper.executeKeysetQuery(entityClass, queryRequest);
    log.info(LogConstant.FINISH_ENTITY_OPERATION, LogConstant.OP_FIND_KEYSET_PAGE, entityClass.getSimpleName());
    return result;
  }
  /** {@inheritDoc} */
  @Override
  public <E> List<E> findAllMatching(
      final Class<E> entityClass, final DynamicQueryRequestDto queryRequest) {
    Objects.requireNonNull(entityClass);
    Objects.requireNonNull(queryRequest);
    log.info(LogConstant.START_ENTITY_OPERATION, LogConstant.OP_FIND_ALL_MATCHING, entityClass.getSimpleName(), queryRequest.getSortField());
    final List<E> results = jpaExecutionHelper.fetchMatchingRecords(entityClass, queryRequest, false);
    log.info(LogConstant.FINISH_ENTITY_OPERATION, LogConstant.OP_FIND_ALL_MATCHING, entityClass.getSimpleName());
    return results;
  }
  /** {@inheritDoc} */
  @Override
  public <E> long countMatching(
      final Class<E> entityClass, final DynamicQueryRequestDto queryRequest) {
    Objects.requireNonNull(entityClass);
    Objects.requireNonNull(queryRequest);
    log.info(LogConstant.START_ENTITY_OPERATION, LogConstant.OP_COUNT_MATCHING, entityClass.getSimpleName(), queryRequest.getFilters().size());
    final long total = jpaExecutionHelper.executeCountQuery(entityClass, queryRequest);
    log.info(LogConstant.FINISH_ENTITY_OPERATION, LogConstant.OP_COUNT_MATCHING, entityClass.getSimpleName());
    return total;
  }
  /** {@inheritDoc} */
  @Override
  public <E> boolean existsMatching(
      final Class<E> entityClass, final DynamicQueryRequestDto queryRequest) {
    Objects.requireNonNull(entityClass);
    Objects.requireNonNull(queryRequest);
    log.info(LogConstant.START_ENTITY_OPERATION, LogConstant.OP_EXISTS_MATCHING, entityClass.getSimpleName(), queryRequest.getFilters().size());
    final boolean exists = enterpriseOperationsHelper.executeExistsQuery(entityClass, queryRequest);
    log.info(LogConstant.FINISH_ENTITY_OPERATION, LogConstant.OP_EXISTS_MATCHING, entityClass.getSimpleName());
    return exists;
  }

  /** {@inheritDoc} */
  @Override
  @AutoCacheable(value = CacheConstant.CACHE_ENTITY_BY_ID, key = CacheConstant.SPEL_KEY_ENTITY_BY_ID)
  public <E> E findById(final Class<E> entityClass, final UUID id) {
    Objects.requireNonNull(entityClass);
    Objects.requireNonNull(id);
    log.info(LogConstant.START_ENTITY_OPERATION, LogConstant.OP_FIND_BY_ID, entityClass.getSimpleName(), id);
    final E found = jpaExecutionHelper.findByIdWithEagerRelations(entityClass, id)
        .orElseThrow(() -> new ResourceNotFoundException(entityClass.getSimpleName(), id.toString()));
    log.info(LogConstant.FINISH_ENTITY_OPERATION, LogConstant.OP_FIND_BY_ID, entityClass.getSimpleName());
    return FieldDetachedCopyUtil.createDetachedCopy(found);
  }

  /** {@inheritDoc} */
  @Override
  public <E> E findById(final Class<E> entityClass, final UUID id, final List<String> expandRelations) {
    Objects.requireNonNull(entityClass);
    Objects.requireNonNull(id);
    log.info(LogConstant.START_ENTITY_OPERATION, LogConstant.OP_FIND_BY_ID, entityClass.getSimpleName(), id);
    final E found = jpaExecutionHelper.findByIdWithEagerRelations(entityClass, id, expandRelations)
        .orElseThrow(() -> new ResourceNotFoundException(entityClass.getSimpleName(), id.toString()));
    log.info(LogConstant.FINISH_ENTITY_OPERATION, LogConstant.OP_FIND_BY_ID, entityClass.getSimpleName());
    return FieldDetachedCopyUtil.createDetachedCopy(found);
  }

  /** {@inheritDoc} */
  @Override
  @Transactional(rollbackFor = Exception.class)
  @AutoCacheEvict(
      value = CacheConstant.CACHE_ENTITY_BY_ID,
      key = CacheConstant.SPEL_KEY_ENTITY_UPSERT,
      allEntries = false)
  public <E> E create(final Class<E> entityClass, final E payload) {
    Objects.requireNonNull(entityClass);
    Objects.requireNonNull(payload);
    log.info(LogConstant.START_ENTITY_OPERATION,
        LogConstant.OP_CREATE, entityClass.getSimpleName(), entityClass.getName());
    lifecycleHookRegistryHelper.executeBeforeCreate(entityClass, payload);
    jpaExecutionHelper.resolveSingularEntityReferences(entityClass, payload);
    businessRuleEngineHelper.prepareAndValidateBeforeCreate(entityClass, payload);
    entityManager.persist(payload);
    entityManager.flush();
    lifecycleHookRegistryHelper.executeAfterCreate(entityClass, payload);
    eventPublisherHelper.publishCreated(payload, entityClass);
    log.info(LogConstant.FINISH_ENTITY_OPERATION, LogConstant.OP_CREATE, entityClass.getSimpleName());
    return payload;
  }

  /** {@inheritDoc} */
  @Override
  @Transactional(rollbackFor = Exception.class)
  @AutoCacheEvict(value = CacheConstant.CACHE_ENTITY_BY_ID, allEntries = true)
  public <E> List<E> createBatch(final Class<E> entityClass, final List<E> payloads) {
    Objects.requireNonNull(entityClass);
    Objects.requireNonNull(payloads);
    log.info(LogConstant.START_ENTITY_OPERATION, LogConstant.OP_CREATE_BATCH, entityClass.getSimpleName(), payloads.size());
    final List<E> savedRecords = new ArrayList<>();
    for (final E item : payloads) {
      jpaExecutionHelper.resolveSingularEntityReferences(entityClass, item);
      businessRuleEngineHelper.prepareAndValidateBeforeCreate(entityClass, item);
      entityManager.persist(item);
      savedRecords.add(item);
    }
    entityManager.flush();
    eventPublisherHelper.publishBatchCreated(savedRecords, entityClass);
    log.info(LogConstant.FINISH_ENTITY_OPERATION, LogConstant.OP_CREATE_BATCH, entityClass.getSimpleName());
    return savedRecords;
  }

  /** {@inheritDoc} */
  @Override
  @Transactional(rollbackFor = Exception.class)
  @AutoCacheEvict(value = CacheConstant.CACHE_ENTITY_BY_ID, key = CacheConstant.SPEL_KEY_ENTITY_UPSERT, allEntries = false)
  public <E> E upsert(final Class<E> entityClass, final E payload) {
    Objects.requireNonNull(entityClass);
    Objects.requireNonNull(payload);
    log.info(LogConstant.START_ENTITY_OPERATION, LogConstant.OP_UPSERT, entityClass.getSimpleName(), entityClass.getName());
    final E upserted = batchAndCloneHelper.executeUpsert(entityClass, payload);
    log.info(LogConstant.FINISH_ENTITY_OPERATION, LogConstant.OP_UPSERT, entityClass.getSimpleName());
    return upserted;
  }

  /** {@inheritDoc} */
  @Override
  @Transactional(rollbackFor = Exception.class)
  @AutoCacheEvict(value = CacheConstant.CACHE_ENTITY_BY_ID, allEntries = true)
  public <E> List<E> upsertBatch(final Class<E> entityClass, final List<E> payloads) {
    Objects.requireNonNull(entityClass);
    Objects.requireNonNull(payloads);
    log.info(LogConstant.START_ENTITY_OPERATION, LogConstant.OP_UPSERT_BATCH, entityClass.getSimpleName(), payloads.size());
    final List<E> upserted = batchAndCloneHelper.executeUpsertBatch(entityClass, payloads);
    log.info(LogConstant.FINISH_ENTITY_OPERATION, LogConstant.OP_UPSERT_BATCH, entityClass.getSimpleName());
    return upserted;
  }

  /** {@inheritDoc} */
  @Override
  @Transactional(rollbackFor = Exception.class)
  @AutoCacheEvict(value = CacheConstant.CACHE_ENTITY_BY_ID, key = CacheConstant.SPEL_KEY_ENTITY_BY_ID, allEntries = false)
  public <E> E update(final Class<E> entityClass, final UUID id, final E payload) {
    Objects.requireNonNull(entityClass);
    Objects.requireNonNull(id);
    Objects.requireNonNull(payload);
    log.info(LogConstant.START_ENTITY_OPERATION, LogConstant.OP_UPDATE, entityClass.getSimpleName(), id);
    final E existing = jpaExecutionHelper.findByIdWithEagerRelations(entityClass, id)
        .orElseThrow(() -> new ResourceNotFoundException(entityClass.getSimpleName(), id.toString()));
    lifecycleHookRegistryHelper.executeBeforeUpdate(entityClass, existing, payload);
    jpaExecutionHelper.resolveSingularEntityReferences(entityClass, payload);
    businessRuleEngineHelper.prepareAndValidateBeforeUpdate(entityClass, existing, payload);
    final E saved = entityManager.merge(existing);
    entityManager.flush();
    lifecycleHookRegistryHelper.executeAfterUpdate(entityClass, saved);
    eventPublisherHelper.publishUpdated(saved, entityClass);
    log.info(LogConstant.FINISH_ENTITY_OPERATION, LogConstant.OP_UPDATE, entityClass.getSimpleName());
    return saved;
  }

  /** {@inheritDoc} */
  @Override
  @Transactional(rollbackFor = Exception.class)
  @AutoCacheEvict(value = CacheConstant.CACHE_ENTITY_BY_ID, key = CacheConstant.SPEL_KEY_ENTITY_BY_ID, allEntries = false)
  public <E> E applyJsonPatch(
      final Class<E> entityClass, final UUID id, final List<JsonPatchOperationDto> operations) {
    Objects.requireNonNull(entityClass);
    Objects.requireNonNull(id);
    Objects.requireNonNull(operations);
    log.info(LogConstant.START_ENTITY_OPERATION, LogConstant.OP_UPDATE, entityClass.getSimpleName(), id);
    final E patched = jpaPatchHelper.executeAtomicJsonPatch(entityClass, id, operations);
    if (Objects.nonNull(eventPublisherHelper)) {
      eventPublisherHelper.publishUpdated(patched, entityClass);
    }
    log.info(LogConstant.FINISH_ENTITY_OPERATION, LogConstant.OP_UPDATE, entityClass.getSimpleName());
    return patched;
  }

  /** {@inheritDoc} */
  @Override
  @Transactional(rollbackFor = Exception.class)
  @AutoCacheEvict(value = CacheConstant.CACHE_ENTITY_BY_ID, key = CacheConstant.SPEL_KEY_ENTITY_BY_ID, allEntries = false)
  public <E> void deleteById(final Class<E> entityClass, final UUID id) {
    Objects.requireNonNull(entityClass);
    Objects.requireNonNull(id);
    log.info(LogConstant.START_ENTITY_OPERATION, LogConstant.OP_DELETE_BY_ID, entityClass.getSimpleName(), id);
    final Optional<E> existing = jpaExecutionHelper.findByIdWithEagerRelations(entityClass, id);
    if (existing.isPresent()) {
      lifecycleHookRegistryHelper.executeBeforeDelete(entityClass, existing.get());
    }
    enterpriseOperationsHelper.executeSoftOrHardDelete(entityClass, id);
    if (existing.isPresent()) {
      lifecycleHookRegistryHelper.executeAfterDelete(entityClass, existing.get());
      eventPublisherHelper.publishDeleted(existing.get(), entityClass);
    }
    log.info(LogConstant.FINISH_ENTITY_OPERATION, LogConstant.OP_DELETE_BY_ID, entityClass.getSimpleName());
  }

  /** {@inheritDoc} */
  @Override
  @Transactional(rollbackFor = Exception.class)
  @AutoCacheEvict(value = CacheConstant.CACHE_ENTITY_BY_ID, allEntries = true)
  public <E> void deleteBatch(final Class<E> entityClass, final List<UUID> ids) {
    Objects.requireNonNull(entityClass);
    Objects.requireNonNull(ids);
    log.info(LogConstant.START_ENTITY_OPERATION, LogConstant.OP_DELETE_BATCH, entityClass.getSimpleName(), ids.size());
    enterpriseOperationsHelper.executeBatchDeleteWithHooks(
        entityClass,
        ids,
        io.github.natswarchuan.core.dto.DynamicBatchDeleteContextDto.builder()
            .jpaExecutionHelper(jpaExecutionHelper)
            .enterpriseOperationsHelper(enterpriseOperationsHelper)
            .hooks(lifecycleHookRegistryHelper)
            .publisher(eventPublisherHelper)
            .build());
    log.info(LogConstant.FINISH_ENTITY_OPERATION, LogConstant.OP_DELETE_BATCH, entityClass.getSimpleName());
  }

  /** {@inheritDoc} */
  @Override
  @Transactional(rollbackFor = Exception.class)
  @AutoCacheEvict(value = CacheConstant.CACHE_ENTITY_BY_ID, key = CacheConstant.SPEL_KEY_ENTITY_BY_ID, allEntries = false)
  public <E> E restoreById(final Class<E> entityClass, final UUID id) {
    Objects.requireNonNull(entityClass);
    Objects.requireNonNull(id);
    log.info(LogConstant.START_ENTITY_OPERATION, LogConstant.OP_RESTORE_BY_ID, entityClass.getSimpleName(), id);
    final E restored = enterpriseOperationsHelper.executeRestoreById(entityClass, id);
    log.info(LogConstant.FINISH_ENTITY_OPERATION, LogConstant.OP_RESTORE_BY_ID, entityClass.getSimpleName());
    return restored;
  }
}
