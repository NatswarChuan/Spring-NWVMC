package io.github.natswarchuan.core.service.impl;

import io.github.natswarchuan.common.constant.CacheConstant;
import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.common.constant.LogConstant;
import io.github.natswarchuan.common.dto.BatchExecutionResultDto;
import io.github.natswarchuan.core.annotation.AutoCacheEvict;
import io.github.natswarchuan.core.annotation.AutoService;
import io.github.natswarchuan.core.helper.ChunkedBatchExecutionHelper;
import io.github.natswarchuan.core.service.ChunkedBatchProcessingService;
import java.util.List;
import java.util.Objects;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

/**
 * Service implementation coordinating chunked batch ingestion through {@link
 * ChunkedBatchExecutionHelper} with per-chunk isolated transactions and cache eviction.
 *
 * @author NatswarChuan
 * @version 0.1.4
 * @since 2026-11-07
 */
@Slf4j
@AutoService
@RequiredArgsConstructor
public class ChunkedBatchProcessingServiceImpl implements ChunkedBatchProcessingService {

  private final ChunkedBatchExecutionHelper chunkedBatchExecutionHelper;

  /** {@inheritDoc} */
  @Override
  @AutoCacheEvict(value = CacheConstant.CACHE_ENTITY_BY_ID, allEntries = true)
  public <E> BatchExecutionResultDto executeChunkedBatch(
      final Class<E> entityClass, final List<E> items, final int chunkSize) {
    Objects.requireNonNull(entityClass);
    Objects.requireNonNull(items);
    log.info(
        LogConstant.START_ENTITY_OPERATION,
        CommonConstant.STR_EXECUTE_CHUNKED_BATCH,
        entityClass.getSimpleName(),
        items.size());
    final BatchExecutionResultDto result =
        chunkedBatchExecutionHelper.persistInChunks(entityClass, items, chunkSize);
    log.info(
        LogConstant.FINISH_ENTITY_OPERATION,
        CommonConstant.STR_EXECUTE_CHUNKED_BATCH,
        entityClass.getSimpleName());
    return result;
  }
}
