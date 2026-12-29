package io.github.natswarchuan.module.metrics.helper;

import io.github.natswarchuan.core.annotation.AutoComponent;
import io.github.natswarchuan.module.metrics.constant.MetricConstant;
import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;
import java.util.Objects;
import lombok.RequiredArgsConstructor;

/**
 * Companion Micrometer metrics helper tracking {@code 0.1.7} signed-storage verifications,
 * opt-in GraphQL mutations, and multi-pod Redis cluster operations.
 *
 * @author NatswarChuan
 * @version 0.1.7
 * @since 2026-12-29
 */
@AutoComponent
@RequiredArgsConstructor
public final class ClusterAndFeatureMetricsHelper {

  private final MeterRegistry meterRegistry;

  /** Records outcome of a signed local storage download verification. */
  public void recordSignedStorageVerify(final String outcome) {
    if (Objects.isNull(meterRegistry)) {
      return;
    }
    Counter.builder(MetricConstant.METRIC_STORAGE_SIGNED_VERIFY)
        .tag(MetricConstant.TAG_OUTCOME, Objects.requireNonNullElse(outcome, MetricConstant.VALUE_UNKNOWN))
        .register(meterRegistry)
        .increment();
  }

  /** Records a GraphQL mutation operation outcome. */
  public void recordGraphQLMutation(final String operation, final String outcome) {
    if (Objects.isNull(meterRegistry)) {
      return;
    }
    Counter.builder(MetricConstant.METRIC_GRAPHQL_MUTATIONS)
        .tag(MetricConstant.TAG_OPERATION, Objects.requireNonNullElse(operation, MetricConstant.VALUE_UNKNOWN))
        .tag(MetricConstant.TAG_OUTCOME, Objects.requireNonNullElse(outcome, MetricConstant.VALUE_UNKNOWN))
        .register(meterRegistry)
        .increment();
  }

  /** Records a Redis multi-pod cluster SPI operation. */
  public void recordClusterRedisOp(final String subsystem, final String outcome) {
    if (Objects.isNull(meterRegistry)) {
      return;
    }
    Counter.builder(MetricConstant.METRIC_CLUSTER_REDIS_OPS)
        .tag(MetricConstant.TAG_SUBSYSTEM, Objects.requireNonNullElse(subsystem, MetricConstant.VALUE_UNKNOWN))
        .tag(MetricConstant.TAG_OUTCOME, Objects.requireNonNullElse(outcome, MetricConstant.VALUE_UNKNOWN))
        .register(meterRegistry)
        .increment();
  }
}
