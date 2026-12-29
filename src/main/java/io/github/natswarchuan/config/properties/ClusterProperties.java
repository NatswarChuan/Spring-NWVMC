package io.github.natswarchuan.config.properties;

import lombok.Getter;
import lombok.Setter;

/**
 * Multi-pod clustering configuration properties bound under {@code app.framework.cluster.*}.
 * Enables built-in pure-Java Redis SPI backends for idempotency, fenced locks, rate limiting,
 * realtime SSE/WebSocket fan-out, and audit trail persistence.
 *
 * @author NatswarChuan
 * @version 0.1.7
 * @since 2026-12-29
 */
@Getter
@Setter
public class ClusterProperties {

  /** Enables built-in Redis multi-pod SPI providers when a Redis bean is present. */
  private boolean redisEnabled = false;

  /** Redis key prefix isolating all framework cluster keys. */
  private String keyPrefix = "nwvmc:";

  /** Redis Pub/Sub channel prefix for realtime fan-out and cache eviction. */
  private String pubsubChannelPrefix = "nwvmc:pubsub:";

  /** Maximum audit trail entries retained per entity in Redis. */
  private int auditMaxEntriesPerEntity = 200;

  /** Retention TTL in seconds for Redis audit trail lists (default: 30 days). */
  private long auditTtlSeconds = 2592000L;
}
