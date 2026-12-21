package io.github.natswarchuan.core.service.impl;

import io.github.natswarchuan.common.constant.CacheConstant;
import io.github.natswarchuan.common.constant.LogConstant;
import io.github.natswarchuan.common.dto.AggregateResponseDto;
import io.github.natswarchuan.common.dto.DynamicQueryRequestDto;
import io.github.natswarchuan.common.dto.EntityMetadataDto;
import io.github.natswarchuan.common.dto.GroupByAnalyticsDto;
import io.github.natswarchuan.core.annotation.AutoCacheEvict;
import io.github.natswarchuan.core.annotation.AutoService;
import io.github.natswarchuan.core.helper.DynamicJpaAnalyticsAndExportHelper;
import io.github.natswarchuan.core.helper.DynamicJpaBatchAndCloneHelper;
import io.github.natswarchuan.core.helper.DynamicJpaEnterpriseOperationsHelper;
import io.github.natswarchuan.core.helper.DynamicJpaWorkflowHelper;
import io.github.natswarchuan.core.helper.EntityMetadataIntrospectorHelper;
import io.github.natswarchuan.core.helper.EntityMetadataVisibilityHelper;
import io.github.natswarchuan.core.service.DynamicEntityAnalyticsWorkflowService;
import org.springframework.transaction.annotation.Transactional;
import java.lang.reflect.Method;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

/**
 * Service implementation executing enterprise analytics, metadata introspection, state workflows,
 * and bulk clone/update operations for {@link DynamicEntityAnalyticsWorkflowService}.
 *
 * @author NatswarChuan
 * @version 0.0.1
 * @since 2026-11-15
 */
@Slf4j
@AutoService
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class DynamicEntityAnalyticsWorkflowServiceImpl
    implements DynamicEntityAnalyticsWorkflowService {

  private final DynamicJpaEnterpriseOperationsHelper enterpriseOperationsHelper;
  private final DynamicJpaWorkflowHelper workflowHelper;
  private final DynamicJpaBatchAndCloneHelper batchAndCloneHelper;
  private final DynamicJpaAnalyticsAndExportHelper analyticsAndExportHelper;
  private final EntityMetadataIntrospectorHelper metadataIntrospectorHelper;
  private final EntityMetadataVisibilityHelper metadataVisibilityHelper;

  /** {@inheritDoc} */
  @Override
  public <E> AggregateResponseDto aggregateNumericField(
      final Class<E> entityClass, final String fieldPath, final DynamicQueryRequestDto queryRequest) {
    Objects.requireNonNull(entityClass);
    Objects.requireNonNull(queryRequest);
    log.info(
        LogConstant.START_ENTITY_OPERATION,
        LogConstant.OP_AGGREGATE_NUMERIC,
        entityClass.getSimpleName(),
        fieldPath);
    final AggregateResponseDto result =
        enterpriseOperationsHelper.executeNumericAggregation(entityClass, fieldPath, queryRequest);
    log.info(
        LogConstant.FINISH_ENTITY_OPERATION,
        LogConstant.OP_AGGREGATE_NUMERIC,
        entityClass.getSimpleName());
    return result;
  }

  /** {@inheritDoc} */
  @Override
  public <E> List<String> findDistinctValues(
      final Class<E> entityClass, final String fieldPath, final DynamicQueryRequestDto queryRequest) {
    Objects.requireNonNull(entityClass);
    Objects.requireNonNull(queryRequest);
    log.info(
        LogConstant.START_ENTITY_OPERATION,
        LogConstant.OP_FIND_DISTINCT,
        entityClass.getSimpleName(),
        fieldPath);
    final List<String> result =
        analyticsAndExportHelper.executeDistinctValuesQuery(entityClass, fieldPath, queryRequest);
    log.info(
        LogConstant.FINISH_ENTITY_OPERATION,
        LogConstant.OP_FIND_DISTINCT,
        entityClass.getSimpleName());
    return result;
  }

  /** {@inheritDoc} */
  @Override
  public <E> List<E> findTopRecords(
      final Class<E> entityClass, final String fieldPath, final DynamicQueryRequestDto queryRequest) {
    Objects.requireNonNull(entityClass);
    Objects.requireNonNull(queryRequest);
    log.info(
        LogConstant.START_ENTITY_OPERATION,
        LogConstant.OP_FIND_TOP,
        entityClass.getSimpleName(),
        fieldPath);
    final List<E> result =
        analyticsAndExportHelper.executeTopRecordsQuery(entityClass, fieldPath, queryRequest);
    log.info(
        LogConstant.FINISH_ENTITY_OPERATION,
        LogConstant.OP_FIND_TOP,
        entityClass.getSimpleName());
    return result;
  }

  /** {@inheritDoc} */
  @Override
  public <E, R, A> R executeDerivedQuery(
      final Class<E> entityClass, final String methodName, final A args) {
    Objects.requireNonNull(entityClass);
    Objects.requireNonNull(methodName);
    log.info(
        LogConstant.START_ENTITY_OPERATION,
        LogConstant.OP_EXECUTE_DERIVED_QUERY,
        entityClass.getSimpleName(),
        methodName);
    final R result =
        enterpriseOperationsHelper.executeDerivedControllerQuery(entityClass, methodName, args);
    log.info(
        LogConstant.FINISH_ENTITY_OPERATION,
        LogConstant.OP_EXECUTE_DERIVED_QUERY,
        entityClass.getSimpleName());
    return result;
  }

  /** {@inheritDoc} */
  @Override
  @Transactional(rollbackFor = Exception.class)
  @AutoCacheEvict(value = CacheConstant.CACHE_ENTITY_BY_ID, allEntries = true)
  public <E, A> E executeBusinessAction(
      final Class<E> entityClass, final Method method, final A[] args) {
    Objects.requireNonNull(entityClass);
    Objects.requireNonNull(method);
    log.info(
        LogConstant.START_ENTITY_OPERATION,
        LogConstant.OP_EXECUTE_BUSINESS_ACTION,
        entityClass.getSimpleName(),
        method.getName());
    final E updated = workflowHelper.executeDeclarativeBusinessAction(entityClass, method, args);
    log.info(
        LogConstant.FINISH_ENTITY_OPERATION,
        LogConstant.OP_EXECUTE_BUSINESS_ACTION,
        entityClass.getSimpleName());
    return updated;
  }

  /** {@inheritDoc} */
  @Override
  @Transactional(rollbackFor = Exception.class)
  @AutoCacheEvict(
      value = CacheConstant.CACHE_ENTITY_BY_ID,
      key = CacheConstant.SPEL_KEY_ENTITY_BY_ID,
      allEntries = false)
  public <E> E transitionState(
      final Class<E> entityClass, final UUID id, final String targetState) {
    Objects.requireNonNull(entityClass);
    Objects.requireNonNull(id);
    log.info(
        LogConstant.START_ENTITY_OPERATION,
        LogConstant.OP_TRANSITION_STATE,
        entityClass.getSimpleName(),
        targetState);
    final E updated = workflowHelper.executeStateTransition(entityClass, id, targetState);
    log.info(
        LogConstant.FINISH_ENTITY_OPERATION,
        LogConstant.OP_TRANSITION_STATE,
        entityClass.getSimpleName());
    return updated;
  }

  /** {@inheritDoc} */
  @Override
  @Transactional(rollbackFor = Exception.class)
  @AutoCacheEvict(
      value = CacheConstant.CACHE_ENTITY_BY_ID,
      key = CacheConstant.SPEL_KEY_ENTITY_BY_ID,
      allEntries = false)
  public <E> E adjustNumericField(
      final Class<E> entityClass, final UUID id, final Map<String, String> queryParams) {
    Objects.requireNonNull(entityClass);
    Objects.requireNonNull(id);
    log.info(
        LogConstant.START_ENTITY_OPERATION,
        LogConstant.OP_ADJUST_NUMERIC_FIELD,
        entityClass.getSimpleName(),
        id);
    final E updated = workflowHelper.executeNumericAdjustment(entityClass, id, queryParams);
    log.info(
        LogConstant.FINISH_ENTITY_OPERATION,
        LogConstant.OP_ADJUST_NUMERIC_FIELD,
        entityClass.getSimpleName());
    return updated;
  }

  /** {@inheritDoc} */
  @Override
  @Transactional(rollbackFor = Exception.class)
  @AutoCacheEvict(value = CacheConstant.CACHE_ENTITY_BY_ID, allEntries = true)
  public <E> List<E> updateBatchByFilter(
      final Class<E> entityClass, final DynamicQueryRequestDto queryRequest, final E patchPayload) {
    Objects.requireNonNull(entityClass);
    Objects.requireNonNull(queryRequest);
    log.info(
        LogConstant.START_ENTITY_OPERATION,
        LogConstant.OP_UPDATE_BATCH_BY_FILTER,
        entityClass.getSimpleName(),
        queryRequest.getFilters().size());
    final List<E> updated =
        batchAndCloneHelper.executeBatchUpdateByFilter(entityClass, queryRequest, patchPayload);
    log.info(
        LogConstant.FINISH_ENTITY_OPERATION,
        LogConstant.OP_UPDATE_BATCH_BY_FILTER,
        entityClass.getSimpleName());
    return updated;
  }

  /** {@inheritDoc} */
  @Override
  @Transactional(rollbackFor = Exception.class)
  public <E> E cloneEntity(final Class<E> entityClass, final UUID sourceId) {
    Objects.requireNonNull(entityClass);
    Objects.requireNonNull(sourceId);
    log.info(
        LogConstant.START_ENTITY_OPERATION,
        LogConstant.OP_CLONE_ENTITY,
        entityClass.getSimpleName(),
        sourceId);
    final E cloned = batchAndCloneHelper.executeCloneEntity(entityClass, sourceId);
    log.info(
        LogConstant.FINISH_ENTITY_OPERATION,
        LogConstant.OP_CLONE_ENTITY,
        entityClass.getSimpleName());
    return cloned;
  }

  /** {@inheritDoc} */
  @Override
  public <E> List<GroupByAnalyticsDto> groupByAnalytics(
      final Class<E> entityClass,
      final DynamicQueryRequestDto queryRequest,
      final Map<String, String> queryParams) {
    Objects.requireNonNull(entityClass);
    Objects.requireNonNull(queryRequest);
    log.info(
        LogConstant.START_ENTITY_OPERATION,
        LogConstant.OP_GROUP_BY_ANALYTICS,
        entityClass.getSimpleName(),
        queryParams);
    final List<GroupByAnalyticsDto> result =
        analyticsAndExportHelper.executeGroupByAnalytics(entityClass, queryRequest, queryParams);
    log.info(
        LogConstant.FINISH_ENTITY_OPERATION,
        LogConstant.OP_GROUP_BY_ANALYTICS,
        entityClass.getSimpleName());
    return result;
  }

  /** {@inheritDoc} */
  @Override
  public <E> String exportCsv(final Class<E> entityClass, final DynamicQueryRequestDto queryRequest) {
    Objects.requireNonNull(entityClass);
    Objects.requireNonNull(queryRequest);
    log.info(
        LogConstant.START_ENTITY_OPERATION,
        LogConstant.OP_EXPORT_CSV,
        entityClass.getSimpleName(),
        queryRequest.getSortField());
    final String csv = analyticsAndExportHelper.executeCsvExport(entityClass, queryRequest);
    log.info(
        LogConstant.FINISH_ENTITY_OPERATION,
        LogConstant.OP_EXPORT_CSV,
        entityClass.getSimpleName());
    return csv;
  }

  /** {@inheritDoc} */
  @Override
  public <E> EntityMetadataDto getEntityMetadata(final Class<E> entityClass) {
    Objects.requireNonNull(entityClass);
    log.info(
        LogConstant.START_ENTITY_OPERATION,
        LogConstant.OP_GET_ENTITY_METADATA,
        entityClass.getSimpleName(),
        entityClass.getName());
    final EntityMetadataDto cachedMetadata =
        metadataIntrospectorHelper.extractEntityMetadata(entityClass);
    final EntityMetadataDto metadata =
        metadataVisibilityHelper.filterMetadataForCaller(entityClass, cachedMetadata);
    log.info(
        LogConstant.FINISH_ENTITY_OPERATION,
        LogConstant.OP_GET_ENTITY_METADATA,
        entityClass.getSimpleName());
    return metadata;
  }
}

