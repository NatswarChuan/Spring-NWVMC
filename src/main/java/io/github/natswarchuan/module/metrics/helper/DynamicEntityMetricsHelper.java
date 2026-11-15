package io.github.natswarchuan.module.metrics.helper;


import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.common.constant.LogConstant;
import io.github.natswarchuan.module.metrics.constant.MetricConstant;
import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.Timer;
import java.util.Objects;
import java.util.concurrent.TimeUnit;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import io.github.natswarchuan.core.annotation.AutoComponent;

/**
 * Helper recording observability metrics via Micrometer.
 *
 * <p>Tracks request counters, latency timers, transactional outbox dispatching,
 * and datasource routing decisions.
 *
 * @author NatswarChuan
 */
@Slf4j
@AutoComponent
@RequiredArgsConstructor
public final class DynamicEntityMetricsHelper {

  private final MeterRegistry meterRegistry;

  /**
   * Records a successfully executed operation into Micrometer metrics.
   *
   * @param entityName the target entity name
   * @param operationName the operation name
   * @param durationNanos the execution latency in nanoseconds
   */
  public void recordSuccess(final String entityName, final String operationName, final long durationNanos) {
    recordExecution(entityName, operationName, MetricConstant.STATUS_SUCCESS, durationNanos);
  }

  /**
   * Records a failed operation into Micrometer metrics.
   *
   * @param entityName the target entity name
   * @param operationName the operation name
   * @param durationNanos the execution latency in nanoseconds
   */
  public void recordFailure(final String entityName, final String operationName, final long durationNanos) {
    recordExecution(entityName, operationName, MetricConstant.STATUS_FAILED, durationNanos);
  }

  /**
   * Records execution count and latency timers for a dynamic entity operation.
   *
   * @param entityName the target entity name
   * @param operationName the operation name
   * @param status the outcome status (SUCCESS or FAILED)
   * @param durationNanos the execution latency in nanoseconds
   */
  public void recordExecution(
      final String entityName,
      final String operationName,
      final String status,
      final long durationNanos) {
    if (Objects.isNull(meterRegistry)) {
      return;
    }
    log.debug(LogConstant.START_METHOD_WITH_PARAM, CommonConstant.STR_RECORD_EXECUTION, entityName);

    final Counter counter = Counter.builder(MetricConstant.METRIC_REQUESTS_TOTAL)
        .description(MetricConstant.DESCRIPTION_REQUESTS)
        .tag(MetricConstant.TAG_ENTITY, entityName)
        .tag(MetricConstant.TAG_OPERATION, operationName)
        .tag(MetricConstant.TAG_STATUS, status)
        .register(meterRegistry);
    counter.increment();

    final Timer timer = Timer.builder(MetricConstant.METRIC_DURATION_SECONDS)
        .description(MetricConstant.DESCRIPTION_DURATION)
        .tag(MetricConstant.TAG_ENTITY, entityName)
        .tag(MetricConstant.TAG_OPERATION, operationName)
        .tag(MetricConstant.TAG_STATUS, status)
        .register(meterRegistry);
    timer.record(durationNanos, TimeUnit.NANOSECONDS);

    log.debug(LogConstant.FINISH_METHOD, CommonConstant.STR_RECORD_EXECUTION);
  }

  /**
   * Records count of transactional outbox events dispatched.
   *
   * @param eventType type identifier of outbox event
   * @param status dispatch status
   */
  public void recordOutboxDispatched(final String eventType, final String status) {
    if (Objects.isNull(meterRegistry)) {
      return;
    }
    final Counter counter = Counter.builder(MetricConstant.METRIC_OUTBOX_DISPATCHED_TOTAL)
        .tag(MetricConstant.TAG_OPERATION, eventType)
        .tag(MetricConstant.TAG_STATUS, status)
        .register(meterRegistry);
    counter.increment();
  }

  /**
   * Records datasource routing decision count.
   *
   * @param targetKey target datasource key (PRIMARY or REPLICA)
   */
  public void recordDataSourceRouting(final String targetKey) {
    if (Objects.isNull(meterRegistry)) {
      return;
    }
    final Counter counter = Counter.builder(MetricConstant.METRIC_DATASOURCE_ROUTING_TOTAL)
        .tag(MetricConstant.TAG_DATASOURCE, targetKey)
        .register(meterRegistry);
    counter.increment();
  }
}

