package io.github.natswarchuan.core.service;

import io.github.natswarchuan.common.dto.DynamicQueryRequestDto;
import io.github.natswarchuan.common.dto.JsonPatchOperationDto;
import io.github.natswarchuan.common.response.PageResponse;
import java.util.List;
import java.util.UUID;

/**
 * Core business service interface defining dynamic CRUD, upsert, pagination, soft-delete, and
 * restoration workflows.
 *
 * <p>Analytics, metadata introspection, CSV exports, derived queries, and workflow actions are
 * served by {@link DynamicEntityAnalyticsWorkflowService}.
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
   * Retrieves an entity record by its UUIDv7 primary key.
   *
   * @param <E> the entity type
   * @param entityClass the JPA entity class
   * @param id the UUIDv7 primary key
   * @return the found entity instance
   */
  <E> E findById(Class<E> entityClass, UUID id);

  /**
   * Retrieves an entity record by its UUIDv7 primary key with optional {@code ?expand=} relation
   * fetching.
   *
   * @param <E> the entity type
   * @param entityClass the JPA entity class
   * @param id the UUIDv7 primary key
   * @param expandRelations relation names to eagerly join-fetch when non-empty
   * @return the found entity instance
   */
  <E> E findById(Class<E> entityClass, UUID id, List<String> expandRelations);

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
   * Executes a singular upsert operation creating or updating the entity based on unique business
   * keys.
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
   * Atomically loads, validates, and applies RFC-6902 JSON Patch operations to an entity within a
   * single database transaction.
   *
   * @param <E> the entity type
   * @param entityClass the JPA entity class
   * @param id the UUIDv7 primary key
   * @param operations ordered RFC-6902 patch operation list
   * @return the patched and persisted entity instance
   */
  <E> E applyJsonPatch(
      Class<E> entityClass, UUID id, List<JsonPatchOperationDto> operations);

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
}
