package io.github.natswarchuan.core.service;

import io.github.natswarchuan.common.response.PageResponse;
import io.github.natswarchuan.common.dto.AggregateResponseDto;
import io.github.natswarchuan.common.dto.DynamicQueryRequestDto;
import io.github.natswarchuan.common.dto.EntityMetadataDto;
import io.github.natswarchuan.common.dto.GroupByAnalyticsDto;
import java.lang.reflect.Method;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Core business service interface defining dynamic CRUD, pagination, and enterprise workflows.
 *
 * <p>Supports standard offset pagination, O(1) UUIDv7 keyset pagination, multi-dimensional analytics,
 * atomic numeric adjustments, finite state machines, entity cloning, and CSV exports.
 *
 * @author NatswarChuan
 */
public interface DynamicEntityCrudService {

  /**
   * Executes standard offset pagination queries with dynamic filtering and sorting.
   *
   * @param <E> the entity type
   * @param entityClass the JPA entity class
   * @param queryRequest the dynamic query request containing pagination, sorting, and filters
   * @return the {@link PageResponse} containing the paginated data
   */
  <E> PageResponse<E> findPage(Class<E> entityClass, DynamicQueryRequestDto queryRequest);

  /**
   * Executes high-performance O(1) keyset pagination driven by a UUIDv7 cursor.
   *
   * @param <E> the entity type
   * @param entityClass the JPA entity class
   * @param queryRequest the dynamic query request containing {@code afterCursorId}
   * @return the {@link PageResponse} containing the keyset slice and next cursor
   */
  <E> PageResponse<E> findKeysetPage(Class<E> entityClass, DynamicQueryRequestDto queryRequest);

  /**
   * Queries all entities matching dynamic filtering and sorting criteria.
   *
   * @param <E> the entity type
   * @param entityClass the JPA entity class
   * @param queryRequest the dynamic query request specification
   * @return the list of matching entity instances
   */
  <E> List<E> findAllMatching(Class<E> entityClass, DynamicQueryRequestDto queryRequest);

  /**
   * Counts the total number of records matching dynamic query criteria.
   *
   * @param <E> the entity type
   * @param entityClass the JPA entity class
   * @param queryRequest the dynamic query request specification
   * @return the total number of matching records
   */
  <E> long countMatching(Class<E> entityClass, DynamicQueryRequestDto queryRequest);

  /**
   * Checks whether at least one record matches dynamic query criteria.
   *
   * @param <E> the entity type
   * @param entityClass the JPA entity class
   * @param queryRequest the dynamic query request specification
   * @return {@code true} if at least one matching entity exists
   */
  <E> boolean existsMatching(Class<E> entityClass, DynamicQueryRequestDto queryRequest);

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
      Class<E> entityClass,
      String fieldPath,
      DynamicQueryRequestDto queryRequest);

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
      Class<E> entityClass,
      String fieldPath,
      DynamicQueryRequestDto queryRequest);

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
      Class<E> entityClass,
      String fieldPath,
      DynamicQueryRequestDto queryRequest);

  /**
   * Retrieves an entity record by its UUIDv7 primary key.
   *
   * @param <E> the entity type
   * @param entityClass the JPA entity class
   * @param id the UUIDv7 primary key
   * @return the found entity instance
   */
  <E> E findById(Class<E> entityClass, UUID id);

  /**
   * Persists a new entity within a transactional boundary.
   *
   * @param <E> the entity type
   * @param entityClass the JPA entity class
   * @param payload the entity to persist
   * @return the persisted entity instance
   */
  <E> E create(Class<E> entityClass, E payload);

  /**
   * Persists a batch of entities within a single transaction.
   *
   * @param <E> the entity type
   * @param entityClass the JPA entity class
   * @param payloads the list of entities to persist
   * @return the list of persisted entity instances
   */
  <E> List<E> createBatch(Class<E> entityClass, List<E> payloads);

  /**
   * Executes a singular upsert operation creating or updating the entity based on unique business keys.
   *
   * @param <E> the entity type
   * @param entityClass the JPA entity class
   * @param payload the entity payload to upsert
   * @return the persisted entity instance
   */
  <E> E upsert(Class<E> entityClass, E payload);

  /**
   * Executes a bulk upsert operation for a list of entities within a single transaction.
   *
   * @param <E> the entity type
   * @param entityClass the JPA entity class
   * @param payloads the list of entities to upsert
   * @return the list of persisted entity instances
   */
  <E> List<E> upsertBatch(Class<E> entityClass, List<E> payloads);

  /**
   * Updates an entity by its UUIDv7 primary key.
   *
   * @param <E> the entity type
   * @param entityClass the JPA entity class
   * @param id the UUIDv7 primary key
   * @param payload the update payload
   * @return the updated entity instance
   */
  <E> E update(Class<E> entityClass, UUID id, E payload);

  /**
   * Deletes an entity by its UUIDv7 primary key.
   *
   * @param <E> the entity type
   * @param entityClass the JPA entity class
   * @param id the UUIDv7 primary key
   */
  <E> void deleteById(Class<E> entityClass, UUID id);

  /**
   * Deletes multiple entities identified by their UUIDv7 primary keys in a batch.
   *
   * @param <E> the entity type
   * @param entityClass the JPA entity class
   * @param ids the list of UUIDv7 primary keys to delete
   */
  <E> void deleteBatch(Class<E> entityClass, List<UUID> ids);

  /**
   * Restores a soft-deleted entity record by its UUIDv7 primary key.
   *
   * @param <E> the entity type
   * @param entityClass the JPA entity class
   * @param id the UUIDv7 primary key
   * @return the restored entity instance
   */
  <E> E restoreById(Class<E> entityClass, UUID id);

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
      Class<E> entityClass,
      DynamicQueryRequestDto queryRequest,
      E patchPayload);

  /**
   * Clones an existing entity into a new record with a fresh UUIDv7 and refreshed unique identifiers.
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
      Class<E> entityClass,
      DynamicQueryRequestDto queryRequest,
      Map<String, String> queryParams);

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
