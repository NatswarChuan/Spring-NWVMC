package io.github.natswarchuan.core.helper;

import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.common.constant.LogConstant;
import io.github.natswarchuan.common.dto.AggregateResponseDto;
import io.github.natswarchuan.common.dto.DynamicQueryRequestDto;
import io.github.natswarchuan.common.entity.BaseAuditEntity;
import io.github.natswarchuan.common.util.CriteriaTupleMappingUtil;
import io.github.natswarchuan.core.annotation.AutoComponent;
import io.github.natswarchuan.exception.InvalidParameterException;
import io.github.natswarchuan.exception.ResourceNotFoundException;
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
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

/**
 * Helper executing advanced enterprise operations for the framework.
 *
 * <p>Supports numeric KPI aggregations ({@code COUNT, SUM, AVG, MIN, MAX}), existence checks ({@code EXISTS}),
 * soft deletion and restoration, batch deletions, and derived query delegation.
 *
 * @author NatswarChuan
 */
@Slf4j
@AutoComponent
@RequiredArgsConstructor
public final class DynamicJpaEnterpriseOperationsHelper {

  private final EntityManager entityManager;
  private final DynamicJpaExecutionHelper jpaExecutionHelper;
  private final DynamicCriteriaPredicateBuilderHelper predicateBuilderHelper;
  private final EntityBusinessRuleEngineHelper businessRuleEngineHelper;
  private final DynamicDerivedQueryHelper derivedQueryHelper;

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
    log.info(
        LogConstant.START_ENTITY_OPERATION,
        LogConstant.OP_EXECUTE_NUMERIC_AGGREGATION,
        entityClass.getSimpleName(),
        fieldPath
    );
    validateFieldPathNotBlank(fieldPath);

    final CriteriaBuilder cb = entityManager.getCriteriaBuilder();
    final CriteriaQuery<Tuple> cq = cb.createTupleQuery();
    final Root<E> root = cq.from(entityClass);

    final List<Predicate> predicates = predicateBuilderHelper.buildAllPredicates(
        cb,
        root,
        queryRequest
    );
    final Path<?> targetPath = predicateBuilderHelper.resolveAttributePath(root, fieldPath.trim());
    final Expression<BigDecimal> decimalExpr = targetPath.as(BigDecimal.class);
    final Expression<Double> doubleExpr = targetPath.as(Double.class);

    cq.multiselect(
        cb.count(root),
        cb.sum(decimalExpr),
        cb.avg(doubleExpr),
        cb.min(decimalExpr),
        cb.max(decimalExpr)
    ).where(predicates.toArray(new Predicate[CommonConstant.ZERO]));

    final Tuple tuple = entityManager.createQuery(cq).getSingleResult();
    final AggregateResponseDto response = buildAggregateDtoFromTuple(fieldPath.trim(), tuple);
    log.info(
        LogConstant.FINISH_ENTITY_OPERATION,
        LogConstant.OP_EXECUTE_NUMERIC_AGGREGATION,
        entityClass.getSimpleName()
    );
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
    if (existing instanceof BaseAuditEntity auditEntity) {
      auditEntity.setDeleted(Boolean.FALSE);
      final E restored = entityManager.merge(existing);
      entityManager.flush();
      return restored;
    }
    return existing;
  }

  /**
   * Retrieves an entity by its UUIDv7 primary key including soft-deleted records.
   *
   * @param <E> the entity type
   * @param entityClass the entity class
   * @param id the UUIDv7 primary key
   * @return an {@link Optional} containing the entity if found
   */
  public <E> Optional<E> findByIdIncludingDeleted(final Class<E> entityClass, final UUID id) {
    final CriteriaBuilder cb = entityManager.getCriteriaBuilder();
    final CriteriaQuery<E> cq = cb.createQuery(entityClass);
    final Root<E> root = cq.from(entityClass);

    predicateBuilderHelper.applyEagerJoinFetches(root, entityClass);
    cq.select(root)
        .distinct(true)
        .where(cb.equal(root.get(CommonConstant.FIELD_ID), id));

    final List<E> results = entityManager.createQuery(cq).getResultList();
    if (results.isEmpty()) {
      return Optional.empty();
    }
    return Optional.of(results.get(CommonConstant.ZERO));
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

  /**
   * Normalizes nullable numeric values into a primitive {@code long}.
   *
   * @param value candidate numeric value
   * @return normalized long value or zero
   */
  public long normalizeLong(final Long value) {
    return CriteriaTupleMappingUtil.normalizeLong(value);
  }

  /**
   * Normalizes nullable {@link BigDecimal} values safely to zero.
   *
   * @param value candidate decimal value
   * @return normalized {@link BigDecimal}
   */
  public BigDecimal normalizeBigDecimal(final BigDecimal value) {
    return CriteriaTupleMappingUtil.normalizeBigDecimal(value);
  }

  /**
   * Converts a nullable {@link Double} aggregation output into {@link BigDecimal}.
   *
   * @param value candidate double value
   * @return converted {@link BigDecimal} or zero
   */
  public BigDecimal convertDoubleToBigDecimal(final Double value) {
    return CriteriaTupleMappingUtil.convertDoubleToBigDecimal(value);
  }
}
