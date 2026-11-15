package io.github.natswarchuan.core.controller;

import io.github.natswarchuan.common.constant.ApiEndpointConstant;
import io.github.natswarchuan.common.dto.BatchExecutionResultDto;
import io.github.natswarchuan.common.response.ApiResponse;
import io.github.natswarchuan.core.annotation.AutoBody;
import io.github.natswarchuan.core.annotation.AutoDelete;
import io.github.natswarchuan.core.annotation.AutoParam;
import io.github.natswarchuan.core.annotation.AutoPatch;
import io.github.natswarchuan.core.annotation.AutoPost;
import io.github.natswarchuan.core.annotation.AutoPut;
import io.github.natswarchuan.core.annotation.AutoVariable;
import jakarta.validation.Valid;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Pure Java master contract providing automatic CRUD, batch, analytics, workflow, AI, and
 * sub-resource RESTful endpoints for any entity.
 *
 * <p>Inherits read/schema operations from {@link AutoApiReadController} and enterprise workflows from
 * {@link AutoApiEnterpriseController}. Implemented dynamically at runtime by {@code
 * ControllerProxyInvocationHandler} with zero compile-time Spring imports.
 *
 * @param <E> JPA entity type
 * @author NatswarChuan
 * @version 0.0.1
 * @since 2026-11-06
 */
public interface AutoApiController<E>
    extends AutoApiReadController<E>, AutoApiEnterpriseController<E> {

  /**
   * Creates a new entity with auditing, UUIDv7 generation, and lifecycle callbacks.
   *
   * @param entity entity payload
   * @return created entity
   */
  @AutoPost
  ApiResponse<E> create(@Valid @AutoBody E entity);

  /**
   * Batch creates multiple entity records in chunked batches.
   *
   * @param entities list of entities
   * @return list of persisted entities
   */
  @AutoPost(ApiEndpointConstant.PATH_BATCH)
  ApiResponse<List<E>> createBatch(@Valid @AutoBody List<E> entities);

  /**
   * Upserts a single entity record by unique key or primary key.
   *
   * @param entity entity payload
   * @return created or updated entity
   */
  @AutoPost(ApiEndpointConstant.PATH_UPSERT)
  ApiResponse<E> upsert(@Valid @AutoBody E entity);

  /**
   * Batch upserts multiple entity records.
   *
   * @param entities list of entities
   * @return list of upserted entities
   */
  @AutoPost(ApiEndpointConstant.PATH_UPSERT_BATCH)
  ApiResponse<List<E>> upsertBatch(@Valid @AutoBody List<E> entities);

  /**
   * High-performance chunked batch processing with O(1) memory and diagnostic errors.
   *
   * @param items list of entities to process
   * @param chunkSize batch chunk size
   * @return batch execution result
   */
  @AutoPost(ApiEndpointConstant.PATH_BATCH_CHUNKED)
  ApiResponse<BatchExecutionResultDto> batchChunked(
      @AutoBody List<E> items,
      @AutoParam(
              name = ApiEndpointConstant.PARAM_CHUNK_SIZE,
              defaultValue = ApiEndpointConstant.DEFAULT_CHUNK_SIZE_STR)
          int chunkSize);

  /**
   * Atomically adjusts a numeric field (increment/decrement).
   *
   * @param id UUIDv7 identifier
   * @param queryParams adjustment parameters (field, delta)
   * @return updated entity
   */
  @AutoPatch(ApiEndpointConstant.PATH_INCREMENT)
  ApiResponse<E> adjustNumericField(
      @AutoVariable(ApiEndpointConstant.PARAM_ID) UUID id,
      @AutoParam Map<String, String> queryParams);

  /**
   * Updates multiple records matching dynamic query filter criteria.
   *
   * @param queryParams dynamic query filter criteria
   * @param patchPayload partial patch entity payload
   * @return list of updated entities
   */
  @AutoPatch(ApiEndpointConstant.PATH_BATCH_UPDATE)
  ApiResponse<List<E>> updateBatchByFilter(
      @AutoParam Map<String, String> queryParams, @AutoBody E patchPayload);

  /**
   * Updates an existing entity record by primary key.
   *
   * @param id UUIDv7 identifier
   * @param entity updated entity payload
   * @return updated entity
   */
  @AutoPut(ApiEndpointConstant.PATH_ID)
  ApiResponse<E> update(
      @AutoVariable(ApiEndpointConstant.PARAM_ID) UUID id, @Valid @AutoBody E entity);

  /**
   * Partially updates an existing entity record by primary key.
   *
   * @param id UUIDv7 identifier
   * @param entity updated entity payload
   * @return updated entity
   */
  @AutoPatch(ApiEndpointConstant.PATH_ID)
  ApiResponse<E> patch(@AutoVariable(ApiEndpointConstant.PARAM_ID) UUID id, @AutoBody E entity);

  /**
   * Soft-deletes or permanently removes an entity record by primary key.
   *
   * @param id UUIDv7 identifier
   * @return empty response
   */
  @AutoDelete(ApiEndpointConstant.PATH_ID)
  ApiResponse<Void> deleteById(@AutoVariable(ApiEndpointConstant.PARAM_ID) UUID id);

  /**
   * Restores a soft-deleted entity record.
   *
   * @param id UUIDv7 identifier
   * @return restored entity
   */
  @AutoPost(ApiEndpointConstant.PATH_RESTORE_ID)
  ApiResponse<E> restoreById(@AutoVariable(ApiEndpointConstant.PARAM_ID) UUID id);
}
