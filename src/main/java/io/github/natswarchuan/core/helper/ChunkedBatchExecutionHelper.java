package io.github.natswarchuan.core.helper;

import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.common.dto.BatchExecutionResultDto;
import io.github.natswarchuan.common.dto.BatchRowErrorDto;
import io.github.natswarchuan.core.annotation.AutoComponent;
import io.github.natswarchuan.core.bridge.RuntimeContext;
import io.github.natswarchuan.core.bridge.TransactionRuntimeBridge;
import io.github.natswarchuan.exception.ProxyInvocationException;
import io.github.natswarchuan.module.event.helper.EntityEventPublisherHelper;
import jakarta.persistence.EntityManager;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import lombok.RequiredArgsConstructor;

/**
 * Helper executing chunked batch persistence with per-chunk isolated transactions, periodic
 * flush/clear O(1) memory management, lifecycle hooks, and domain event/outbox publication.
 *
 * @author NatswarChuan
 * @version 0.1.4
 * @since 2026-12-21
 */
@AutoComponent
@RequiredArgsConstructor
public final class ChunkedBatchExecutionHelper {

  private final EntityManager entityManager;
  private final ChunkedBatchValidationHelper batchValidationHelper;
  private final RuntimeContext frameworkContext;
  private final EntityEventPublisherHelper eventPublisherHelper;

  /** Splits items into bounded chunks persisted inside independent transactions. */
  public <E> BatchExecutionResultDto persistInChunks(
      final Class<E> entityClass, final List<E> items, final int chunkSize) {
    final int safeChunkSize = Math.max(CommonConstant.ONE, chunkSize);
    final int total = items.size();
    int successCount = CommonConstant.ZERO;
    int failureCount = CommonConstant.ZERO;
    final List<BatchRowErrorDto> errors = new ArrayList<>();

    for (int start = CommonConstant.ZERO; start < total; start = start + safeChunkSize) {
      final int end = Math.min(start + safeChunkSize, total);
      final int chunkOffset = start;
      final List<E> slice = items.subList(start, end);
      final List<E> persisted =
          executeSingleChunkTx(entityClass, slice, chunkOffset, errors);
      successCount = successCount + persisted.size();
      failureCount = (end - start - persisted.size()) + failureCount;
      publishChunkEventsIfPresent(entityClass, persisted);
    }

    return BatchExecutionResultDto.builder()
        .totalSubmitted(total)
        .totalProcessed(successCount + failureCount)
        .successCount(successCount)
        .failureCount(failureCount)
        .errors(errors)
        .build();
  }

  /** Persists one validated chunk slice inside a dedicated transaction boundary. */
  public <E> List<E> executeSingleChunkTx(
      final Class<E> entityClass,
      final List<E> slice,
      final int offset,
      final List<BatchRowErrorDto> errors) {
    try {
      return TransactionRuntimeBridge.executeInNewTransaction(
          frameworkContext, () -> persistValidatedSlice(entityClass, slice, offset, errors));
    } catch (final RuntimeException runtimeEx) {
      throw runtimeEx;
    } catch (final Throwable ex) {
      throw new ProxyInvocationException(CommonConstant.STR_EXECUTE_CHUNKED_BATCH, ex);
    }
  }

  /** Validates, persists, flushes, and clears one batch slice for constant memory usage. */
  public <E> List<E> persistValidatedSlice(
      final Class<E> entityClass,
      final List<E> slice,
      final int offset,
      final List<BatchRowErrorDto> errors) {
    final List<E> persisted = new ArrayList<>(slice.size());
    for (int i = CommonConstant.ZERO; i < slice.size(); i = i + CommonConstant.ONE) {
      final E item = slice.get(i);
      final Optional<BatchRowErrorDto> errorOpt =
          batchValidationHelper.validateAndPrepareItem(entityClass, item, offset + i);
      if (errorOpt.isPresent()) {
        errors.add(errorOpt.get());
        continue;
      }
      entityManager.persist(item);
      persisted.add(item);
    }
    if (!persisted.isEmpty()) {
      entityManager.flush();
      entityManager.clear();
    }
    return persisted;
  }

  /** Publishes created domain events (feeding Outbox/SSE/WebSocket/Webhooks) per chunk. */
  public <E> void publishChunkEventsIfPresent(
      final Class<E> entityClass, final List<E> persisted) {
    if (Objects.isNull(eventPublisherHelper)) {
      return;
    }
    if (persisted.isEmpty()) {
      return;
    }
    eventPublisherHelper.publishBatchCreated(persisted, entityClass);
  }
}
