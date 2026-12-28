package io.github.natswarchuan.module.realtime.helper;


import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.common.constant.EventConstant;
import io.github.natswarchuan.common.constant.LogConstant;
import io.github.natswarchuan.common.constant.RateLimitConstant;
import io.github.natswarchuan.config.properties.ControllerToApiProperties;
import io.github.natswarchuan.config.properties.RealtimeStreamingProperties;
import io.github.natswarchuan.core.annotation.AutoComponent;
import io.github.natswarchuan.module.metrics.helper.DynamicEntityMetricsHelper;
import io.github.natswarchuan.module.realtime.dto.SseEmitterRegistrationDto;
import io.github.natswarchuan.module.realtime.dto.SseTenantBroadcastDto;
import io.github.natswarchuan.module.realtime.util.SseChannelRegistryUtil;
import io.github.natswarchuan.module.realtime.util.SseEmitterReflectionUtil;
import io.github.natswarchuan.module.realtime.util.SseHeartbeatSweeperUtil;
import java.util.List;
import java.util.Objects;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.atomic.AtomicReference;
import lombok.extern.slf4j.Slf4j;

/**
 * Pure Java helper managing lifecycle and coordinating broadcast Server-Sent Events (SSE) real-time.
 *
 * <p>Contains zero compile-time Spring WebMVC imports, dynamically delegating to host SseEmitter via reflection.
 *
 * @author NatswarChuan
 * @version 0.0.1
 * @since 2026-11-08
 */
@Slf4j
@AutoComponent
public final class SseEmitterRegistryHelper {

  private final ConcurrentHashMap<String, CopyOnWriteArrayList<Object>> emitterMap =
      new ConcurrentHashMap<>();
  private final AtomicReference<ScheduledExecutorService> sweeperRef = new AtomicReference<>();
  private final ControllerToApiProperties frameworkProperties;
  private final DynamicEntityMetricsHelper metricsHelper;

  /** Initializes standalone SSE registry without external properties or metrics wiring. */
  public SseEmitterRegistryHelper() {
    this(null, null);
  }

  /**
   * Initializes SSE registry with runtime streaming properties and Micrometer metrics helper.
   *
   * @param frameworkProperties framework configuration properties
   * @param metricsHelper observability metrics helper
   */
  public SseEmitterRegistryHelper(
      final ControllerToApiProperties frameworkProperties,
      final DynamicEntityMetricsHelper metricsHelper) {
    this.frameworkProperties = frameworkProperties;
    this.metricsHelper = metricsHelper;
  }

  /**
   * Resolves configured streaming properties when available.
   *
   * @return streaming configuration or {@code null} in standalone mode
   */
  public RealtimeStreamingProperties resolveRealtimeProperties() {
    if (Objects.isNull(frameworkProperties)) {
      return null;
    }
    return frameworkProperties.getRealtime();
  }

  /**
   * Checks whether SSE streaming is enabled by runtime configuration.
   *
   * @return {@code true} when SSE is enabled or running standalone
   */
  public boolean isSseStreamingEnabled() {
    final RealtimeStreamingProperties realtime = resolveRealtimeProperties();
    if (Objects.isNull(realtime)) {
      return true;
    }
    return realtime.isSseEnabled();
  }

  /**
   * Resolves configured maximum concurrent SSE emitters allowed per entity.
   *
   * @return positive emitter limit
   */
  public int resolveMaxEmittersLimit() {
    final RealtimeStreamingProperties realtime = resolveRealtimeProperties();
    if (Objects.isNull(realtime)) {
      return EventConstant.DEFAULT_MAX_SSE_EMITTERS_PER_ENTITY;
    }
    final int configured = realtime.getMaxEmittersPerEntity();
    if (configured <= CommonConstant.ZERO) {
      return EventConstant.DEFAULT_MAX_SSE_EMITTERS_PER_ENTITY;
    }
    return configured;
  }

  /**
   * Resolves emitter idle timeout scaled from configured heartbeat interval.
   *
   * @return emitter timeout in milliseconds
   */
  public long resolveSseTimeoutMillis() {
    final RealtimeStreamingProperties realtime = resolveRealtimeProperties();
    if (Objects.isNull(realtime)) {
      return EventConstant.DEFAULT_SSE_TIMEOUT_MILLIS;
    }
    final long heartbeat = realtime.getHeartbeatSeconds();
    if (heartbeat <= CommonConstant.ZERO_LONG) {
      return EventConstant.DEFAULT_SSE_TIMEOUT_MILLIS;
    }
    return heartbeat * EventConstant.DEFAULT_SSE_TIMEOUT_MULTIPLIER * RateLimitConstant.MILLIS_PER_SECOND;
  }

  /** Sweeps half-open SSE peers across active channels via {@code SseHeartbeatSweeperUtil}. */
  public void sweepHalfOpenConnections() {
    SseHeartbeatSweeperUtil.sweepAllChannels(emitterMap, this);
  }

  /** Registers a new SSE connection for target entity type reflectively. */
  @SuppressWarnings(CommonConstant.SUPPRESS_UNCHECKED)
  public <T> T createEmitter(final String entityName) {
    final String channelKey =
        SseEmitterReflectionUtil.resolveScopedChannelKey(
            entityName, SseEmitterReflectionUtil.captureActiveTenantId());
    log.debug(LogConstant.START_ENTITY_OPERATION, CommonConstant.OP_SSE_CREATE, entityName, channelKey);
    if (!isSseStreamingEnabled()) {
      log.debug(LogConstant.FINISH_ENTITY_OPERATION, CommonConstant.OP_SSE_CREATE, channelKey);
      return null;
    }
    SseHeartbeatSweeperUtil.assertGlobalCapacityAvailable(
        computeTotalActiveCount(), resolveRealtimeProperties());
    SseHeartbeatSweeperUtil.ensureWeakSweeperStarted(sweeperRef, this, resolveRealtimeProperties());
    final Object emitter = instantiateSseEmitter();
    if (Objects.isNull(emitter)) {
      return null;
    }
    SseChannelRegistryUtil.addEmitterAtomically(
        SseEmitterRegistrationDto.builder()
            .emitterMap(emitterMap).channelKey(channelKey)
            .emitter(emitter).maxPerEntity(resolveMaxEmittersLimit()).build());
    registerCallbacks(channelKey, emitter);
    sendHeartbeat(channelKey, emitter);
    syncRealtimeConnectionMetric();
    log.debug(LogConstant.FINISH_ENTITY_OPERATION, CommonConstant.OP_SSE_CREATE, channelKey);
    return (T) emitter;
  }

  /**
   * Instantiates host SseEmitter reflectively via {@link SseEmitterReflectionUtil}.
   *
   * @return SseEmitter instance or null
   */
  public Object instantiateSseEmitter() {
    return SseEmitterReflectionUtil.instantiateSseEmitter(resolveSseTimeoutMillis());
  }

  /**
   * Registers completion, timeout, and error callbacks keyed by exact channel key to avoid tenant
   * prefix duplication.
   *
   * @param channelKey resolved channel key
   * @param emitter target SseEmitter instance
   */
  public void registerCallbacks(final String channelKey, final Object emitter) {
    SseEmitterReflectionUtil.registerCallbacks(
        emitter, () -> removeEmitterByChannelKey(channelKey, emitter));
  }

  /**
   * Sends initial heartbeat SSE event to verify connection readiness.
   *
   * @param channelKey resolved channel key
   * @param emitter target SseEmitter instance
   */
  public void sendHeartbeat(final String channelKey, final Object emitter) {
    final Object eventObj = buildSseEvent(
        EventConstant.SSE_EVENT_NAME_HEARTBEAT, null, EventConstant.SSE_HEARTBEAT_DATA);
    if (!SseEmitterReflectionUtil.sendEventObject(channelKey, emitter, eventObj)) {
      removeEmitterByChannelKey(channelKey, emitter);
    }
  }

  /**
   * Broadcasts entity change event to all active SSE subscribers.
   *
   * @param entityName entity class name
   * @param eventType lifecycle event action identifier
   * @param data event payload data
   */
  public void broadcast(final String entityName, final String eventType, final Object data) {
    broadcastToTenant(
        SseTenantBroadcastDto.builder()
            .entityName(entityName).tenantId(SseEmitterReflectionUtil.captureActiveTenantId())
            .eventType(eventType).data(data).build());
  }

  /**
   * Broadcasts entity change event exclusively to subscribers matching the target tenant channel.
   *
   * @param request tenant-scoped broadcast payload descriptor
   */
  public void broadcastToTenant(final SseTenantBroadcastDto request) {
    final String channelKey =
        SseEmitterReflectionUtil.resolveScopedChannelKey(request.getEntityName(), request.getTenantId());
    log.debug(LogConstant.START_ENTITY_OPERATION, CommonConstant.OP_SSE_BROADCAST, channelKey, request.getEventType());
    final List<Object> list = emitterMap.get(channelKey);
    if (Objects.isNull(list)) {
      log.debug(LogConstant.FINISH_ENTITY_OPERATION, CommonConstant.OP_SSE_BROADCAST, channelKey);
      return;
    }
    final Object eventObj = buildSseEvent(EventConstant.SSE_EVENT_NAME_CHANGE, request.getEventType(), request.getData());
    for (final Object emitter : list) {
      if (!SseEmitterReflectionUtil.sendEventObject(channelKey, emitter, eventObj)) {
        removeEmitterByChannelKey(channelKey, emitter);
      }
    }
    log.debug(LogConstant.FINISH_ENTITY_OPERATION, CommonConstant.OP_SSE_BROADCAST, channelKey);
  }

  /**
   * Reflectively constructs SseEventBuilder object via {@link SseEmitterReflectionUtil}.
   *
   * @param name event name
   * @param id event id
   * @param data event payload
   * @return configured event object or null
   */
  public Object buildSseEvent(final String name, final String id, final Object data) {
    return SseEmitterReflectionUtil.buildSseEvent(name, id, data);
  }

  /**
   * Unregisters and closes SSE connection using the exact pre-resolved channel key.
   *
   * @param channelKey resolved channel key (already tenant-scoped when active)
   * @param emitter target SseEmitter instance
   */
  public void removeEmitterByChannelKey(final String channelKey, final Object emitter) {
    if (SseChannelRegistryUtil.removeByExactChannelKey(emitterMap, channelKey, emitter)) {
      syncRealtimeConnectionMetric();
    }
  }

  /**
   * Unregisters and closes SSE connection preventing resource leaks.
   *
   * @param entityName entity class name
   * @param emitter target SseEmitter instance
   */
  public void removeEmitter(final String entityName, final Object emitter) {
    final String channelKey =
        SseEmitterReflectionUtil.resolveScopedChannelKey(
            entityName, SseEmitterReflectionUtil.captureActiveTenantId());
    removeEmitterByChannelKey(channelKey, emitter);
  }

  /** Counts active SSE connections for target entity within the active tenant channel. */
  public int getActiveCount(final String entityName) {
    final String channelKey =
        SseEmitterReflectionUtil.resolveScopedChannelKey(
            entityName, SseEmitterReflectionUtil.captureActiveTenantId());
    final List<Object> list = emitterMap.get(channelKey);
    if (Objects.isNull(list)) {
      return CommonConstant.ZERO;
    }
    return list.size();
  }

  /**
   * Computes total active SSE connections across all registered entities.
   *
   * @return total active SSE connection count
   */
  public int computeTotalActiveCount() {
    int total = CommonConstant.ZERO;
    for (final CopyOnWriteArrayList<Object> subscribers : emitterMap.values()) {
      total = total + subscribers.size();
    }
    return total;
  }

  /** Pushes updated active SSE connection totals to Micrometer gauge when wired. */
  public void syncRealtimeConnectionMetric() {
    if (Objects.nonNull(metricsHelper)) {
      metricsHelper.updateRealtimeActiveConnections(computeTotalActiveCount());
    }
  }
}
