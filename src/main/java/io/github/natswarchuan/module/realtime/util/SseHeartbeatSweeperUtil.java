package io.github.natswarchuan.module.realtime.util;

import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.common.constant.EventConstant;
import io.github.natswarchuan.common.constant.SecurityConstant;
import io.github.natswarchuan.common.constant.StandardHttpStatus;
import io.github.natswarchuan.config.properties.RealtimeStreamingProperties;
import io.github.natswarchuan.exception.BaseBusinessException;
import io.github.natswarchuan.module.realtime.helper.SseEmitterRegistryHelper;
import java.lang.ref.WeakReference;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;
import lombok.extern.slf4j.Slf4j;

/**
 * Pure Java daemon heartbeat sweeper and global capacity guard for SSE emitter registries.
 * Shuts down automatically when the owning {@link SseEmitterRegistryHelper} is collected.
 *
 * @author NatswarChuan
 * @version 0.1.6
 * @since 2026-12-28
 */
@Slf4j
public final class SseHeartbeatSweeperUtil {

  private SseHeartbeatSweeperUtil() {
    throw new UnsupportedOperationException(CommonConstant.MSG_UTILITY_CLASS);
  }

  /** Resolves global SSE emitter ceiling across all entities and tenants. */
  public static int resolveMaxTotalEmittersLimit(final RealtimeStreamingProperties realtime) {
    if (Objects.isNull(realtime)) {
      return EventConstant.DEFAULT_MAX_TOTAL_SSE_EMITTERS;
    }
    final int configured = realtime.getMaxTotalEmitters();
    if (configured <= CommonConstant.ZERO) {
      return EventConstant.DEFAULT_MAX_TOTAL_SSE_EMITTERS;
    }
    return configured;
  }

  /** Throws HTTP 429 when active SSE emitter totals meet or exceed the global ceiling. */
  public static void assertGlobalCapacityAvailable(
      final int activeTotal, final RealtimeStreamingProperties realtime) {
    if (activeTotal >= resolveMaxTotalEmittersLimit(realtime)) {
      throw new BaseBusinessException(
          StandardHttpStatus.TOO_MANY_REQUESTS,
          SecurityConstant.ERR_TOO_MANY_REQUESTS,
          SecurityConstant.MSG_TOO_MANY_REQUESTS);
    }
  }

  /** Resolves effective periodic SSE heartbeat sweep interval in seconds. */
  public static long resolveSweepIntervalSeconds(final RealtimeStreamingProperties realtime) {
    if (Objects.isNull(realtime)) {
      return EventConstant.DEFAULT_SSE_HEARTBEAT_SECONDS;
    }
    final long configured = realtime.getHeartbeatSeconds();
    if (configured <= CommonConstant.ZERO_LONG) {
      return EventConstant.DEFAULT_SSE_HEARTBEAT_SECONDS;
    }
    return Math.max(EventConstant.MIN_SSE_SWEEP_INTERVAL_SECONDS, configured);
  }

  /** Lazily starts the weak daemon heartbeat sweeper at most once per registry instance. */
  public static void ensureWeakSweeperStarted(
      final AtomicReference<ScheduledExecutorService> sweeperRef,
      final SseEmitterRegistryHelper registryHelper,
      final RealtimeStreamingProperties realtime) {
    if (Objects.nonNull(sweeperRef.get())) {
      return;
    }
    final ScheduledExecutorService created =
        startWeakSweeper(registryHelper, resolveSweepIntervalSeconds(realtime));
    if (!sweeperRef.compareAndSet(null, created)) {
      created.shutdownNow();
    }
  }

  /** Starts a daemon sweeper holding only a {@link WeakReference} to the SSE registry helper. */
  public static ScheduledExecutorService startWeakSweeper(
      final SseEmitterRegistryHelper registryHelper, final long intervalSeconds) {
    final long safeInterval =
        Math.max(EventConstant.MIN_SSE_SWEEP_INTERVAL_SECONDS, intervalSeconds);
    final WeakReference<SseEmitterRegistryHelper> ref = new WeakReference<>(registryHelper);
    final ScheduledExecutorService executor =
        Executors.newSingleThreadScheduledExecutor(
            runnable -> {
              final Thread thread = new Thread(runnable, EventConstant.SSE_SWEEPER_THREAD_NAME);
              thread.setDaemon(true);
              return thread;
            });
    executor.scheduleWithFixedDelay(
        () -> runSweepTick(ref, executor), safeInterval, safeInterval, TimeUnit.SECONDS);
    return executor;
  }

  /** Executes one heartbeat sweep tick or shuts down {@code executor} when owner was collected. */
  public static void runSweepTick(
      final WeakReference<SseEmitterRegistryHelper> helperRef,
      final ScheduledExecutorService executor) {
    final SseEmitterRegistryHelper helper = helperRef.get();
    if (Objects.isNull(helper)) {
      log.debug(EventConstant.LOG_SSE_SWEEPER_GC_SHUTDOWN);
      executor.shutdownNow();
      return;
    }
    try {
      helper.sweepHalfOpenConnections();
    } catch (final Exception ex) {
      log.debug(
          EventConstant.LOG_SSE_ERROR, EventConstant.SSE_EVENT_NAME_HEARTBEAT, ex.getMessage());
    }
  }

  /** Sends periodic heartbeat frames across all channels, pruning half-open dead emitters. */
  public static void sweepAllChannels(
      final ConcurrentHashMap<String, CopyOnWriteArrayList<Object>> emitterMap,
      final SseEmitterRegistryHelper registryHelper) {
    final Object heartbeat =
        SseEmitterReflectionUtil.buildSseEvent(
            EventConstant.SSE_EVENT_NAME_HEARTBEAT, null, EventConstant.SSE_HEARTBEAT_DATA);
    for (final Map.Entry<String, CopyOnWriteArrayList<Object>> entry : emitterMap.entrySet()) {
      final String channelKey = entry.getKey();
      for (final Object emitter : entry.getValue()) {
        if (!SseEmitterReflectionUtil.sendEventObject(channelKey, emitter, heartbeat)) {
          registryHelper.removeEmitterByChannelKey(channelKey, emitter);
        }
      }
    }
  }
}
