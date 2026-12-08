package io.github.natswarchuan.module.event.util;

import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.common.constant.EventConstant;
import io.github.natswarchuan.module.event.OutboxEvent;
import io.github.natswarchuan.module.event.provider.OutboxEventDispatcherProvider;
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
    if (Objects.isNull(claimedRecords)) {
      return;
    }
    for (final OutboxEvent record : claimedRecords) {
      dispatchSingleDetached(record, dispatchers);
    }
  }

  /** Executes outbound dispatch for one detached {@link OutboxEvent} row. */
  public static void dispatchSingleDetached(
      final OutboxEvent record, final List<OutboxEventDispatcherProvider> dispatchers) {
    if (Objects.isNull(record)) {
      return;
    }
    if (isNoDispatcherConfigured(dispatchers)) {
      record.setStatus(EventConstant.OUTBOX_STATUS_PUBLISHED);
      return;
    }
    final Map<String, String> headers = buildTraceHeaders(record);
    final boolean anySuccess = invokeAllDispatchers(record, headers, dispatchers);
    applyFinalDetachedStatus(record, anySuccess);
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

  /** Invokes registered external dispatchers sequentially, capturing any provider error message. */
  public static boolean invokeAllDispatchers(
      final OutboxEvent record,
      final Map<String, String> headers,
      final List<OutboxEventDispatcherProvider> dispatchers) {
    boolean anySuccess = false;
    for (final OutboxEventDispatcherProvider dispatcher : dispatchers) {
      if (invokeSingleDispatcherSafely(record, headers, dispatcher)) {
        anySuccess = true;
      }
    }
    return anySuccess;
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
      record.setErrorMessage(ex.getMessage());
      return false;
    }
  }

  /** Updates detached {@link OutboxEvent} status and retry counters from delivery result. */
  public static void applyFinalDetachedStatus(final OutboxEvent record, final boolean anySuccess) {
    if (anySuccess) {
      record.setStatus(EventConstant.OUTBOX_STATUS_PUBLISHED);
      return;
    }
    final int retries = record.getRetryCount() + CommonConstant.ONE;
    record.setRetryCount(retries);
    if (retries >= EventConstant.OUTBOX_MAX_RETRIES) {
      record.setStatus(EventConstant.OUTBOX_STATUS_FAILED);
      return;
    }
    record.setStatus(EventConstant.OUTBOX_STATUS_PENDING);
  }
}
