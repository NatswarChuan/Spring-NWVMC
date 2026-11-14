package io.github.natswarchuan.core.service.impl;

import io.github.natswarchuan.common.constant.CacheConstant;
import io.github.natswarchuan.common.constant.LogConstant;
import io.github.natswarchuan.common.response.PageResponse;
import io.github.natswarchuan.common.dto.AggregateResponseDto;
import io.github.natswarchuan.common.dto.DynamicQueryRequestDto;
import io.github.natswarchuan.common.dto.EntityMetadataDto;
import io.github.natswarchuan.common.dto.GroupByAnalyticsDto;
import io.github.natswarchuan.module.event.helper.EntityEventPublisherHelper;
import io.github.natswarchuan.exception.custom.ResourceNotFoundException;
import io.github.natswarchuan.core.helper.DynamicJpaAnalyticsAndExportHelper;
import io.github.natswarchuan.core.helper.DynamicJpaBatchAndCloneHelper;
import io.github.natswarchuan.core.helper.DynamicJpaEnterpriseOperationsHelper;
import io.github.natswarchuan.core.helper.DynamicJpaExecutionHelper;
import io.github.natswarchuan.core.helper.DynamicJpaWorkflowHelper;
import io.github.natswarchuan.core.helper.EntityBusinessRuleEngineHelper;
import io.github.natswarchuan.core.helper.EntityMetadataIntrospectorHelper;
import io.github.natswarchuan.core.hook.EntityLifecycleHookRegistryHelper;
import io.github.natswarchuan.core.service.DynamicEntityCrudService;
import jakarta.persistence.EntityManager;
import jakarta.transaction.Transactional;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import io.github.natswarchuan.core.annotation.AutoService;
import io.github.natswarchuan.core.annotation.AutoCacheable;
import io.github.natswarchuan.core.annotation.AutoCacheEvict;

/**
 * Service implementation executing all CRUD and dynamic operations for {@link DynamicEntityCrudService}.
 *
 * @author NatswarChuan
 * @version 0.0.1
 * @since 2026-11-06
 */
@Slf4j
@AutoService
@RequiredArgsConstructor
@Transactional
public class DynamicEntityCrudServiceImpl implements DynamicEntityCrudService {

  private final EntityManager entityManager;
  private final DynamicJpaExecutionHelper jpaExecutionHelper;
  private final DynamicJpaEnterpriseOperationsHelper enterpriseOperationsHelper;
  private final DynamicJpaWorkflowHelper workflowHelper;
  private final DynamicJpaBatchAndCloneHelper batchAndCloneHelper;
  private final DynamicJpaAnalyticsAndExportHelper analyticsAndExportHelper;
  private final EntityBusinessRuleEngineHelper businessRuleEngineHelper;
  private final EntityMetadataIntrospectorHelper metadataIntrospectorHelper;
  private final EntityLifecycleHookRegistryHelper lifecycleHookRegistryHelper;
  private final EntityEventPublisherHelper eventPublisherHelper;

  /** {@inheritDoc} * @author NatswarChuan
  /** {@inheritDoc} */
  @Override
  public <E> PageResponse<E> findPage(final Class<E> entityClass, final DynamicQueryRequestDto queryRequest) {
    Objects.requireNonNull(entityClass);
    Objects.requireNonNull(queryRequest);
    log.info(LogConstant.START_ENTITY_OPERATION, LogConstant.OP_FIND_PAGE, entityClass.getSimpleName(), queryRequest.getPage());
    final PageResponse<E> result = jpaExecutionHelper.executePagedQuery(entityClass, queryRequest);
    log.info(LogConstant.FINISH_ENTITY_OPERATION, LogConstant.OP_FIND_PAGE, entityClass.getSimpleName());
    return result;
  }

  /** {@inheritDoc} */
  @Override
  public <E> PageResponse<E> findKeysetPage(final Class<E> entityClass, final DynamicQueryRequestDto queryRequest) {
    Objects.requireNonNull(entityClass);
    Objects.requireNonNull(queryRequest);
    log.info(LogConstant.START_ENTITY_OPERATION, LogConstant.OP_FIND_KEYSET_PAGE, entityClass.getSimpleName(), queryRequest.getAfterCursorId());
    final PageResponse<E> result = jpaExecutionHelper.executeKeysetQuery(entityClass, queryRequest);
    log.info(LogConstant.FINISH_ENTITY_OPERATION, LogConstant.OP_FIND_KEYSET_PAGE, entityClass.getSimpleName());
    return result;
  }

  /** {@inheritDoc} */
  @Override
  public <E> List<E> findAllMatching(final Class<E> entityClass, final DynamicQueryRequestDto queryRequest) {
    Objects.requireNonNull(entityClass);
    Objects.requireNonNull(queryRequest);
    log.info(LogConstant.START_ENTITY_OPERATION, LogConstant.OP_FIND_ALL_MATCHING, entityClass.getSimpleName(), queryRequest.getSortField());
    final List<E> results = jpaExecutionHelper.fetchMatchingRecords(entityClass, queryRequest, false);
    log.info(LogConstant.FINISH_ENTITY_OPERATION, LogConstant.OP_FIND_ALL_MATCHING, entityClass.getSimpleName());
    return results;
  }

  /** {@inheritDoc} */
  @Override
  public <E> long countMatching(final Class<E> entityClass, final DynamicQueryRequestDto queryRequest) {
    Objects.requireNonNull(entityClass);
    Objects.requireNonNull(queryRequest);
    log.info(LogConstant.START_ENTITY_OPERATION, LogConstant.OP_COUNT_MATCHING, entityClass.getSimpleName(), queryRequest.getFilters().size());
    final long total = jpaExecutionHelper.executeCountQuery(entityClass, queryRequest);
    log.info(LogConstant.FINISH_ENTITY_OPERATION, LogConstant.OP_COUNT_MATCHING, entityClass.getSimpleName());
    return total;
  }

  /** {@inheritDoc} */
  @Override
  public <E> boolean existsMatching(final Class<E> entityClass, final DynamicQueryRequestDto queryRequest) {
    Objects.requireNonNull(entityClass);
    Objects.requireNonNull(queryRequest);
    log.info(LogConstant.START_ENTITY_OPERATION, LogConstant.OP_EXISTS_MATCHING, entityClass.getSimpleName(), queryRequest.getFilters().size());
    final boolean exists = enterpriseOperationsHelper.executeExistsQuery(entityClass, queryRequest);
    log.info(LogConstant.FINISH_ENTITY_OPERATION, LogConstant.OP_EXISTS_MATCHING, entityClass.getSimpleName());
    return exists;
  }

  /** {@inheritDoc} */
  @Override
  public <E> AggregateResponseDto aggregateNumericField(final Class<E> entityClass, final String fieldPath, final DynamicQueryRequestDto queryRequest) {
    Objects.requireNonNull(entityClass);
    Objects.requireNonNull(queryRequest);
    log.info(LogConstant.START_ENTITY_OPERATION, LogConstant.OP_AGGREGATE_NUMERIC, entityClass.getSimpleName(), fieldPath);
    final AggregateResponseDto result = enterpriseOperationsHelper.executeNumericAggregation(entityClass, fieldPath, queryRequest);
    log.info(LogConstant.FINISH_ENTITY_OPERATION, LogConstant.OP_AGGREGATE_NUMERIC, entityClass.getSimpleName());
    return result;
  }

  /** {@inheritDoc} */
  @Override
  public <E> List<String> findDistinctValues(final Class<E> entityClass, final String fieldPath, final DynamicQueryRequestDto queryRequest) {
    Objects.requireNonNull(entityClass);
    Objects.requireNonNull(queryRequest);
    log.info(LogConstant.START_ENTITY_OPERATION, LogConstant.OP_FIND_DISTINCT, entityClass.getSimpleName(), fieldPath);
    final List<String> result = analyticsAndExportHelper.executeDistinctValuesQuery(entityClass, fieldPath, queryRequest);
    log.info(LogConstant.FINISH_ENTITY_OPERATION, LogConstant.OP_FIND_DISTINCT, entityClass.getSimpleName());
    return result;
  }

  /** {@inheritDoc} */
  @Override
  public <E> List<E> findTopRecords(final Class<E> entityClass, final String fieldPath, final DynamicQueryRequestDto queryRequest) {
    Objects.requireNonNull(entityClass);
    Objects.requireNonNull(queryRequest);
    log.info(LogConstant.START_ENTITY_OPERATION, LogConstant.OP_FIND_TOP, entityClass.getSimpleName(), fieldPath);
    final List<E> result = analyticsAndExportHelper.executeTopRecordsQuery(entityClass, fieldPath, queryRequest);
    log.info(LogConstant.FINISH_ENTITY_OPERATION, LogConstant.OP_FIND_TOP, entityClass.getSimpleName());
    return result;
  }

  /** {@inheritDoc} */
  @Override
  @AutoCacheable(value = CacheConstant.CACHE_ENTITY_BY_ID, key = CacheConstant.SPEL_KEY_ENTITY_BY_ID)
  public <E> E findById(final Class<E> entityClass, final UUID id) {
    Objects.requireNonNull(entityClass);
    Objects.requireNonNull(id);
    log.info(LogConstant.START_ENTITY_OPERATION, LogConstant.OP_FIND_BY_ID, entityClass.getSimpleName(), id);
    final E found = jpaExecutionHelper.findByIdWithEagerRelations(entityClass, id).orElseThrow(() -> new ResourceNotFoundException(entityClass.getSimpleName(), id.toString()));
    log.info(LogConstant.FINISH_ENTITY_OPERATION, LogConstant.OP_FIND_BY_ID, entityClass.getSimpleName());
    return found;
  }

  /** {@inheritDoc} */
  @Override
  @Transactional(rollbackOn = Exception.class)
  @AutoCacheEvict(value = CacheConstant.CACHE_ENTITY_BY_ID, allEntries = true)
  public <E> E create(final Class<E> entityClass, final E payload) {
    Objects.requireNonNull(entityClass);
    Objects.requireNonNull(payload);
    log.info(LogConstant.START_ENTITY_OPERATION, LogConstant.OP_CREATE, entityClass.getSimpleName(), entityClass.getName());
    lifecycleHookRegistryHelper.executeBeforeCreate(entityClass, payload);
    businessRuleEngineHelper.prepareAndValidateBeforeCreate(entityClass, payload);
    final E merged = entityManager.merge(payload);
    entityManager.flush();
    lifecycleHookRegistryHelper.executeAfterCreate(entityClass, merged);
    eventPublisherHelper.publishCreated(merged, entityClass);
    log.info(LogConstant.FINISH_ENTITY_OPERATION, LogConstant.OP_CREATE, entityClass.getSimpleName());
    return merged;
  }

  /** {@inheritDoc} */
  @Override
  @Transactional(rollbackOn = Exception.class)
  @AutoCacheEvict(value = CacheConstant.CACHE_ENTITY_BY_ID, allEntries = true)
  public <E> List<E> createBatch(final Class<E> entityClass, final List<E> payloads) {
    Objects.requireNonNull(entityClass);
    Objects.requireNonNull(payloads);
    log.info(LogConstant.START_ENTITY_OPERATION, LogConstant.OP_CREATE_BATCH, entityClass.getSimpleName(), payloads.size());
    final List<E> savedRecords = new ArrayList<>();
    for (final E item : payloads) {
      businessRuleEngineHelper.prepareAndValidateBeforeCreate(entityClass, item);
      savedRecords.add(entityManager.merge(item));
    }
    entityManager.flush();
    log.info(LogConstant.FINISH_ENTITY_OPERATION, LogConstant.OP_CREATE_BATCH, entityClass.getSimpleName());
    return savedRecords;
  }

  /** {@inheritDoc} */
  @Override
  @Transactional(rollbackOn = Exception.class)
  @AutoCacheEvict(value = CacheConstant.CACHE_ENTITY_BY_ID, allEntries = true)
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
  @Transactional(rollbackOn = Exception.class)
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
  @Transactional(rollbackOn = Exception.class)
  @AutoCacheEvict(value = CacheConstant.CACHE_ENTITY_BY_ID, allEntries = true)
  public <E> E update(final Class<E> entityClass, final UUID id, final E payload) {
    Objects.requireNonNull(entityClass);
    Objects.requireNonNull(id);
    Objects.requireNonNull(payload);
    log.info(LogConstant.START_ENTITY_OPERATION, LogConstant.OP_UPDATE, entityClass.getSimpleName(), id);
    final E existing = jpaExecutionHelper.findByIdWithEagerRelations(entityClass, id).orElseThrow(() -> new ResourceNotFoundException(entityClass.getSimpleName(), id.toString()));
    lifecycleHookRegistryHelper.executeBeforeUpdate(entityClass, existing, payload);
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
  @Transactional(rollbackOn = Exception.class)
  @AutoCacheEvict(value = CacheConstant.CACHE_ENTITY_BY_ID, allEntries = true)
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
  @Transactional(rollbackOn = Exception.class)
  @AutoCacheEvict(value = CacheConstant.CACHE_ENTITY_BY_ID, allEntries = true)
  public <E> void deleteBatch(final Class<E> entityClass, final List<UUID> ids) {
    Objects.requireNonNull(entityClass);
    Objects.requireNonNull(ids);
    log.info(LogConstant.START_ENTITY_OPERATION, LogConstant.OP_DELETE_BATCH, entityClass.getSimpleName(), ids.size());
    enterpriseOperationsHelper.executeBatchDelete(entityClass, ids);
    log.info(LogConstant.FINISH_ENTITY_OPERATION, LogConstant.OP_DELETE_BATCH, entityClass.getSimpleName());
  }

  /** {@inheritDoc} */
  @Override
  @Transactional(rollbackOn = Exception.class)
  @AutoCacheEvict(value = CacheConstant.CACHE_ENTITY_BY_ID, allEntries = true)
  public <E> E restoreById(final Class<E> entityClass, final UUID id) {
    Objects.requireNonNull(entityClass);
    Objects.requireNonNull(id);
    log.info(LogConstant.START_ENTITY_OPERATION, LogConstant.OP_RESTORE_BY_ID, entityClass.getSimpleName(), id);
    final E restored = enterpriseOperationsHelper.executeRestoreById(entityClass, id);
    log.info(LogConstant.FINISH_ENTITY_OPERATION, LogConstant.OP_RESTORE_BY_ID, entityClass.getSimpleName());
    return restored;
  }

  /** {@inheritDoc} */
  @Override
  public <E, R, A> R executeDerivedQuery(final Class<E> entityClass, final String methodName, final A args) {
    Objects.requireNonNull(entityClass);
    Objects.requireNonNull(methodName);
    log.info(LogConstant.START_ENTITY_OPERATION, LogConstant.OP_EXECUTE_DERIVED_QUERY, entityClass.getSimpleName(), methodName);
    final R result = enterpriseOperationsHelper.executeDerivedControllerQuery(entityClass, methodName, args);
    log.info(LogConstant.FINISH_ENTITY_OPERATION, LogConstant.OP_EXECUTE_DERIVED_QUERY, entityClass.getSimpleName());
    return result;
  }

  /** {@inheritDoc} */
  @Override
  @Transactional(rollbackOn = Exception.class)
  @AutoCacheEvict(value = CacheConstant.CACHE_ENTITY_BY_ID, allEntries = true)
  public <E, A> E executeBusinessAction(final Class<E> entityClass, final Method method, final A[] args) {
    Objects.requireNonNull(entityClass);
    Objects.requireNonNull(method);
    log.info(LogConstant.START_ENTITY_OPERATION, LogConstant.OP_EXECUTE_BUSINESS_ACTION, entityClass.getSimpleName(), method.getName());
    final E updated = workflowHelper.executeDeclarativeBusinessAction(entityClass, method, args);
    log.info(LogConstant.FINISH_ENTITY_OPERATION, LogConstant.OP_EXECUTE_BUSINESS_ACTION, entityClass.getSimpleName());
    return updated;
  }

  /** {@inheritDoc} */
  @Override
  @Transactional(rollbackOn = Exception.class)
  @AutoCacheEvict(value = CacheConstant.CACHE_ENTITY_BY_ID, allEntries = true)
  public <E> E transitionState(final Class<E> entityClass, final UUID id, final String targetState) {
    Objects.requireNonNull(entityClass);
    Objects.requireNonNull(id);
    log.info(LogConstant.START_ENTITY_OPERATION, LogConstant.OP_TRANSITION_STATE, entityClass.getSimpleName(), targetState);
    final E updated = workflowHelper.executeStateTransition(entityClass, id, targetState);
    log.info(LogConstant.FINISH_ENTITY_OPERATION, LogConstant.OP_TRANSITION_STATE, entityClass.getSimpleName());
    return updated;
  }

  /** {@inheritDoc} */
  @Override
  @Transactional(rollbackOn = Exception.class)
  @AutoCacheEvict(value = CacheConstant.CACHE_ENTITY_BY_ID, allEntries = true)
  public <E> E adjustNumericField(final Class<E> entityClass, final UUID id, final Map<String, String> queryParams) {
    Objects.requireNonNull(entityClass);
    Objects.requireNonNull(id);
    log.info(LogConstant.START_ENTITY_OPERATION, LogConstant.OP_ADJUST_NUMERIC_FIELD, entityClass.getSimpleName(), id);
    final E updated = workflowHelper.executeNumericAdjustment(entityClass, id, queryParams);
    log.info(LogConstant.FINISH_ENTITY_OPERATION, LogConstant.OP_ADJUST_NUMERIC_FIELD, entityClass.getSimpleName());
    return updated;
  }

  /** {@inheritDoc} */
  @Override
  @Transactional(rollbackOn = Exception.class)
  @AutoCacheEvict(value = CacheConstant.CACHE_ENTITY_BY_ID, allEntries = true)
  public <E> List<E> updateBatchByFilter(final Class<E> entityClass, final DynamicQueryRequestDto queryRequest, final E patchPayload) {
    Objects.requireNonNull(entityClass);
    Objects.requireNonNull(queryRequest);
    log.info(LogConstant.START_ENTITY_OPERATION, LogConstant.OP_UPDATE_BATCH_BY_FILTER, entityClass.getSimpleName(), queryRequest.getFilters().size());
    final List<E> updated = batchAndCloneHelper.executeBatchUpdateByFilter(entityClass, queryRequest, patchPayload);
    log.info(LogConstant.FINISH_ENTITY_OPERATION, LogConstant.OP_UPDATE_BATCH_BY_FILTER, entityClass.getSimpleName());
    return updated;
  }

  /** {@inheritDoc} */
  @Override
  @Transactional(rollbackOn = Exception.class)
  @AutoCacheEvict(value = CacheConstant.CACHE_ENTITY_BY_ID, allEntries = true)
  public <E> E cloneEntity(final Class<E> entityClass, final UUID sourceId) {
    Objects.requireNonNull(entityClass);
    Objects.requireNonNull(sourceId);
    log.info(LogConstant.START_ENTITY_OPERATION, LogConstant.OP_CLONE_ENTITY, entityClass.getSimpleName(), sourceId);
    final E cloned = batchAndCloneHelper.executeCloneEntity(entityClass, sourceId);
    log.info(LogConstant.FINISH_ENTITY_OPERATION, LogConstant.OP_CLONE_ENTITY, entityClass.getSimpleName());
    return cloned;
  }

  /** {@inheritDoc} */
  @Override
  public <E> List<GroupByAnalyticsDto> groupByAnalytics(final Class<E> entityClass, final DynamicQueryRequestDto queryRequest, final Map<String, String> queryParams) {
    Objects.requireNonNull(entityClass);
    Objects.requireNonNull(queryRequest);
    log.info(LogConstant.START_ENTITY_OPERATION, LogConstant.OP_GROUP_BY_ANALYTICS, entityClass.getSimpleName(), queryParams);
    final List<GroupByAnalyticsDto> result = analyticsAndExportHelper.executeGroupByAnalytics(entityClass, queryRequest, queryParams);
    log.info(LogConstant.FINISH_ENTITY_OPERATION, LogConstant.OP_GROUP_BY_ANALYTICS, entityClass.getSimpleName());
    return result;
  }

  /** {@inheritDoc} */
  @Override
  public <E> String exportCsv(final Class<E> entityClass, final DynamicQueryRequestDto queryRequest) {
    Objects.requireNonNull(entityClass);
    Objects.requireNonNull(queryRequest);
    log.info(LogConstant.START_ENTITY_OPERATION, LogConstant.OP_EXPORT_CSV, entityClass.getSimpleName(), queryRequest.getSortField());
    final String csv = analyticsAndExportHelper.executeCsvExport(entityClass, queryRequest);
    log.info(LogConstant.FINISH_ENTITY_OPERATION, LogConstant.OP_EXPORT_CSV, entityClass.getSimpleName());
    return csv;
  }

  /** {@inheritDoc} */
  @Override
  @AutoCacheable(value = CacheConstant.CACHE_ENTITY_METADATA, key = CacheConstant.SPEL_KEY_ENTITY_NAME)
  public <E> EntityMetadataDto getEntityMetadata(final Class<E> entityClass) {
    Objects.requireNonNull(entityClass);
    log.info(LogConstant.START_ENTITY_OPERATION, LogConstant.OP_GET_ENTITY_METADATA, entityClass.getSimpleName(), entityClass.getName());
    final EntityMetadataDto metadata = metadataIntrospectorHelper.extractEntityMetadata(entityClass);
    log.info(LogConstant.FINISH_ENTITY_OPERATION, LogConstant.OP_GET_ENTITY_METADATA, entityClass.getSimpleName());
    return metadata;
  }
}
