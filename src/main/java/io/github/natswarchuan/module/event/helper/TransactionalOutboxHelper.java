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
import io.github.natswarchuan.common.util.UuidUtil;
import io.github.natswarchuan.module.event.util.OutboxDispatchPhaseUtil;
import io.github.natswarchuan.module.event.util.OutboxLeaseClaimUtil;
import io.github.natswarchuan.module.metrics.helper.DynamicEntityMetricsHelper;
import io.github.natswarchuan.module.security.util.FieldDetachedCopyUtil;
import jakarta.persistence.EntityManager;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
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
public final class TransactionalOutboxHelper
    implements io.github.natswarchuan.module.event.listener.EntityDomainEventListener {

  private final EntityManager entityManager;
  private final ObjectMapper objectMapper;
  private final List<OutboxEventDispatcherProvider> dispatchers;
  private final DynamicEntityMetricsHelper metricsHelper;
  private final RuntimeContext frameworkContext;
  private final ReentrantLock outboxDispatchLock = new ReentrantLock();
  private final AtomicBoolean drainRequested = new AtomicBoolean(false);
  private final AtomicBoolean shuttingDown = new AtomicBoolean(false);

  /** Requests graceful shutdown so new post-commit outbox drain cycles do not begin. */
  public void shutdown() { shuttingDown.set(true); }

  /** {@inheritDoc} */
  @Override
  public void onEntityEvent(final BaseEntityEvent<?> event) { onDomainEvent(event); }

  /** {@inheritDoc} */
  @Override
  public int getOrder() { return 10; }

  /** Persists a CNCF CloudEvent envelope durably into {@code tbl_outbox_events}. */
  public <T> void enqueueCloudEvent(
      final io.github.natswarchuan.module.event.dto.CloudEventEnvelopeDto<T> envelope) {
    if (Objects.isNull(envelope)) { return; }
    final Object detachedData = FieldDetachedCopyUtil.createDetachedCopy(envelope.getData());
    final String json = serializeDetachedPayload(detachedData, envelope.getType());
    entityManager.persist(io.github.natswarchuan.module.event.util.OutboxCloudEventBridgeUtil.toCloudOutboxEntity(envelope, json));
    recordPendingMetricIncrement();
    TransactionRuntimeBridge.executeAfterCommit(() -> dispatchPendingAfterCommitSafely(null));
  }

  /** Enqueues domain events into the transactional outbox table before tx commit. */
  public void onDomainEvent(final BaseEntityEvent<?> event) {
    if (Objects.isNull(event)) { return; }
    if (Objects.isNull(event.getEntity())) { return; }
    enqueueOutboxEvent(event);
  }
  /** Persists outbox record atomically in active tx and schedules delivery after commit. */
  public void enqueueOutboxEvent(final BaseEntityEvent<?> event) {
    final String aggregateType = event.getEntityClass().getSimpleName();
    final String aggregateId = resolveAggregateId(event.getEntity());
    final String eventType = resolveEventType(event);
    final Object detachedSnapshot = FieldDetachedCopyUtil.createDetachedCopy(event.getEntity());
    final String payloadJson = serializeDetachedPayload(detachedSnapshot, aggregateType);
    final OutboxEvent outboxRecord = OutboxEvent.builder()
        .aggregateType(aggregateType).aggregateId(aggregateId).eventType(eventType)
        .status(EventConstant.OUTBOX_STATUS_PENDING).retryCount(CommonConstant.ZERO)
        .payload(payloadJson).traceId(event.getTraceId()).build();
    entityManager.persist(outboxRecord);
    recordPendingMetricIncrement();
    log.debug(CommonConstant.STR_ENQUEUED_TRANSACTIONAL_OUTBOX_EVENT, aggregateType, eventType);
    TransactionRuntimeBridge.executeAfterCommit(() -> dispatchPendingAfterCommitSafely(event));
  }
  /** Isolates post-commit outbox dispatch errors so committed business transactions never fail. */
  public void dispatchPendingAfterCommitSafely(final BaseEntityEvent<?> event) {
    try {
      dispatchPendingOutboxEvents(event);
    } catch (final Exception ex) {
      log.error(EventConstant.LOG_OUTBOX_AFTER_COMMIT_ERROR, ex.getMessage(), ex);
    }
  }
  /** Serializes a detached outbox snapshot into JSON, propagating failures so Tx1 rolls back. */
  public String serializeDetachedPayload(final Object detachedSnapshot, final String aggregateType) {
    try {
      return objectMapper.writeValueAsString(detachedSnapshot);
    } catch (final Exception ex) {
      log.error(CommonConstant.STR_FAILED_TO_SERIALIZE_OR_ENQUEUE_OUTBO, ex.getMessage(), ex);
      throw new ProxyInvocationException(aggregateType, ex);
    }
  }
  /** Resolves the primary key or identifier string from an entity instance. */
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

  /** Determines semantic event type string from event class. */
  public String resolveEventType(final BaseEntityEvent<?> event) {
    if (event instanceof EntityCreatedEvent<?>) { return EventConstant.EVENT_TYPE_CREATED; }
    if (event instanceof EntityUpdatedEvent<?>) { return EventConstant.EVENT_TYPE_UPDATED; }
    if (event instanceof EntityDeletedEvent<?>) { return EventConstant.EVENT_TYPE_DELETED; }
    if (event instanceof EntityStateChangedEvent<?>) { return EventConstant.EVENT_TYPE_STATE_CHANGED; }
    return event.getClass().getSimpleName();
  }
  /** Signals the outbox drainer after commit and drains bounded cycles in isolated tx. */
  public void dispatchPendingOutboxEvents(final BaseEntityEvent<?> event) {
    if (shuttingDown.get()) {
      return;
    }
    drainRequested.set(true);
    int cycles = CommonConstant.ZERO;
    while (drainRequested.get()) {
      if (shuttingDown.get()) {
        return;
      }
      if (cycles >= EventConstant.MAX_DRAIN_CYCLES_PER_TRIGGER) {
        return;
      }
      if (!outboxDispatchLock.tryLock()) {
        return;
      }
      final long startNanos = System.nanoTime();
      try {
        while (drainRequested.getAndSet(false)) {
          executeSingleOutboxDrainCycle();
          cycles = cycles + CommonConstant.ONE;
          if (cycles >= EventConstant.MAX_DRAIN_CYCLES_PER_TRIGGER) {
            break;
          }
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

  /** Executes strict 3-phase fenced outbox drain with external I/O strictly outside DB tx. */
  public void executeSingleOutboxDrainCycle() throws Throwable {
    final List<OutboxEvent> claimedBatch =
        TransactionRuntimeBridge.executeInNewTransaction(
            frameworkContext, this::claimPendingOutboxBatch);
    if (Objects.isNull(claimedBatch)) {
      return;
    }
    if (claimedBatch.isEmpty()) {
      return;
    }
    final Map<UUID, String> leaseOwners = captureLeaseOwners(claimedBatch);
    final io.github.natswarchuan.module.event.dto.OutboxDispatchContextDto dispatchContext =
        io.github.natswarchuan.module.event.dto.OutboxDispatchContextDto.builder()
            .dispatchers(dispatchers)
            .frameworkContext(frameworkContext)
            .build();
    OutboxDispatchPhaseUtil.dispatchClaimedOutsideTransaction(claimedBatch, dispatchContext);
    TransactionRuntimeBridge.executeInNewTransaction(
        frameworkContext, () -> persistClaimedAndCollectPublished(claimedBatch, leaseOwners));
  }

  /** Captures worker lease ownership identifiers prior to Phase-2 clearing. */
  public Map<UUID, String> captureLeaseOwners(final List<OutboxEvent> claimedBatch) {
    return OutboxLeaseClaimUtil.captureLeaseOwners(claimedBatch);
  }

  /** Tx1: Queries eligible pending/expired-lease rows with head-of-line aggregate ordering. */
  public List<OutboxEvent> claimPendingOutboxBatch() {
    final Instant now = Instant.now();
    final List<OutboxEvent> pendingEvents = OutboxLeaseClaimUtil.fetchEligibleEvents(entityManager, now);
    recordPendingMetricSnapshot(pendingEvents.size());
    return OutboxLeaseClaimUtil.claimAndDetachBatch(entityManager, pendingEvents, now);
  }

  /** Backward-compatible Phase-3 persistence delegating with an empty lease-owner map. */
  public Void persistClaimedOutcomes(final List<OutboxEvent> claimedBatch) {
    persistClaimedAndCollectPublished(claimedBatch, java.util.Collections.emptyMap());
    return null;
  }

  /** Tx2: Persists delivery outcomes via fenced UPDATE verifying lease ownership. */
  public Void persistClaimedOutcomes(
      final List<OutboxEvent> claimedBatch, final Map<UUID, String> leaseOwners) {
    persistClaimedAndCollectPublished(claimedBatch, leaseOwners);
    return null;
  }

  /** Tx2: Persists delivery outcomes and returns fenced-published rows for post-tx fan-out. */
  public List<OutboxEvent> persistClaimedAndCollectPublished(
      final List<OutboxEvent> claimedBatch, final Map<UUID, String> leaseOwners) {
    final List<OutboxEvent> published = new java.util.ArrayList<>();
    for (final OutboxEvent record : claimedBatch) {
      final String expectedOwner = OutboxLeaseClaimUtil.readExpectedOwner(leaseOwners, record);
      if (!OutboxLeaseClaimUtil.finishWithFencedLease(entityManager, record, expectedOwner)) {
        log.warn(EventConstant.LOG_OUTBOX_FENCED_MISS, record.getId(), expectedOwner);
        continue;
      }
      if (Objects.equals(record.getStatus(), EventConstant.OUTBOX_STATUS_PUBLISHED)) {
        published.add(record);
        recordOutboxMetric(record.getEventType(), EventConstant.OUTBOX_STATUS_PUBLISHED);
      }
      if (Objects.equals(record.getStatus(), EventConstant.OUTBOX_STATUS_FAILED)) {
        recordOutboxMetric(record.getEventType(), EventConstant.OUTBOX_STATUS_FAILED);
      }
    }
    return published;
  }

  /** Atomically transitions a pending or expired-lease outbox row to {@code PROCESSING}. */
  public boolean claimOutboxEventForDispatch(final OutboxEvent record) {
    return OutboxLeaseClaimUtil.claimWithLease(
        entityManager, record, UuidUtil.generateUuidV7().toString());
  }
  /** Dispatches a single outbox event directly and merges its status for standalone unit tests. */
  public void dispatchSingleEvent(final OutboxEvent record) {
    OutboxDispatchPhaseUtil.dispatchSingleDetached(record, dispatchers);
    if (Objects.equals(record.getStatus(), EventConstant.OUTBOX_STATUS_PUBLISHED)) {
      recordOutboxMetric(record.getEventType(), EventConstant.OUTBOX_STATUS_PUBLISHED);
    }
    if (Objects.equals(record.getStatus(), EventConstant.OUTBOX_STATUS_FAILED)) {
      recordOutboxMetric(record.getEventType(), EventConstant.OUTBOX_STATUS_FAILED);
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

