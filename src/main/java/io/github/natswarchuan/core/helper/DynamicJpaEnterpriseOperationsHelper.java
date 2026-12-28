package io.github.natswarchuan.core.helper;

import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.common.constant.LogConstant;
import io.github.natswarchuan.common.dto.AggregateResponseDto;
import io.github.natswarchuan.common.dto.DynamicQueryRequestDto;
import io.github.natswarchuan.common.entity.BaseAuditEntity;
import io.github.natswarchuan.common.util.CriteriaTupleMappingUtil;
import io.github.natswarchuan.core.annotation.AutoComponent;
import io.github.natswarchuan.core.util.AnalyticsExportSecurityUtil;
import io.github.natswarchuan.core.util.EntityBusinessRuleUtil;
import io.github.natswarchuan.exception.InvalidParameterException;
import io.github.natswarchuan.exception.ResourceNotFoundException;
import io.github.natswarchuan.module.security.helper.FieldSecurityMaskingHelper;
import jakarta.persistence.EntityManager;
import jakarta.persistence.Tuple;
import jakarta.persistence.criteria.CriteriaBuilder;
import jakarta.persistence.criteria.CriteriaQuery;
import jakarta.persistence.criteria.Expression;
import jakarta.persistence.criteria.Path;
import jakarta.persistence.criteria.Predicate;
import jakarta.persistence.criteria.Root;
import java.math.BigDecimal;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import lombok.extern.slf4j.Slf4j;

/**
 * Helper executing numeric KPI aggregations, soft deletion/restoration, and derived queries.
 * @author NatswarChuan
 */
@Slf4j
@AutoComponent
public final class DynamicJpaEnterpriseOperationsHelper {

  private final EntityManager entityManager;
  private final DynamicJpaExecutionHelper jpaExecutionHelper;
  private final DynamicCriteriaPredicateBuilderHelper predicateBuilderHelper;
  private final EntityBusinessRuleEngineHelper businessRuleEngineHelper;
  private final DynamicDerivedQueryHelper derivedQueryHelper;
  private final FieldSecurityMaskingHelper fieldSecurityMaskingHelper;

  /** Backward-compatible constructor without field-security masking enforcement. */
  public DynamicJpaEnterpriseOperationsHelper(
      final EntityManager entityManager,
      final DynamicJpaExecutionHelper jpaExecutionHelper,
      final DynamicCriteriaPredicateBuilderHelper predicateBuilderHelper,
      final EntityBusinessRuleEngineHelper businessRuleEngineHelper,
      final DynamicDerivedQueryHelper derivedQueryHelper) {
    this(
        entityManager,
        jpaExecutionHelper,
        predicateBuilderHelper,
        businessRuleEngineHelper,
        derivedQueryHelper,
        null);
  }

  /** Primary DI constructor enforcing field-level visibility before numeric KPI aggregation. */
  public DynamicJpaEnterpriseOperationsHelper(
      final EntityManager entityManager,
      final DynamicJpaExecutionHelper jpaExecutionHelper,
      final DynamicCriteriaPredicateBuilderHelper predicateBuilderHelper,
      final EntityBusinessRuleEngineHelper businessRuleEngineHelper,
      final DynamicDerivedQueryHelper derivedQueryHelper,
      final FieldSecurityMaskingHelper fieldSecurityMaskingHelper) {
    this.entityManager = entityManager;
    this.jpaExecutionHelper = jpaExecutionHelper;
    this.predicateBuilderHelper = predicateBuilderHelper;
    this.businessRuleEngineHelper = businessRuleEngineHelper;
    this.derivedQueryHelper = derivedQueryHelper;
    this.fieldSecurityMaskingHelper = fieldSecurityMaskingHelper;
  }

  /**
   * Checks whether at least one entity matches the dynamic query filter criteria.
   *
   * @param <E> the entity type
   * @param entityClass the entity class
   * @param queryRequest the dynamic query filter request
   * @return {@code true} if at least one matching entity exists
   */
  public <E> boolean executeExistsQuery(
      final Class<E> entityClass,
      final DynamicQueryRequestDto queryRequest) {
    final long count = jpaExecutionHelper.executeCountQuery(entityClass, queryRequest);
    return count > CommonConstant.ZERO;
  }

  /**
   * Executes numeric KPI aggregations (count, sum, average, min, max) on an entity attribute with dynamic filters.
   *
   * @param <E> the entity type
   * @param entityClass the entity class
   * @param fieldPath the attribute path to aggregate
   * @param queryRequest the dynamic query request
   * @return the {@link AggregateResponseDto} containing computed statistics
   * @throws InvalidParameterException if the field path is blank
   */
  public <E> AggregateResponseDto executeNumericAggregation(
      final Class<E> entityClass,
      final String fieldPath,
      final DynamicQueryRequestDto queryRequest) {
    log.info(LogConstant.START_ENTITY_OPERATION, LogConstant.OP_EXECUTE_NUMERIC_AGGREGATION, entityClass.getSimpleName(), fieldPath);
    validateFieldPathNotBlank(fieldPath);
    AnalyticsExportSecurityUtil.assertCallerCanViewField(entityClass, fieldPath.trim(), fieldSecurityMaskingHelper);
    final CriteriaBuilder cb = entityManager.getCriteriaBuilder();
    final CriteriaQuery<Tuple> cq = cb.createTupleQuery();
    final Root<E> root = cq.from(entityClass);
    final List<Predicate> predicates = predicateBuilderHelper.buildAllPredicates(cb, root, queryRequest);
    final Path<?> targetPath = predicateBuilderHelper.resolveAttributePath(root, fieldPath.trim());
    final Expression<BigDecimal> decimalExpr = targetPath.as(BigDecimal.class);
    final Expression<Double> doubleExpr = targetPath.as(Double.class);
    cq.multiselect(cb.count(root), cb.sum(decimalExpr), cb.avg(doubleExpr), cb.min(decimalExpr), cb.max(decimalExpr))
        .where(predicates.toArray(new Predicate[CommonConstant.ZERO]));
    final Tuple tuple = entityManager.createQuery(cq).getSingleResult();
    final AggregateResponseDto response = buildAggregateDtoFromTuple(fieldPath.trim(), tuple);
    log.info(LogConstant.FINISH_ENTITY_OPERATION, LogConstant.OP_EXECUTE_NUMERIC_AGGREGATION, entityClass.getSimpleName());
    return response;
  }

  /**
   * Validates that the aggregation field path is not null or blank.
   *
   * @param fieldPath the attribute path
   * @throws InvalidParameterException if the field path is null or blank
   */
  public void validateFieldPathNotBlank(final String fieldPath) {
    if (Objects.isNull(fieldPath)) {
      throw new InvalidParameterException(CommonConstant.FIELD_ID, CommonConstant.EMPTY_STRING);
    }
    if (fieldPath.trim().isEmpty()) {
      throw new InvalidParameterException(CommonConstant.FIELD_ID, fieldPath);
    }
  }

  /**
   * Converts a criteria {@link Tuple} aggregation result into an {@link AggregateResponseDto}.
   *
   * @param fieldPath the aggregated field name
   * @param tuple the query result tuple
   * @return the populated {@link AggregateResponseDto}
   */
  public AggregateResponseDto buildAggregateDtoFromTuple(final String fieldPath, final Tuple tuple) {
    return CriteriaTupleMappingUtil.buildAggregateDtoFromTuple(fieldPath, tuple);
  }

  /**
   * Executes a soft delete or physical delete after validating state machine rules and lifecycle hooks.
   *
   * @param <E> the entity type
   * @param entityClass the entity class
   * @param id the UUIDv7 primary key
   * @throws ResourceNotFoundException if the entity does not exist
   */
  public <E> void executeSoftOrHardDelete(final Class<E> entityClass, final UUID id) {
    final E existing = jpaExecutionHelper.findByIdWithEagerRelations(entityClass, id)
        .orElseThrow(
            () -> new ResourceNotFoundException(entityClass.getSimpleName(), id.toString())
        );
    businessRuleEngineHelper.validateBeforeDelete(entityClass, existing);
    if (existing instanceof BaseAuditEntity auditEntity) {
      auditEntity.setDeleted(Boolean.TRUE);
      entityManager.merge(existing);
      entityManager.flush();
      return;
    }
    entityManager.remove(existing);
    entityManager.flush();
  }

  /** Delegates lifecycle-aware batch deletion to {@link io.github.natswarchuan.core.util.DynamicJpaBatchDeleteUtil}. */
  public <E> void executeBatchDeleteWithHooks(
      final Class<E> entityClass,
      final List<UUID> ids,
      final io.github.natswarchuan.core.dto.DynamicBatchDeleteContextDto context) {
    io.github.natswarchuan.core.util.DynamicJpaBatchDeleteUtil.executeBatchDeleteWithHooks(
        entityClass, ids, context);
  }

  /**
   * Executes a batch deletion of multiple entities identified by their UUIDv7 primary keys.
   *
   * @param <E> the entity type
   * @param entityClass the entity class
   * @param ids the list of UUIDv7 primary keys
   */
  public <E> void executeBatchDelete(final Class<E> entityClass, final List<UUID> ids) {
    if (Objects.isNull(ids)) {
      return;
    }
    for (final UUID id : ids) {
      if (Objects.nonNull(id)) {
        executeSoftOrHardDelete(entityClass, id);
      }
    }
  }

  /**
   * Restores a soft-deleted entity record by its UUIDv7 primary key.
   *
   * @param <E> the entity type
   * @param entityClass the entity class
   * @param id the UUIDv7 primary key
   * @return the restored entity instance
   * @throws ResourceNotFoundException if the entity record is not found
   */
  public <E> E executeRestoreById(final Class<E> entityClass, final UUID id) {
    final E existing = findByIdIncludingDeleted(entityClass, id)
        .orElseThrow(
            () -> new ResourceNotFoundException(entityClass.getSimpleName(), id.toString())
        );
    businessRuleEngineHelper.assertRestoreOwnershipAllowed(existing, entityClass);
    if (existing instanceof BaseAuditEntity auditEntity) {
      auditEntity.setDeleted(Boolean.FALSE);
      final E restored = entityManager.merge(existing);
      entityManager.flush();
      return restored;
    }
    return existing;
  }

  /** Retrieves an entity by primary key including soft-deleted records. */
  public <E> Optional<E> findByIdIncludingDeleted(final Class<E> entityClass, final UUID id) {
    return EntityBusinessRuleUtil.findByIdIncludingDeleted(entityManager, entityClass, id);
  }

  /**
   * Delegates execution of a dynamic derived query method on the controller proxy.
   *
   * @param <E> the entity type
   * @param <R> the return result type
   * @param <A> the arguments type
   * @param entityClass the entity class
   * @param methodName the method name
   * @param args the input arguments
   * @return the query execution result
   */
  public <E, R, A> R executeDerivedControllerQuery(
      final Class<E> entityClass,
      final String methodName,
      final A args) {
    return derivedQueryHelper.executeDerivedControllerQuery(entityClass, methodName, args);
  }

  /**
   * Delegates parsing of a derived method name expression into a {@link DynamicQueryRequestDto}.
   *
   * @param <A> the arguments container type
   * @param entityClass the entity class
   * @param expression the method name token following the prefix
   * @param argValues the list or array of invocation arguments
   * @return the configured {@link DynamicQueryRequestDto}
   */
  public <A> DynamicQueryRequestDto buildDerivedQueryDto(
      final Class<?> entityClass,
      final String expression,
      final A argValues) {
    return derivedQueryHelper.buildDerivedQueryDto(entityClass, expression, argValues);
  }

  /** Normalizes nullable numeric values into a primitive long. */
  public long normalizeLong(final Long value) {
    return CriteriaTupleMappingUtil.normalizeLong(value);
  }

  /** Normalizes nullable BigDecimal values safely to zero. */
  public BigDecimal normalizeBigDecimal(final BigDecimal value) {
    return CriteriaTupleMappingUtil.normalizeBigDecimal(value);
  }

  /** Converts a nullable Double aggregation output into BigDecimal. */
  public BigDecimal convertDoubleToBigDecimal(final Double value) {
    return CriteriaTupleMappingUtil.convertDoubleToBigDecimal(value);
  }
}
