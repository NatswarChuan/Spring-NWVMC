package io.github.natswarchuan.module.metrics.helper;


import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.common.constant.LogConstant;
import io.github.natswarchuan.module.metrics.constant.MetricConstant;
import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.Gauge;
import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.Timer;
import java.util.Objects;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import io.github.natswarchuan.core.annotation.AutoComponent;

/**
 * Helper recording observability metrics via Micrometer.
 *
 * <p>Tracks request counters, latency timers, transactional outbox dispatching, HTTP cache hits,
 * circuit breaker states, rate limit rejections, and datasource routing decisions.
 *
 * @author NatswarChuan
 */
@Slf4j
@AutoComponent
@RequiredArgsConstructor
public final class DynamicEntityMetricsHelper {

  private final MeterRegistry meterRegistry;
  private final AtomicInteger pendingOutboxCount = new AtomicInteger(CommonConstant.ZERO);
  private final AtomicBoolean outboxGaugeRegistered = new AtomicBoolean(false);
  private final AtomicInteger realtimeActiveConnections = new AtomicInteger(CommonConstant.ZERO);
  private final AtomicBoolean realtimeGaugeRegistered = new AtomicBoolean(false);
  private final ConcurrentHashMap<String, AtomicInteger> circuitBreakerStateHolders =
      new ConcurrentHashMap<>();
  private final java.util.Set<String> seenEntityTags = ConcurrentHashMap.newKeySet();
  private final java.util.Set<String> seenPartitionTags = ConcurrentHashMap.newKeySet();

  /**
   * Records a successfully executed operation into Micrometer metrics.
   *
   * @param entityName the target entity name
   * @param operationName the operation name
   * @param durationNanos the execution latency in nanoseconds
   */
  public void recordSuccess(final String entityName, final String operationName, final long durationNanos) {
    final Counter counter = recordSafeExecutionCounter(entityName, operationName, MetricConstant.STATUS_SUCCESS);
    recordSafeDurationTimers(counter, durationNanos);
  }

  /** Records a failed operation. @param entityName entity @param operationName op @param durationNanos latency */
  public void recordFailure(final String entityName, final String operationName, final long durationNanos) {
    final Counter counter = recordSafeExecutionCounter(entityName, operationName, MetricConstant.STATUS_FAILED);
    recordSafeDurationTimers(counter, durationNanos);
  }

  /** Registers counter if registry is present. @param entityName entity @param operationName op @param status status @return counter */
  public Counter recordSafeExecutionCounter(final String entityName, final String operationName, final String status) {
    if (Objects.isNull(meterRegistry)) {
      return null;
    }
    log.debug(LogConstant.START_METHOD_WITH_PARAM, CommonConstant.STR_RECORD_EXECUTION, entityName);
    return recordExecutionCounter(entityName, operationName, status);
  }

  /** Records timers when counter is present. @param counter counter @param durationNanos latency */
  public void recordSafeDurationTimers(final Counter counter, final long durationNanos) {
    if (Objects.isNull(counter)) {
      return;
    }
    recordDurationTimers(counter.getId(), durationNanos);
    log.debug(LogConstant.FINISH_METHOD, CommonConstant.STR_RECORD_EXECUTION);
  }

  /** Registers and increments execution request counter.
   *
   * @param entityName target entity name
   * @param operationName operation name
   * @param status outcome label
   * @return registered Micrometer counter
   */
  public Counter recordExecutionCounter(
      final String entityName, final String operationName, final String status) {
    final String safeEntity =
        io.github.natswarchuan.module.metrics.util.MetricTagCardinalityGuardUtil.guardTagValue(
            entityName, seenEntityTags);
    final String safeOperation =
        io.github.natswarchuan.module.metrics.util.MetricTagCardinalityGuardUtil.sanitizeTagValue(
            operationName);
    final Counter counter = Counter.builder(MetricConstant.METRIC_REQUESTS_TOTAL)
        .description(MetricConstant.DESCRIPTION_REQUESTS)
        .tag(MetricConstant.TAG_ENTITY, safeEntity).tag(MetricConstant.TAG_OPERATION, safeOperation)
        .tag(MetricConstant.TAG_STATUS, status).register(meterRegistry);
    counter.increment();
    return counter;
  }

  /** Records standard and proxy duration histograms using tags from the recorded counter.
   *
   * @param counterId recorded Micrometer counter identifier holding entity, operation, and status
   * @param durationNanos elapsed latency in nanoseconds
   */
  public void recordDurationTimers(
      final io.micrometer.core.instrument.Meter.Id counterId, final long durationNanos) {
    final String entity = counterId.getTag(MetricConstant.TAG_ENTITY);
    final String operation = counterId.getTag(MetricConstant.TAG_OPERATION);
    final String status = counterId.getTag(MetricConstant.TAG_STATUS);
    final String[] timerNames = {
      MetricConstant.METRIC_DURATION_SECONDS, MetricConstant.METRIC_PROXY_REQUEST_DURATION
    };
    final String[] descriptions = {
      MetricConstant.DESCRIPTION_DURATION, MetricConstant.DESCRIPTION_PROXY_DURATION
    };
    for (int i = CommonConstant.ZERO; i < timerNames.length; i = i + CommonConstant.ONE) {
      Timer.builder(timerNames[i]).description(descriptions[i])
          .tag(MetricConstant.TAG_ENTITY, entity).tag(MetricConstant.TAG_OPERATION, operation)
          .tag(MetricConstant.TAG_STATUS, status).register(meterRegistry)
          .record(durationNanos, TimeUnit.NANOSECONDS);
    }
  }

  /** Records count of transactional outbox events dispatched.
   *
   * @param eventType type identifier of outbox event
   * @param status dispatch status
   */
  public void recordOutboxDispatched(final String eventType, final String status) {
    if (Objects.isNull(meterRegistry)) {
      return;
    }
    Counter.builder(MetricConstant.METRIC_OUTBOX_DISPATCHED_TOTAL)
        .tag(MetricConstant.TAG_OPERATION, eventType).tag(MetricConstant.TAG_STATUS, status)
        .register(meterRegistry).increment();
  }

  /** Records datasource routing decision count.
   *
   * @param targetKey target datasource key (PRIMARY or REPLICA)
   */
  public void recordDataSourceRouting(final String targetKey) {
    if (Objects.isNull(meterRegistry)) {
      return;
    }
    Counter.builder(MetricConstant.METRIC_DATASOURCE_ROUTING_TOTAL)
        .tag(MetricConstant.TAG_DATASOURCE, targetKey).register(meterRegistry).increment();
  }

  /** Records an HTTP ETag cache evaluation outcome ({@code HIT} or {@code MISS}).
   *
   * @param cacheHit {@code true} on HTTP 304 cache hit, {@code false} on miss
   */
  public void recordHttpCacheOutcome(final boolean cacheHit) {
    if (Objects.isNull(meterRegistry)) {
      return;
    }
    Counter.builder(MetricConstant.METRIC_CACHE_HTTP_REQUESTS)
        .description(MetricConstant.DESCRIPTION_CACHE_HTTP_REQUESTS)
        .tag(MetricConstant.TAG_OUTCOME, resolveOutcomeLabel(cacheHit))
        .register(meterRegistry).increment();
  }

  /** Resolves outcome tag string for HTTP cache evaluation without ternary operators.
   *
   * @param cacheHit whether evaluation yielded an ETag match
   * @return outcome tag constant
   */
  public String resolveOutcomeLabel(final boolean cacheHit) {
    if (cacheHit) {
      return MetricConstant.OUTCOME_HIT;
    }
    return MetricConstant.OUTCOME_MISS;
  }

  /** Updates the pending transactional outbox event count gauge.
   *
   * @param pendingCount current count of queued pending outbox records
   */
  public void updateOutboxPendingCount(final int pendingCount) {
    if (Objects.isNull(meterRegistry)) {
      return;
    }
    ensureOutboxPendingGaugeRegistered();
    pendingOutboxCount.set(Math.max(pendingCount, CommonConstant.ZERO));
  }

  /** Increments the pending transactional outbox gauge when enqueuing an event. */
  public void incrementOutboxPendingCount() {
    if (Objects.isNull(meterRegistry)) {
      return;
    }
    ensureOutboxPendingGaugeRegistered();
    pendingOutboxCount.incrementAndGet();
  }

  /** Lazily registers {@code nwvmc.outbox.pending.events} gauge once per helper instance. */
  public void ensureOutboxPendingGaugeRegistered() {
    if (outboxGaugeRegistered.compareAndSet(false, true)) {
      Gauge.builder(MetricConstant.METRIC_OUTBOX_PENDING_EVENTS, pendingOutboxCount, AtomicInteger::get)
          .description(MetricConstant.DESCRIPTION_OUTBOX_PENDING).register(meterRegistry);
    }
  }

  /** Updates the active real-time connection count gauge for SSE and WebSocket streams.
   *
   * @param activeCount the current number of active real-time connections
   */
  public void updateRealtimeActiveConnections(final int activeCount) {
    if (Objects.isNull(meterRegistry)) {
      return;
    }
    ensureRealtimeConnectionsGaugeRegistered();
    realtimeActiveConnections.set(Math.max(activeCount, CommonConstant.ZERO));
  }

  /** Lazily registers {@code nwvmc.realtime.active.connections} gauge once per helper instance. */
  public void ensureRealtimeConnectionsGaugeRegistered() {
    if (realtimeGaugeRegistered.compareAndSet(false, true)) {
      Gauge.builder(
              MetricConstant.METRIC_REALTIME_ACTIVE_CONNECTIONS, realtimeActiveConnections, AtomicInteger::get)
          .description(MetricConstant.DESCRIPTION_REALTIME_ACTIVE_CONNECTIONS).register(meterRegistry);
    }
  }

  /** Records execution duration for transactional outbox dispatch cycles.
   *
   * @param durationNanos elapsed dispatch time in nanoseconds
   */
  public void recordOutboxDispatchDuration(final long durationNanos) {
    if (Objects.isNull(meterRegistry)) {
      return;
    }
    Timer.builder(MetricConstant.METRIC_OUTBOX_DISPATCH_DURATION)
        .description(MetricConstant.DESCRIPTION_OUTBOX_DISPATCH).register(meterRegistry)
        .record(durationNanos, TimeUnit.NANOSECONDS);
  }

  /** Updates the Resilience4j circuit breaker numeric state gauge ({@code 0=CLOSED, 1=HALF_OPEN, 2=OPEN}).
   *
   * @param circuitName circuit breaker name
   * @param stateCode numeric state code constant from {@link MetricConstant}
   */
  public void recordCircuitBreakerState(final String circuitName, final int stateCode) {
    if (Objects.isNull(meterRegistry)) {
      return;
    }
    final AtomicInteger holder = circuitBreakerStateHolders.computeIfAbsent(
        circuitName, key -> registerCircuitBreakerGauge(key));
    holder.set(stateCode);
  }

  /** Registers an {@link AtomicInteger} state gauge holder for the named circuit breaker.
   *
   * @param circuitName circuit breaker identifier
   * @return newly registered atomic holder
   */
  public AtomicInteger registerCircuitBreakerGauge(final String circuitName) {
    final AtomicInteger holder = new AtomicInteger(MetricConstant.CB_STATE_CLOSED);
    Gauge.builder(MetricConstant.METRIC_CIRCUIT_BREAKER_STATE, holder, AtomicInteger::get)
        .description(MetricConstant.DESCRIPTION_CIRCUIT_BREAKER_STATE)
        .tag(MetricConstant.TAG_CIRCUIT_BREAKER, circuitName).register(meterRegistry);
    return holder;
  }

  /** Increments rate limit rejection counter when a request exceeds sliding-window quota.
   *
   * @param partitionPolicy active partition key policy label
   */
  public void recordRateLimitRejected(final String partitionPolicy) {
    if (Objects.isNull(meterRegistry)) {
      return;
    }
    Counter.builder(MetricConstant.METRIC_RATELIMIT_REJECTED_TOTAL)
        .description(MetricConstant.DESCRIPTION_RATELIMIT_REJECTED)
        .tag(MetricConstant.TAG_PARTITION, resolveSafePartitionLabel(partitionPolicy))
        .register(meterRegistry).increment();
  }

  /**
   * Returns a non-null tag value for rate limit partition metrics.
   *
   * @param partitionPolicy raw partition label
   * @return safe non-empty partition tag value
   */
  public String resolveSafePartitionLabel(final String partitionPolicy) {
    return io.github.natswarchuan.module.metrics.util.MetricTagCardinalityGuardUtil.guardTagValue(
        partitionPolicy, seenPartitionTags);
  }
}

