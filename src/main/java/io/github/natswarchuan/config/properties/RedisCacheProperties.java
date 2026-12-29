package io.github.natswarchuan.config.properties;

import io.github.natswarchuan.common.constant.CacheConstant;
import lombok.Getter;
import lombok.Setter;

/**
 * Configuration properties for Redis distributed L2 cache.
 *
 * @author NatswarChuan
 * @version 0.0.1
 * @since 2026-11-07
 */
@Getter
@Setter
public class RedisCacheProperties {

  /**
   * Default time-to-live expiration for Redis cached entries in seconds.
   */
  private long timeToLiveSeconds = CacheConstant.DEFAULT_REDIS_TTL_SECONDS;

  /**
   * Global key prefix prepended to all Redis cache keys.
   */
  private String keyPrefix = CacheConstant.DEFAULT_REDIS_KEY_PREFIX;

  /**
   * Whether null values should be cached in Redis to prevent cache penetration.
   */
  private boolean cacheNullValues = false;

  /**
   * When {@code true}, performs a Redis {@code PTTL} check before L1 Caffeine backfill. Disabled by
   * default to avoid extra round-trips on every L1 miss while clamping L1 TTL to L2 TTL.
   */
  private boolean inspectPttlOnBackfill = false;
}
