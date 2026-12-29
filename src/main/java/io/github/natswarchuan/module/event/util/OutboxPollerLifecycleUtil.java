package io.github.natswarchuan.module.event.util;

import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.common.constant.EventConstant;
import io.github.natswarchuan.module.event.helper.TransactionalOutboxHelper;
import java.lang.ref.WeakReference;
import java.util.Objects;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import lombok.extern.slf4j.Slf4j;

/**
 * Pure Java daemon {@link ScheduledExecutorService} lifecycle manager polling pending/stale
 * Transactional Outbox events using {@link WeakReference} handles so stopped contexts never leak.
 *
 * @author NatswarChuan
 * @version 0.1.6
 * @since 2026-12-21
 */
@Slf4j
public final class OutboxPollerLifecycleUtil {

  private OutboxPollerLifecycleUtil() {
    throw new UnsupportedOperationException(CommonConstant.MSG_UTILITY_CLASS);
  }

  /** Starts a single-thread daemon outbox poller for {@code applicationContext} once. */
  public static synchronized void startPoller(
      final Object applicationContext, final TransactionalOutboxHelper outboxHelper) {
    if (Objects.isNull(applicationContext)) {
      return;
    }
    if (Objects.isNull(outboxHelper)) {
      return;
    }
    if (EventConstant.ACTIVE_OUTBOX_POLLERS.containsKey(applicationContext)) {
      return;
    }
    final WeakReference<Object> contextRef = new WeakReference<>(applicationContext);
    final WeakReference<TransactionalOutboxHelper> helperRef = new WeakReference<>(outboxHelper);
    final ScheduledExecutorService executor = createDaemonExecutor();
    executor.scheduleWithFixedDelay(
        () -> runSafePollTick(contextRef, helperRef, executor),
        EventConstant.OUTBOX_POLLER_INTERVAL_SECONDS,
        EventConstant.OUTBOX_POLLER_INTERVAL_SECONDS,
        TimeUnit.SECONDS);
    EventConstant.ACTIVE_OUTBOX_POLLERS.put(applicationContext, executor);
    EventConstant.ACTIVE_OUTBOX_HELPERS.put(applicationContext, helperRef);
  }

  /** Builds a single-thread daemon executor named for outbox polling diagnostics. */
  public static ScheduledExecutorService createDaemonExecutor() {
    return Executors.newSingleThreadScheduledExecutor(
        runnable -> {
          final Thread thread = new Thread(runnable, EventConstant.OUTBOX_POLLER_THREAD_NAME);
          thread.setDaemon(true);
          return thread;
        });
  }

  /** Executes a poll tick and self-terminates when the owning helper/context is collected. */
  public static void runSafePollTick(
      final WeakReference<Object> contextRef,
      final WeakReference<TransactionalOutboxHelper> helperRef,
      final ScheduledExecutorService executor) {
    final TransactionalOutboxHelper helper = helperRef.get();
    if (Objects.isNull(helper)) {
      log.debug(EventConstant.LOG_OUTBOX_POLLER_GC_SHUTDOWN);
      removeDereferencedContext(contextRef.get(), executor);
      executor.shutdownNow();
      return;
    }
    runSafePollTick(helper);
  }

  /** Removes a stale poller entry while guarding against null keys. */
  public static synchronized void removeDereferencedContext(
      final Object context, final ScheduledExecutorService executor) {
    if (Objects.nonNull(context)) {
      EventConstant.ACTIVE_OUTBOX_POLLERS.remove(context, executor);
      EventConstant.ACTIVE_OUTBOX_HELPERS.remove(context);
      return;
    }
    EventConstant.ACTIVE_OUTBOX_POLLERS.entrySet().removeIf(entry -> entry.getValue() == executor);
  }

  /** Executes a single isolated outbox poll tick binding a UUIDv7 MDC {@code traceId}. */
  public static void runSafePollTick(final TransactionalOutboxHelper outboxHelper) {
    final String previousTrace = org.slf4j.MDC.get(CommonConstant.KEY_TRACE_ID);
    org.slf4j.MDC.put(
        CommonConstant.KEY_TRACE_ID,
        io.github.natswarchuan.common.util.UuidUtil.generateUuidV7String());
    try {
      outboxHelper.dispatchPendingOutboxEvents(null);
    } catch (final Exception ex) {
      log.debug(EventConstant.LOG_OUTBOX_POLL_TICK_FAILED, ex.getMessage(), ex);
    } finally {
      restoreMdcTrace(previousTrace);
    }
  }

  /** Restores previous MDC trace identifier or clears it after a background poll tick. */
  public static void restoreMdcTrace(final String previousTrace) {
    if (Objects.isNull(previousTrace)) {
      org.slf4j.MDC.remove(CommonConstant.KEY_TRACE_ID);
      return;
    }
    org.slf4j.MDC.put(CommonConstant.KEY_TRACE_ID, previousTrace);
  }

  /** Signals {@code outboxHelper.shutdown()} first, then stops the daemon executor cleanly. */
  public static synchronized void stopPoller(final Object applicationContext) {
    if (Objects.isNull(applicationContext)) {
      return;
    }
    final WeakReference<TransactionalOutboxHelper> helperRef =
        EventConstant.ACTIVE_OUTBOX_HELPERS.remove(applicationContext);
    if (Objects.nonNull(helperRef)) {
      final TransactionalOutboxHelper helper = helperRef.get();
      if (Objects.nonNull(helper)) {
        helper.shutdown();
      }
    }
    final ScheduledExecutorService executor =
        EventConstant.ACTIVE_OUTBOX_POLLERS.remove(applicationContext);
    if (Objects.nonNull(executor)) {
      executor.shutdownNow();
    }
  }
}
