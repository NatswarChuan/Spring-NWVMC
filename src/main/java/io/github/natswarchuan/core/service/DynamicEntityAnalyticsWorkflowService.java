package io.github.natswarchuan.core.service;

import io.github.natswarchuan.common.dto.AggregateResponseDto;
import io.github.natswarchuan.common.dto.DynamicQueryRequestDto;
import io.github.natswarchuan.common.dto.EntityMetadataDto;
import io.github.natswarchuan.common.dto.GroupByAnalyticsDto;
import java.lang.reflect.Method;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Core business service interface providing dynamic analytics, metadata introspection, CSV exports,
 * derived queries, state workflows, numeric adjustments, batch updates, and entity cloning.
 *
 * @author NatswarChuan
 * @version 0.0.1
 * @since 2026-11-15
 */
public interface DynamicEntityAnalyticsWorkflowService {

  /**
   * Executes numeric KPI aggregations (COUNT, SUM, AVG, MIN, MAX) on a specified attribute.
   *
   * @param <E> the entity type
   * @param entityClass the JPA entity class
   * @param fieldPath the attribute path to aggregate
   * @param queryRequest the dynamic query request specification
   * @return the {@link AggregateResponseDto} containing computed statistics
   */
  <E> AggregateResponseDto aggregateNumericField(
      Class<E> entityClass, String fieldPath, DynamicQueryRequestDto queryRequest);

  /**
   * Queries distinct non-null values for an attribute with dynamic filtering.
   *
   * @param <E> the entity type
   * @param entityClass the JPA entity class
   * @param fieldPath the attribute path to query
   * @param queryRequest the dynamic query request specification
   * @return the list of distinct string values
   */
  <E> List<String> findDistinctValues(
      Class<E> entityClass, String fieldPath, DynamicQueryRequestDto queryRequest);

  /**
   * Queries Top-N entity records ordered descending by a metric attribute.
   *
   * @param <E> the entity type
   * @param entityClass the JPA entity class
   * @param fieldPath the metric field to sort descending
   * @param queryRequest the query request containing limit and filters
   * @return the list of Top-N entities
   */
  <E> List<E> findTopRecords(
      Class<E> entityClass, String fieldPath, DynamicQueryRequestDto queryRequest);

  /**
   * Executes dynamic derived query methods based on naming conventions.
   *
   * @param <E> the entity type
   * @param <R> the return result type
   * @param <A> the arguments type
   * @param entityClass the JPA entity class
   * @param methodName the derived query method name
   * @param args the query arguments
   * @return the query result
   */
  <E, R, A> R executeDerivedQuery(Class<E> entityClass, String methodName, A args);

  /**
   * Executes declarative business actions defined by {@code @BusinessAction} on a controller proxy.
   *
   * @param <E> the entity type
   * @param <A> the argument element type
   * @param entityClass the JPA entity class
   * @param method the method annotated with {@code @BusinessAction}
   * @param args the invocation arguments array
   * @return the entity after executing the business action
   */
  <E, A> E executeBusinessAction(Class<E> entityClass, Method method, A[] args);

  /**
   * Performs a state machine transition on an entity according to {@code @StateMachine} rules.
   *
   * @param <E> the entity type
   * @param entityClass the JPA entity class
   * @param id the UUIDv7 primary key
   * @param targetState the destination state name
   * @return the entity after state transition
   */
  <E> E transitionState(Class<E> entityClass, UUID id, String targetState);

  /**
   * Adjusts a numeric attribute atomically while validating non-negativity constraints.
   *
   * @param <E> the entity type
   * @param entityClass the JPA entity class
   * @param id the UUIDv7 primary key
   * @param queryParams the parameter map containing {@code field} and {@code delta}
   * @return the entity after numeric adjustment
   */
  <E> E adjustNumericField(Class<E> entityClass, UUID id, Map<String, String> queryParams);

  /**
   * Performs a batch partial update on all entity records matching dynamic filter criteria.
   *
   * @param <E> the entity type
   * @param entityClass the JPA entity class
   * @param queryRequest the dynamic query request specification
   * @param patchPayload the partial field update payload
   * @return the list of updated entity records
   */
  <E> List<E> updateBatchByFilter(
      Class<E> entityClass, DynamicQueryRequestDto queryRequest, E patchPayload);

  /**
   * Clones an existing entity into a new record with a fresh UUIDv7 and refreshed identifiers.
   *
   * @param <E> the entity type
   * @param entityClass the JPA entity class
   * @param sourceId the identifier of the source entity
   * @return the newly cloned entity
   */
  <E> E cloneEntity(Class<E> entityClass, UUID sourceId);

  /**
   * Executes multi-dimensional aggregation analytics computing count, sum, average, min, and max.
   *
   * @param <E> the entity type
   * @param entityClass the JPA entity class
   * @param queryRequest the dynamic query request specification
   * @param queryParams the parameter map containing {@code groupField} and {@code valueField}
   * @return the list of {@link GroupByAnalyticsDto} aggregation metrics
   */
  <E> List<GroupByAnalyticsDto> groupByAnalytics(
      Class<E> entityClass, DynamicQueryRequestDto queryRequest, Map<String, String> queryParams);

  /**
   * Exports matching entity records into an RFC-4180 compliant CSV formatted string.
   *
   * @param <E> the entity type
   * @param entityClass the JPA entity class
   * @param queryRequest the dynamic query request specification
   * @return the CSV file content string
   */
  <E> String exportCsv(Class<E> entityClass, DynamicQueryRequestDto queryRequest);

  /**
   * Retrieves structural and relationship metadata for a JPA entity.
   *
   * @param <E> the entity type
   * @param entityClass the JPA entity class
   * @return the {@link EntityMetadataDto} descriptor
   */
  <E> EntityMetadataDto getEntityMetadata(Class<E> entityClass);
}

