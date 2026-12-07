package io.github.natswarchuan.core.service.impl;

import io.github.natswarchuan.common.constant.CacheConstant;
import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.common.constant.LogConstant;
import io.github.natswarchuan.common.dto.BatchExecutionResultDto;
import io.github.natswarchuan.common.dto.BatchRowErrorDto;
import io.github.natswarchuan.core.annotation.AutoCacheEvict;
import io.github.natswarchuan.core.service.ChunkedBatchProcessingService;
import io.github.natswarchuan.core.helper.ChunkedBatchValidationHelper;
import jakarta.persistence.EntityManager;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.transaction.annotation.Transactional;
import io.github.natswarchuan.core.annotation.AutoService;

/**
 * Service implementation executing chunked batch operations with O(1) memory footprint
 * via periodic flush and clear cycles.
 *
 * @author NatswarChuan
 * @version 0.0.1
 * @since 2026-11-07
 */
@Slf4j
@AutoService
@RequiredArgsConstructor
@Transactional(rollbackFor = Exception.class)
public class ChunkedBatchProcessingServiceImpl implements ChunkedBatchProcessingService {

  private final EntityManager entityManager;
  private final ChunkedBatchValidationHelper batchValidationHelper;

  /**
   * {@inheritDoc}
   */
  @Override
  @AutoCacheEvict(value = CacheConstant.CACHE_ENTITY_BY_ID, allEntries = true)
    public <E> BatchExecutionResultDto executeChunkedBatch(
      final Class<E> entityClass,
      final List<E> items,
      final int chunkSize) {
    Objects.requireNonNull(entityClass);
    Objects.requireNonNull(items);

    final int safeChunkSize = Math.max(CommonConstant.ONE, chunkSize);
    final int total = items.size();
    log.info(LogConstant.START_ENTITY_OPERATION, CommonConstant.STR_EXECUTE_CHUNKED_BATCH, entityClass.getSimpleName(), total);

    int successCount = 0;
    int failureCount = 0;
    final List<BatchRowErrorDto> errors = new ArrayList<>();

    for (int i = 0; i < total; i++) {
      final E item = items.get(i);
      final Optional<BatchRowErrorDto> errorOpt = batchValidationHelper.validateAndPrepareItem(entityClass, item, i);
      if (errorOpt.isPresent()) {
        failureCount++;
        errors.add(errorOpt.get());
        continue;
      }

      entityManager.persist(item);
      successCount++;

      if ((i + 1) % safeChunkSize == 0) {
        entityManager.flush();
        entityManager.clear();
      }
    }

    entityManager.flush();
    log.info(LogConstant.FINISH_ENTITY_OPERATION, CommonConstant.STR_EXECUTE_CHUNKED_BATCH, entityClass.getSimpleName());

    return BatchExecutionResultDto.builder()
        .totalSubmitted(total)
        .totalProcessed(successCount + failureCount)
        .successCount(successCount)
        .failureCount(failureCount)
        .errors(errors)
        .build();
  }
}
