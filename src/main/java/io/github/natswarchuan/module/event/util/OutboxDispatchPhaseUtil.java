package io.github.natswarchuan.module.event.util;

import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.common.constant.EventConstant;
import io.github.natswarchuan.module.event.OutboxEvent;
import io.github.natswarchuan.module.event.dto.OutboxDispatchContextDto;
import io.github.natswarchuan.module.event.provider.OutboxEventDispatcherProvider;
import java.time.Instant;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import lombok.extern.slf4j.Slf4j;

/**
 * Pure stateless dispatcher utility executing external {@link OutboxEventDispatcherProvider} I/O
 * strictly outside active database transactions (Phase 2 of Outbox 2-Phase TX orchestration).
 *
 * @author NatswarChuan
 * @version 0.1.2
 * @since 2026-12-08
 */
@Slf4j
public final class OutboxDispatchPhaseUtil {

  private OutboxDispatchPhaseUtil() {
    throw new UnsupportedOperationException(CommonConstant.MSG_UTILITY_CLASS);
  }

  /**
   * Dispatches claimed {@link OutboxEvent} instances to all registered providers without holding DB
   * locks or open transactions, mutating detached status/retry/error metadata for Phase-3 persistence.
   *
   * @param claimedRecords claimed {@code PROCESSING} outbox rows
   * @param dispatchers configured outbox dispatcher providers
   */
  public static void dispatchClaimedOutsideTransaction(
      final List<OutboxEvent> claimedRecords, final List<OutboxEventDispatcherProvider> dispatchers) {
    dispatchClaimedOutsideTransaction(
        claimedRecords, OutboxDispatchContextDto.builder().dispatchers(dispatchers).build());
  }

  /** Dispatches claimed rows and Phase-2 CloudEvents strictly outside DB transactions. */
  public static void dispatchClaimedOutsideTransaction(
      final List<OutboxEvent> claimedRecords, final OutboxDispatchContextDto context) {
    if (Objects.isNull(claimedRecords)) {
      return;
    }
    for (final OutboxEvent record : claimedRecords) {
      dispatchSingleDetached(record, context);
    }
  }

  /** Executes outbound dispatch for one detached {@link OutboxEvent} row. */
  public static void dispatchSingleDetached(
      final OutboxEvent record, final List<OutboxEventDispatcherProvider> dispatchers) {
    dispatchSingleDetached(
        record, OutboxDispatchContextDto.builder().dispatchers(dispatchers).build());
  }

  /** Executes outbound dispatch and CloudEvent publication for one detached row with per-row isolation. */
  public static void dispatchSingleDetached(
      final OutboxEvent record, final OutboxDispatchContextDto context) {
    if (Objects.isNull(record)) {
      return;
    }
    final List<OutboxEventDispatcherProvider> dispatchers = context.getDispatchers();
    if (isNoDispatcherConfigured(dispatchers)) {
      if (Objects.equals(EventConstant.EVENT_KIND_CLOUDEVENT, record.getEventKind())) {
        final boolean published =
            OutboxCloudEventBridgeUtil.publishSingleCloudEventSafely(
                record, context.getFrameworkContext());
        applyFinalDetachedStatus(record, published);
        return;
      }
      log.warn(EventConstant.LOG_OUTBOX_NO_DISPATCHERS, record.getId());
      record.setStatus(EventConstant.OUTBOX_STATUS_PENDING);
      record.setLockedBy(null);
      record.setLockedAt(null);
      return;
    }
    final Map<String, String> headers = buildTraceHeaders(record);
    final boolean dispatchersOk = invokeAllDispatchers(record, headers, dispatchers);
    final boolean cloudOk =
        OutboxCloudEventBridgeUtil.publishSingleCloudEventSafely(
            record, context.getFrameworkContext());
    applyFinalDetachedStatus(record, resolveCombinedOutcome(dispatchersOk, cloudOk));
  }

  /** Combines dispatcher and CloudEvent delivery results without compound {@code if}. */
  public static boolean resolveCombinedOutcome(
      final boolean dispatchersOk, final boolean cloudOk) {
    if (!dispatchersOk) {
      return false;
    }
    return cloudOk;
  }

  /** Returns {@code true} when dispatcher provider list is null or empty. */
  public static boolean isNoDispatcherConfigured(
      final List<OutboxEventDispatcherProvider> dispatchers) {
    if (Objects.isNull(dispatchers)) {
      return true;
    }
    return dispatchers.isEmpty();
  }

  /** Constructs immutable trace/event propagation headers for external delivery. */
  public static Map<String, String> buildTraceHeaders(final OutboxEvent record) {
    final Map<String, String> headers = new HashMap<>();
    headers.put(CommonConstant.STR_X_TRACE_ID, record.getTraceId());
    headers.put(CommonConstant.STR_X_AGGREGATE_TYPE, record.getAggregateType());
    headers.put(CommonConstant.STR_X_EVENT_TYPE, record.getEventType());
    return headers;
  }

  /** Invokes registered external dispatchers sequentially; succeeds only when ALL return true. */
  public static boolean invokeAllDispatchers(
      final OutboxEvent record,
      final Map<String, String> headers,
      final List<OutboxEventDispatcherProvider> dispatchers) {
    boolean allSucceeded = true;
    for (final OutboxEventDispatcherProvider dispatcher : dispatchers) {
      if (!invokeSingleDispatcherSafely(record, headers, dispatcher)) {
        allSucceeded = false;
      }
    }
    return allSucceeded;
  }

  /** Invokes a single external dispatcher safely, recording error diagnostics without throwing. */
  public static boolean invokeSingleDispatcherSafely(
      final OutboxEvent record,
      final Map<String, String> headers,
      final OutboxEventDispatcherProvider dispatcher) {
    try {
      return dispatcher.dispatch(record, headers);
    } catch (final Exception ex) {
      log.warn(
          CommonConstant.STR_DISPATCHER_FAILED_FOR_OUTBOX_EVENT,
          dispatcher.getClass().getSimpleName(),
          record.getId(),
          ex.getMessage(),
          ex);
      record.setErrorMessage(truncateErrorMessage(ex.getMessage()));
      return false;
    }
  }

  /** Truncates diagnostic error messages to the database column cap preventing SQL truncation. */
  public static String truncateErrorMessage(final String rawMessage) {
    if (Objects.isNull(rawMessage)) {
      return null;
    }
    if (rawMessage.length() <= EventConstant.MAX_ERROR_MESSAGE_LENGTH) {
      return rawMessage;
    }
    return rawMessage.substring(CommonConstant.ZERO, EventConstant.MAX_ERROR_MESSAGE_LENGTH);
  }

  /** Updates detached {@link OutboxEvent} status, lease fields, and exponential retry backoff. */
  public static void applyFinalDetachedStatus(
      final OutboxEvent record, final boolean allSucceeded) {
    record.setLockedBy(null);
    record.setLockedAt(null);
    if (allSucceeded) {
      record.setStatus(EventConstant.OUTBOX_STATUS_PUBLISHED);
      record.setNextRetryAt(null);
      return;
    }
    final int currentRetries = resolveSafeRetryCount(record.getRetryCount());
    final int retries = currentRetries + CommonConstant.ONE;
    record.setRetryCount(retries);
    if (retries >= EventConstant.OUTBOX_MAX_RETRIES) {
      record.setStatus(EventConstant.OUTBOX_STATUS_FAILED);
      record.setNextRetryAt(null);
      return;
    }
    final long shift = Math.min(retries - CommonConstant.ONE, CommonConstant.TEN);
    final long rawDelay = EventConstant.OUTBOX_BACKOFF_BASE_SECONDS * (1L << shift);
    final long boundedDelay = Math.min(rawDelay, EventConstant.OUTBOX_BACKOFF_MAX_SECONDS);
    record.setNextRetryAt(Instant.now().plusSeconds(boundedDelay));
    record.setStatus(EventConstant.OUTBOX_STATUS_PENDING);
  }

  /** Returns zero when {@code retryCount} is {@code null} to prevent unboxing NPEs. */
  public static int resolveSafeRetryCount(final Integer retryCount) {
    if (Objects.isNull(retryCount)) {
      return CommonConstant.ZERO;
    }
    return retryCount;
  }

  /** Marks a {@code FAILED} outbox row {@code SKIPPED} to unblock FIFO ordering without schema changes. */
  public static boolean skipFailedEvent(final OutboxEvent record) {
    if (Objects.isNull(record)) {
      return false;
    }
    if (!Objects.equals(EventConstant.OUTBOX_STATUS_FAILED, record.getStatus())) {
      return false;
    }
    record.setStatus(EventConstant.OUTBOX_STATUS_SKIPPED);
    record.setLockedBy(null);
    record.setLockedAt(null);
    record.setNextRetryAt(null);
    return true;
  }

  /** Requeues a {@code FAILED} or {@code SKIPPED} outbox row back to {@code PENDING} with reset retries. */
  public static boolean requeueFailedEvent(final OutboxEvent record) {
    if (Objects.isNull(record)) {
      return false;
    }
    final boolean isFailed = Objects.equals(EventConstant.OUTBOX_STATUS_FAILED, record.getStatus());
    final boolean isSkipped =
        Objects.equals(EventConstant.OUTBOX_STATUS_SKIPPED, record.getStatus());
    if (!isFailed) {
      if (!isSkipped) {
        return false;
      }
    }
    record.setStatus(EventConstant.OUTBOX_STATUS_PENDING);
    record.setRetryCount(CommonConstant.ZERO);
    record.setLockedBy(null);
    record.setLockedAt(null);
    record.setNextRetryAt(null);
    record.setErrorMessage(null);
    return true;
  }
}
