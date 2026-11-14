package io.github.natswarchuan.core.service.batch;

import io.github.natswarchuan.common.dto.BatchExecutionResultDto;
import java.util.List;

/**
 * Service interface governing high-performance chunked batch processing with O(1) memory
 * footprint and row-level diagnostic error collection.
 *
 * @author NatswarChuan
 * @version 0.0.1
 * @since 2026-11-07
 */
public interface ChunkedBatchProcessingService {

  /**
   * Executes chunked batch insertion or upsert with periodic entity manager flushes and clears.
   *
   * @param <E> entity type
   * @param entityClass target entity class
   * @param items list of entity payloads
   * @param chunkSize number of records per flush/clear cycle
   * @return {@link BatchExecutionResultDto} containing counts and row-level errors
   */
  <E> BatchExecutionResultDto executeChunkedBatch(
      Class<E> entityClass,
      List<E> items,
      int chunkSize
  );
}
