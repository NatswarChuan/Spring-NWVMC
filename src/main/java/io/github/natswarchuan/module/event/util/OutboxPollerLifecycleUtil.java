package io.github.natswarchuan.module.event.util;

import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.common.constant.EventConstant;
import io.github.natswarchuan.module.event.helper.TransactionalOutboxHelper;
import java.util.Objects;
import java.util.WeakHashMap;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import lombok.extern.slf4j.Slf4j;

/**
 * Pure Java daemon {@link ScheduledExecutorService} lifecycle manager polling pending/stale
 * Transactional Outbox events outside Spring {@code @Scheduled} imports.
 *
 * @author NatswarChuan
 * @version 0.1.4
 * @since 2026-12-21
 */
@Slf4j
public final class OutboxPollerLifecycleUtil {

  private static WeakHashMap<Object, ScheduledExecutorService> activePollers = new WeakHashMap<>();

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
    if (activePollers.containsKey(applicationContext)) {
      return;
    }
    final ScheduledExecutorService executor =
        Executors.newSingleThreadScheduledExecutor(
            runnable -> {
              final Thread thread = new Thread(runnable, EventConstant.OUTBOX_POLLER_THREAD_NAME);
              thread.setDaemon(true);
              return thread;
            });
    executor.scheduleWithFixedDelay(
        () -> runSafePollTick(outboxHelper),
        EventConstant.OUTBOX_POLLER_INTERVAL_SECONDS,
        EventConstant.OUTBOX_POLLER_INTERVAL_SECONDS,
        TimeUnit.SECONDS);
    activePollers.put(applicationContext, executor);
  }

  /** Executes a single isolated outbox poll tick without crashing the scheduler thread. */
  public static void runSafePollTick(final TransactionalOutboxHelper outboxHelper) {
    try {
      outboxHelper.dispatchPendingOutboxEvents(null);
    } catch (final Exception ex) {
      log.debug(CommonConstant.STR_FAILED_TO_SERIALIZE_OR_ENQUEUE_OUTBO, ex.getMessage(), ex);
    }
  }

  /** Cleanly shuts down the daemon outbox poller associated with {@code applicationContext}. */
  public static synchronized void stopPoller(final Object applicationContext) {
    if (Objects.isNull(applicationContext)) {
      return;
    }
    final ScheduledExecutorService executor = activePollers.remove(applicationContext);
    if (Objects.nonNull(executor)) {
      executor.shutdownNow();
    }
  }
}
