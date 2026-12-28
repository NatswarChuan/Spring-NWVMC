package io.github.natswarchuan.core.controller;

import io.github.natswarchuan.common.constant.ApiEndpointConstant;
import io.github.natswarchuan.common.dto.BatchExecutionResultDto;
import io.github.natswarchuan.common.response.ApiResponse;
import io.github.natswarchuan.core.annotation.AutoBody;
import io.github.natswarchuan.core.annotation.AutoParam;
import io.github.natswarchuan.core.annotation.AutoPatch;
import io.github.natswarchuan.core.annotation.AutoPost;
import jakarta.validation.Valid;
import java.util.List;
import java.util.Map;

/**
 * Composable bulk write and batch processing capability exposing batch creation, batch upsert,
 * memory-bounded chunked batches, and filter-driven bulk updates.
 *
 * @param <E> JPA entity type
 * @author NatswarChuan
 * @version 0.0.3
 * @since 2026-11-20
 */
public interface AutoBatchApi<E> {

  /**
   * Batch creates multiple entity records in chunked batches.
   *
   * @param entities list of entities
   * @return list of persisted entities
   */
  @AutoPost(ApiEndpointConstant.PATH_BATCH)
  ApiResponse<List<E>> createBatch(@Valid @AutoBody List<E> entities);

  /**
   * Batch upserts multiple entity records.
   *
   * @param entities list of entities
   * @return list of upserted entities
   */
  @AutoPost(ApiEndpointConstant.PATH_UPSERT_BATCH)
  ApiResponse<List<E>> upsertBatch(@Valid @AutoBody List<E> entities);

  /**
   * Chunked batch processing flushing/clearing per chunk with row-level diagnostic errors (the
   * returned result list scales with submitted items).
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
   * Updates multiple records matching dynamic query filter criteria.
   *
   * @param queryParams dynamic query filter criteria
   * @param patchPayload partial patch entity payload
   * @return list of updated entities
   */
  @AutoPatch(ApiEndpointConstant.PATH_BATCH_UPDATE)
  ApiResponse<List<E>> updateBatchByFilter(
      @AutoParam Map<String, String> queryParams, @AutoBody E patchPayload);
}
