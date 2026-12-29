package io.github.natswarchuan.config.properties;

import io.github.natswarchuan.module.cluster.constant.ClusterConstant;
import lombok.Getter;
import lombok.Setter;

/**
 * Multi-pod clustering configuration properties bound under {@code app.framework.cluster.*}.
 * Enables built-in pure-Java Redis SPI backends for idempotency, fenced locks, rate limiting,
 * outbound realtime event fan-out (experimental in {@code 0.1.8}), and audit trail persistence.
 *
 * @author NatswarChuan
 * @version 0.1.8
 * @since 2026-12-29
 */
@Getter
@Setter
public class ClusterProperties {

  /** Enables built-in Redis multi-pod SPI providers when a Redis bean is present. */
  private boolean redisEnabled = false;

  /** Redis key prefix isolating all framework cluster keys. */
  private String keyPrefix = ClusterConstant.DEFAULT_KEY_PREFIX;

  /** Redis Pub/Sub channel prefix for outbound realtime fan-out and cache eviction. */
  private String pubsubChannelPrefix = ClusterConstant.DEFAULT_PUBSUB_CHANNEL_PREFIX;

  /** Maximum audit trail entries retained per entity in Redis. */
  private int auditMaxEntriesPerEntity = ClusterConstant.DEFAULT_AUDIT_MAX_ENTRIES;

  /** Retention TTL in seconds for Redis audit trail lists (default: 30 days). */
  private long auditTtlSeconds = ClusterConstant.DEFAULT_AUDIT_TTL_SECONDS;
}
