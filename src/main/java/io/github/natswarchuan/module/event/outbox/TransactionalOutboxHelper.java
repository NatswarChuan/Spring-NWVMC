package io.github.natswarchuan.module.event.outbox;

import com.fasterxml.jackson.databind.ObjectMapper;
import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.common.constant.EventConstant;
import io.github.natswarchuan.common.constant.LogConstant;
import io.github.natswarchuan.core.annotation.AutoComponent;
import io.github.natswarchuan.core.bridge.TransactionRuntimeBridge;
import io.github.natswarchuan.module.event.BaseEntityEvent;
import io.github.natswarchuan.module.event.EntityCreatedEvent;
import io.github.natswarchuan.module.event.EntityDeletedEvent;
import io.github.natswarchuan.module.event.EntityStateChangedEvent;
import io.github.natswarchuan.module.event.EntityUpdatedEvent;
import io.github.natswarchuan.module.metrics.helper.DynamicEntityMetricsHelper;
import jakarta.persistence.EntityManager;
import jakarta.transaction.Transactional;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

/**
 * Enterprise Transactional Outbox Helper recording and publishing events reliably.
 *
 * <p>Enqueues events in the same database transaction via {@link #enqueueOutboxEvent},
 * and dispatches events via {@link OutboxEventDispatcher} after commit.
 *
 * @author NatswarChuan
 * @version 0.0.1
 * @since 2026-11-06
 */
@Slf4j
@AutoComponent
@RequiredArgsConstructor
public class TransactionalOutboxHelper {

  private final EntityManager entityManager;
  private final ObjectMapper objectMapper;
  private final List<OutboxEventDispatcher> dispatchers;
  private final DynamicEntityMetricsHelper metricsHelper;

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
      log.debug("Enqueued transactional outbox event: aggregate={}, type={}", aggregateType, eventType);
      TransactionRuntimeBridge.executeAfterCommit(() -> dispatchPendingOutboxEvents(event));
    } catch (final Exception ex) {
      log.warn("Failed to serialize or enqueue outbox event: {}", ex.getMessage());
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
      log.debug("Unable to read entity identifier for outbox: {}", ex.getMessage());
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
   * Processes pending outbox events after transaction commit, ensuring at-least-once delivery.
   *
   * @param event domain event trigger
   */
  @Transactional(Transactional.TxType.REQUIRES_NEW)
  public void dispatchPendingOutboxEvents(final BaseEntityEvent<?> event) {
    final List<OutboxEvent> pendingEvents = entityManager.createQuery(
        "SELECT o FROM OutboxEvent o WHERE o.status = :status ORDER BY o.createdAt ASC",
        OutboxEvent.class
    )
    .setParameter("status", EventConstant.OUTBOX_STATUS_PENDING)
    .setMaxResults(EventConstant.OUTBOX_POLL_BATCH_SIZE)
    .getResultList();

    for (final OutboxEvent record : pendingEvents) {
      dispatchSingleEvent(record);
    }
  }

  /**
   * Dispatches a single outbox event through registered {@link OutboxEventDispatcher} instances.
   *
   * @param record outbox record
   */
  public void dispatchSingleEvent(final OutboxEvent record) {
    final Map<String, String> headers = new HashMap<>();
    headers.put("X-Trace-Id", record.getTraceId());
    headers.put("X-Aggregate-Type", record.getAggregateType());
    headers.put("X-Event-Type", record.getEventType());

    boolean anySuccess = false;
    if (dispatchers.isEmpty()) {
      record.setStatus(EventConstant.OUTBOX_STATUS_PUBLISHED);
      entityManager.merge(record);
      if (Objects.nonNull(metricsHelper)) {
        metricsHelper.recordOutboxDispatched(record.getEventType(), EventConstant.OUTBOX_STATUS_PUBLISHED);
      }
      return;
    }

    for (final OutboxEventDispatcher dispatcher : dispatchers) {
      try {
        final boolean ack = dispatcher.dispatch(record, headers);
        if (ack) {
          anySuccess = true;
        }
      } catch (final Exception ex) {
        log.warn("Dispatcher {} failed for outbox event {}: {}", dispatcher.getClass().getSimpleName(), record.getId(), ex.getMessage());
        record.setErrorMessage(ex.getMessage());
      }
    }

    if (anySuccess) {
      record.setStatus(EventConstant.OUTBOX_STATUS_PUBLISHED);
      if (Objects.nonNull(metricsHelper)) {
        metricsHelper.recordOutboxDispatched(record.getEventType(), EventConstant.OUTBOX_STATUS_PUBLISHED);
      }
    } else {
      final int retries = record.getRetryCount() + CommonConstant.ONE;
      record.setRetryCount(retries);
      if (retries >= EventConstant.OUTBOX_MAX_RETRIES) {
        record.setStatus(EventConstant.OUTBOX_STATUS_FAILED);
        if (Objects.nonNull(metricsHelper)) {
          metricsHelper.recordOutboxDispatched(record.getEventType(), EventConstant.OUTBOX_STATUS_FAILED);
        }
      }
    }
    entityManager.merge(record);
  }
}

