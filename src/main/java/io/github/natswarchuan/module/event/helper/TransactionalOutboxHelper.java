package io.github.natswarchuan.module.event.helper;

import com.fasterxml.jackson.databind.ObjectMapper;
import io.github.natswarchuan.common.constant.BridgeConstant;
import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.common.constant.EventConstant;
import io.github.natswarchuan.common.constant.LogConstant;
import io.github.natswarchuan.core.annotation.AutoComponent;
import io.github.natswarchuan.core.bridge.RuntimeContext;
import io.github.natswarchuan.core.bridge.TransactionRuntimeBridge;
import io.github.natswarchuan.exception.ProxyInvocationException;
import io.github.natswarchuan.module.event.BaseEntityEvent;
import io.github.natswarchuan.module.event.EntityCreatedEvent;
import io.github.natswarchuan.module.event.EntityDeletedEvent;
import io.github.natswarchuan.module.event.EntityStateChangedEvent;
import io.github.natswarchuan.module.event.EntityUpdatedEvent;
import io.github.natswarchuan.module.event.OutboxEvent;
import io.github.natswarchuan.module.event.provider.OutboxEventDispatcherProvider;
import io.github.natswarchuan.module.metrics.helper.DynamicEntityMetricsHelper;
import jakarta.persistence.EntityManager;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.locks.ReentrantLock;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

/**
 * Enterprise Transactional Outbox Helper recording and publishing events reliably.
 *
 * <p>Enqueues events in the same database transaction via {@link #enqueueOutboxEvent},
 * and dispatches events via {@link OutboxEventDispatcherProvider} after commit.
 *
 * @author NatswarChuan
 * @version 0.0.1
 * @since 2026-11-06
 */
@Slf4j
@AutoComponent
@RequiredArgsConstructor
public final class TransactionalOutboxHelper {

  private final EntityManager entityManager;
  private final ObjectMapper objectMapper;
  private final List<OutboxEventDispatcherProvider> dispatchers;
  private final DynamicEntityMetricsHelper metricsHelper;
  private final RuntimeContext frameworkContext;
  private final ReentrantLock outboxDispatchLock = new ReentrantLock();
  private final AtomicBoolean drainRequested = new AtomicBoolean(false);

  /**
   * Automatically enqueues entity domain events into the transactional outbox table
   * before the business transaction commits.
   *
   * @param event domain event
   */
  public void onDomainEvent(final BaseEntityEvent<?> event) {
    if (Objects.isNull(event)) {
      return;
    }
    if (Objects.isNull(event.getEntity())) {
      return;
    }
    enqueueOutboxEvent(event);
  }

  /**
   * Persists outbox record atomically in the active transaction and schedules delivery after commit.
   *
   * @param event domain event
   */
  public void enqueueOutboxEvent(final BaseEntityEvent<?> event) {
    try {
      final String aggregateType = event.getEntityClass().getSimpleName();
      final String aggregateId = resolveAggregateId(event.getEntity());
      final String eventType = resolveEventType(event);
      final String payloadJson = objectMapper.writeValueAsString(event.getEntity());

      final OutboxEvent outboxRecord = OutboxEvent.builder()
          .aggregateType(aggregateType)
          .aggregateId(aggregateId)
          .eventType(eventType)
          .status(EventConstant.OUTBOX_STATUS_PENDING)
          .retryCount(CommonConstant.ZERO)
          .payload(payloadJson)
          .traceId(event.getTraceId())
          .build();

      entityManager.persist(outboxRecord);
      recordPendingMetricIncrement();
      log.debug(CommonConstant.STR_ENQUEUED_TRANSACTIONAL_OUTBOX_EVENT, aggregateType, eventType);
      TransactionRuntimeBridge.executeAfterCommit(() -> dispatchPendingOutboxEvents(event));
    } catch (final Exception ex) {
      log.warn(CommonConstant.STR_FAILED_TO_SERIALIZE_OR_ENQUEUE_OUTBO, ex.getMessage(), ex);
    }
  }

  /**
   * Resolves the primary key or identifier string from an entity instance.
   *
   * @param entity target entity
   * @return identifier string or empty string
   */
  public String resolveAggregateId(final Object entity) {
    if (Objects.isNull(entity)) {
      return CommonConstant.EMPTY_STRING;
    }
    try {
      final Object id = entityManager.getEntityManagerFactory()
          .getPersistenceUnitUtil()
          .getIdentifier(entity);
      if (Objects.nonNull(id)) {
        return id.toString();
      }
    } catch (final Exception ex) {
      log.debug(CommonConstant.STR_UNABLE_TO_READ_ENTITY_IDENTIFIER_FOR, ex.getMessage(), ex);
    }
    return CommonConstant.EMPTY_STRING;
  }

  /**
   * Determines semantic event type string from event class.
   *
   * @param event domain event
   * @return event type string
   */
  public String resolveEventType(final BaseEntityEvent<?> event) {
    if (event instanceof EntityCreatedEvent<?>) {
      return EventConstant.EVENT_TYPE_CREATED;
    }
    if (event instanceof EntityUpdatedEvent<?>) {
      return EventConstant.EVENT_TYPE_UPDATED;
    }
    if (event instanceof EntityDeletedEvent<?>) {
      return EventConstant.EVENT_TYPE_DELETED;
    }
    if (event instanceof EntityStateChangedEvent<?>) {
      return EventConstant.EVENT_TYPE_STATE_CHANGED;
    }
    return event.getClass().getSimpleName();
  }

  /**
   * Signals the outbox drainer after transaction commit and processes queued {@code PENDING}
   * events in an isolated transaction without stranding concurrent commits.
   *
   * @param event domain event trigger
   */
  public void dispatchPendingOutboxEvents(final BaseEntityEvent<?> event) {
    drainRequested.set(true);
    while (drainRequested.get()) {
      if (!outboxDispatchLock.tryLock()) {
        return;
      }
      final long startNanos = System.nanoTime();
      try {
        while (drainRequested.getAndSet(false)) {
          executeSingleOutboxDrainCycle();
        }
        recordOutboxDurationMetric(System.nanoTime() - startNanos);
      } catch (final RuntimeException runtimeEx) {
        throw runtimeEx;
      } catch (final Throwable ex) {
        throw new ProxyInvocationException(BridgeConstant.OP_OUTBOX_DISPATCH, ex);
      } finally {
        outboxDispatchLock.unlock();
      }
    }
  }

  /** Claims and dispatches one batch of pending outbox events inside a fresh transaction. */
  public void executeSingleOutboxDrainCycle() throws Throwable {
    TransactionRuntimeBridge.executeInNewTransaction(
        frameworkContext,
        () -> {
          final List<OutboxEvent> pendingEvents =
              entityManager
                  .createQuery(
                      CommonConstant.STR_SELECT_O_FROM_OUTBOX_EVENT_O_WHERE_O, OutboxEvent.class)
                  .setParameter(CommonConstant.FIELD_STATUS, EventConstant.OUTBOX_STATUS_PENDING)
                  .setMaxResults(EventConstant.OUTBOX_POLL_BATCH_SIZE)
                  .getResultList();
          recordPendingMetricSnapshot(pendingEvents.size());
          for (final OutboxEvent record : pendingEvents) {
            if (claimOutboxEventForDispatch(record)) {
              dispatchSingleEvent(record);
            }
          }
          return null;
        });
  }

  /**
   * Atomically transitions a {@code PENDING} outbox row to {@code PROCESSING} to prevent duplicate
   * dispatch across competing cluster nodes or asynchronous workers.
   *
   * @param record candidate outbox event row
   * @return {@code true} when this worker claimed ownership cleanly
   */
  public boolean claimOutboxEventForDispatch(final OutboxEvent record) {
    if (Objects.isNull(record)) {
      return false;
    }
    if (Objects.isNull(record.getId())) {
      return true;
    }
    final int claimed =
        entityManager
            .createQuery(CommonConstant.STR_CLAIM_OUTBOX_EVENT_JPQL)
            .setParameter(CommonConstant.STR_NEW_STATUS, EventConstant.OUTBOX_STATUS_PROCESSING)
            .setParameter(CommonConstant.FIELD_ID, record.getId())
            .setParameter(CommonConstant.FIELD_STATUS, EventConstant.OUTBOX_STATUS_PENDING)
            .executeUpdate();
    return claimed > CommonConstant.ZERO;
  }

  /**
   * Dispatches a single outbox event through registered {@link OutboxEventDispatcherProvider} instances.
   *
   * @param record outbox record
   */
  public void dispatchSingleEvent(final OutboxEvent record) {
    final Map<String, String> headers = new HashMap<>();
    headers.put(CommonConstant.STR_X_TRACE_ID, record.getTraceId());
    headers.put(CommonConstant.STR_X_AGGREGATE_TYPE, record.getAggregateType());
    headers.put(CommonConstant.STR_X_EVENT_TYPE, record.getEventType());

    boolean anySuccess = false;
    if (dispatchers.isEmpty()) {
      record.setStatus(EventConstant.OUTBOX_STATUS_PUBLISHED);
      entityManager.merge(record);
      recordOutboxMetric(record.getEventType(), EventConstant.OUTBOX_STATUS_PUBLISHED);
      return;
    }

    for (final OutboxEventDispatcherProvider dispatcher : dispatchers) {
      try {
        if (dispatcher.dispatch(record, headers)) {
          anySuccess = true;
        }
      } catch (final Exception ex) {
        log.warn(
            CommonConstant.STR_DISPATCHER_FAILED_FOR_OUTBOX_EVENT,
            dispatcher.getClass().getSimpleName(),
            record.getId(),
            ex.getMessage(),
            ex);
        record.setErrorMessage(ex.getMessage());
      }
    }

    if (anySuccess) {
      record.setStatus(EventConstant.OUTBOX_STATUS_PUBLISHED);
      recordOutboxMetric(record.getEventType(), EventConstant.OUTBOX_STATUS_PUBLISHED);
      entityManager.merge(record);
      return;
    }
    final int retries = record.getRetryCount() + CommonConstant.ONE;
    record.setRetryCount(retries);
    if (retries >= EventConstant.OUTBOX_MAX_RETRIES) {
      record.setStatus(EventConstant.OUTBOX_STATUS_FAILED);
      recordOutboxMetric(record.getEventType(), EventConstant.OUTBOX_STATUS_FAILED);
    } else {
      record.setStatus(EventConstant.OUTBOX_STATUS_PENDING);
    }
    entityManager.merge(record);
  }

  /** Records outbox dispatch outcome metrics when {@link #metricsHelper} is available. */
  public void recordOutboxMetric(final String eventType, final String status) {
    if (Objects.nonNull(metricsHelper)) {
      metricsHelper.recordOutboxDispatched(eventType, status);
    }
  }

  /** Increments pending outbox gauge when queueing an outbox record. */
  public void recordPendingMetricIncrement() {
    if (Objects.nonNull(metricsHelper)) {
      metricsHelper.incrementOutboxPendingCount();
    }
  }

  /** Updates pending outbox gauge from polled pending batch size. */
  public void recordPendingMetricSnapshot(final int pendingSize) {
    if (Objects.nonNull(metricsHelper)) {
      metricsHelper.updateOutboxPendingCount(pendingSize);
    }
  }

  /** Records total execution time for outbox batch dispatch. */
  public void recordOutboxDurationMetric(final long durationNanos) {
    if (Objects.nonNull(metricsHelper)) {
      metricsHelper.recordOutboxDispatchDuration(durationNanos);
    }
  }
}

