package io.github.natswarchuan.module.metrics.helper;

import static org.assertj.core.api.Assertions.assertThat;

import io.github.natswarchuan.module.metrics.constant.MetricConstant;
import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * Unit tests verifying {@link ClusterAndFeatureMetricsHelper} Micrometer counters.
 *
 * @author NatswarChuan
 * @version 0.1.7
 * @since 2026-12-29
 */
public class ClusterAndFeatureMetricsHelperTest {

  @Test
  @DisplayName("Records signed storage, GraphQL mutation, and Redis cluster counters")
  public void testCountersAndNullRegistrySafety() {
    final SimpleMeterRegistry registry = new SimpleMeterRegistry();
    final ClusterAndFeatureMetricsHelper helper = new ClusterAndFeatureMetricsHelper(registry);
    helper.recordSignedStorageVerify(MetricConstant.OUTCOME_ALLOWED);
    helper.recordGraphQLMutation("create", MetricConstant.OUTCOME_DENIED);
    helper.recordClusterRedisOp("lock", MetricConstant.OUTCOME_ALLOWED);

    assertThat(
            registry
                .get(MetricConstant.METRIC_STORAGE_SIGNED_VERIFY)
                .tag(MetricConstant.TAG_OUTCOME, MetricConstant.OUTCOME_ALLOWED)
                .counter()
                .count())
        .isEqualTo(1.0);
    assertThat(
            registry
                .get(MetricConstant.METRIC_GRAPHQL_MUTATIONS)
                .tag(MetricConstant.TAG_OPERATION, "create")
                .tag(MetricConstant.TAG_OUTCOME, MetricConstant.OUTCOME_DENIED)
                .counter()
                .count())
        .isEqualTo(1.0);
    assertThat(
            registry
                .get(MetricConstant.METRIC_CLUSTER_REDIS_OPS)
                .tag(MetricConstant.TAG_SUBSYSTEM, "lock")
                .counter()
                .count())
        .isEqualTo(1.0);

    final ClusterAndFeatureMetricsHelper noOp = new ClusterAndFeatureMetricsHelper(null);
    noOp.recordSignedStorageVerify(null);
    noOp.recordGraphQLMutation(null, null);
    noOp.recordClusterRedisOp(null, null);
  }
}
