package io.github.natswarchuan.benchmark;

import io.github.natswarchuan.benchmark.constant.BenchmarkConstant;
import io.github.natswarchuan.common.response.ApiResponse;
import java.util.UUID;

/**
 * Target bean representing a vanilla Spring controller or service invocation path for JMH
 * throughput comparison.
 *
 * @author NatswarChuan
 * @version 0.0.3
 * @since 2026-11-15
 */
public class BenchmarkTargetBean {

  /**
   * Formats an entity identifier into an {@link ApiResponse} directly without reflection.
   *
   * @param entityId unique entity UUID
   * @return wrapped formatted identifier
   */
  public ApiResponse<String> formatCode(final UUID entityId) {
    return ApiResponse.success(BenchmarkConstant.CODE_PREFIX + entityId);
  }
}
