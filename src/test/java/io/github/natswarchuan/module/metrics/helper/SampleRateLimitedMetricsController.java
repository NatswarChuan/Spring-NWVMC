package io.github.natswarchuan.module.metrics.helper;

import io.github.natswarchuan.common.constant.RateLimitConstant;
import io.github.natswarchuan.core.annotation.RateLimit;
import io.github.natswarchuan.module.metrics.constant.DynamicEntityMetricsTestConstant;

/**
 * Top-level test controller interface annotated with {@link RateLimit} for metrics testing.
 *
 * @author NatswarChuan
 * @version 0.0.3
 * @since 2026-11-15
 */
public interface SampleRateLimitedMetricsController {

  /**
   * Sample rate-limited operation stub.
   *
   * @return static string marker
   */
  @RateLimit(
      requests = DynamicEntityMetricsTestConstant.RATE_LIMIT_QUOTA,
      windowSeconds = DynamicEntityMetricsTestConstant.RATE_LIMIT_WINDOW_SECONDS,
      partitionKey = RateLimitConstant.PARTITION_TENANT)
  String fetch();
}
