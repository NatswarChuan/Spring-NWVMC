package io.github.natswarchuan.core.helper;

import io.github.natswarchuan.common.constant.BatchCopyConstant;
import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.common.dto.BatchExecutionResultDto;
import io.github.natswarchuan.common.dto.BatchRowErrorDto;
import io.github.natswarchuan.core.annotation.AutoComponent;
import io.github.natswarchuan.core.bridge.RuntimeContext;
import io.github.natswarchuan.core.bridge.TransactionRuntimeBridge;
import io.github.natswarchuan.core.dto.ChunkedBatchContextDto;
import io.github.natswarchuan.core.hook.helper.EntityLifecycleHookRegistryHelper;
import io.github.natswarchuan.exception.ProxyInvocationException;
import io.github.natswarchuan.module.event.helper.EntityEventPublisherHelper;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

/**
 * Helper executing chunked batch persistence with per-chunk isolated transactions, periodic
 * flush/clear O(1) memory management, lifecycle hooks, and atomic domain event/outbox publication.
 *
 * @author NatswarChuan
 * @version 0.1.5
 * @since 2026-12-21
 */
@AutoComponent
public final class ChunkedBatchExecutionHelper {

  private final EntityManager entityManager;
  private final ChunkedBatchValidationHelper batchValidationHelper;
  private final RuntimeContext frameworkContext;
  private final EntityEventPublisherHelper eventPublisherHelper;
  private final EntityLifecycleHookRegistryHelper lifecycleHookRegistryHelper;

  /** Backward-compatible 4-arg constructor without lifecycle hook registry. */
  public ChunkedBatchExecutionHelper(
      final EntityManager entityManager,
      final ChunkedBatchValidationHelper batchValidationHelper,
      final RuntimeContext frameworkContext,
      final EntityEventPublisherHelper eventPublisherHelper) {
    this(entityManager, batchValidationHelper, frameworkContext, eventPublisherHelper, null);
  }

  /** Primary DI constructor invoking lifecycle hooks and outbox events inside each chunk tx. */
  public ChunkedBatchExecutionHelper(
      final EntityManager entityManager,
      final ChunkedBatchValidationHelper batchValidationHelper,
      final RuntimeContext frameworkContext,
      final EntityEventPublisherHelper eventPublisherHelper,
      final EntityLifecycleHookRegistryHelper lifecycleHookRegistryHelper) {
    this.entityManager = entityManager;
    this.batchValidationHelper = batchValidationHelper;
    this.frameworkContext = frameworkContext;
    this.eventPublisherHelper = eventPublisherHelper;
    this.lifecycleHookRegistryHelper = lifecycleHookRegistryHelper;
  }

  /** Splits items into bounded chunks persisted inside independent transactions. */
  public <E> BatchExecutionResultDto persistInChunks(
      final Class<E> entityClass, final List<E> items, final int chunkSize) {
    final int safeChunkSize =
        Math.min(Math.max(CommonConstant.ONE, chunkSize), BatchCopyConstant.MAX_CHUNK_BATCH_SIZE);
    final int total = items.size();
    int successCount = CommonConstant.ZERO;
    int failureCount = CommonConstant.ZERO;
    final List<BatchRowErrorDto> errors = new ArrayList<>();

    for (int start = CommonConstant.ZERO; start < total; start = start + safeChunkSize) {
      final int end = Math.min(start + safeChunkSize, total);
      final List<E> slice = items.subList(start, end);
      final ChunkedBatchContextDto<E> chunkCtx =
          ChunkedBatchContextDto.<E>builder()
              .entityClass(entityClass).slice(slice).offset(start).errors(errors).build();
      final List<E> persisted = executeChunkWithRollbackCapture(chunkCtx);
      successCount = successCount + persisted.size();
      failureCount = (end - start - persisted.size()) + failureCount;
    }

    return BatchExecutionResultDto.builder()
        .totalSubmitted(total)
        .totalProcessed(successCount + failureCount)
        .successCount(successCount)
        .failureCount(failureCount)
        .errors(errors)
        .build();
  }

  /** Catches persistence failures strictly outside {@code REQUIRES_NEW} so later chunks proceed. */
  public <E> List<E> executeChunkWithRollbackCapture(final ChunkedBatchContextDto<E> chunkCtx) {
    try {
      return executeSingleChunkTx(chunkCtx);
    } catch (final PersistenceException persistenceEx) {
      chunkCtx.getErrors().add(
          BatchRowErrorDto.builder()
              .rowIndex(chunkCtx.getOffset())
              .errorMessage(persistenceEx.getMessage())
              .build());
      return Collections.emptyList();
    }
  }

  /** Persists one validated chunk slice inside a dedicated transaction boundary. */
  public <E> List<E> executeSingleChunkTx(final ChunkedBatchContextDto<E> chunkCtx) {
    try {
      return TransactionRuntimeBridge.executeInNewTransaction(
          frameworkContext, () -> persistValidatedSlice(chunkCtx));
    } catch (final RuntimeException runtimeEx) {
      throw runtimeEx;
    } catch (final Throwable ex) {
      throw new ProxyInvocationException(CommonConstant.STR_EXECUTE_CHUNKED_BATCH, ex);
    }
  }

  /** Validates, runs hooks, persists, publishes events/outbox atomically, and flushes/clears. */
  public <E> List<E> persistValidatedSlice(final ChunkedBatchContextDto<E> chunkCtx) {
    final Class<E> entityClass = chunkCtx.getEntityClass();
    final List<E> slice = chunkCtx.getSlice();
    final List<E> persisted = new ArrayList<>(slice.size());
    for (int i = CommonConstant.ZERO; i < slice.size(); i = i + CommonConstant.ONE) {
      final E item = slice.get(i);
      final Optional<BatchRowErrorDto> errorOpt =
          batchValidationHelper.validateAndPrepareItem(entityClass, item, chunkCtx.getOffset() + i);
      if (errorOpt.isPresent()) {
        chunkCtx.getErrors().add(errorOpt.get());
        continue;
      }
      invokeBeforeCreateHook(entityClass, item);
      entityManager.persist(item);
      persisted.add(item);
    }
    if (!persisted.isEmpty()) {
      entityManager.flush();
      invokeAfterCreateHooks(entityClass, persisted);
      publishChunkEventsIfPresent(entityClass, persisted);
      entityManager.flush();
      entityManager.clear();
    }
    return persisted;
  }

  /** Invokes registered {@code beforeCreate} lifecycle hook when hook registry is wired. */
  public <E> void invokeBeforeCreateHook(final Class<E> entityClass, final E item) {
    if (Objects.nonNull(lifecycleHookRegistryHelper)) {
      lifecycleHookRegistryHelper.executeBeforeCreate(entityClass, item);
    }
  }

  /** Invokes registered {@code afterCreate} lifecycle hooks for each persisted chunk item. */
  public <E> void invokeAfterCreateHooks(final Class<E> entityClass, final List<E> persisted) {
    if (Objects.isNull(lifecycleHookRegistryHelper)) {
      return;
    }
    for (final E item : persisted) {
      lifecycleHookRegistryHelper.executeAfterCreate(entityClass, item);
    }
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
