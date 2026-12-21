package io.github.natswarchuan.config.properties;

import io.github.natswarchuan.common.constant.AopConstant;
import lombok.Getter;
import lombok.Setter;

/**
 * Configuration properties governing declarative aspects such as audit trailing,
 * idempotency token verification and execution latency profiling.
 *
 * @author NatswarChuan
 * @version 0.0.1
 * @since 2026-11-06
 */
@Getter
@Setter
public class AopAuditProperties {

  /**
   * Master toggle for automatic entity state mutation audit logging.
   */
  private boolean auditTrailEnabled = true;

  /**
   * Master toggle for distributed request idempotency key validation.
   */
  private boolean idempotencyEnabled = true;

  /**
   * Master toggle for execution time profiling and slow query logging.
   */
  private boolean executionProfilingEnabled = true;

  /**
   * Latency threshold in milliseconds beyond which warning logs are emitted.
   */
  private long slowExecutionThresholdMs = AopConstant.DEFAULT_SLOW_THRESHOLD_MS;

  /**
   * Cache retention time-to-live for idempotency keys in seconds.
   */
  private long idempotencyTtlSeconds = AopConstant.DEFAULT_IDEMPOTENCY_TTL_SECONDS;

  /**
   * Fails startup/resolution fast when bytecode lacks javac {@code -parameters} names instead of
   * emitting a warning log. Defaults to {@code false} for gradual adoption.
   */
  private boolean failFastMissingParametersFlag = false;
}

