package io.github.natswarchuan.config.properties;

import io.github.natswarchuan.common.constant.CacheConstant;
import lombok.Getter;
import lombok.Setter;

/**
 * Configuration properties for Caffeine in-memory L1 cache.
 *
 * @author NatswarChuan
 * @version 0.0.1
 * @since 2026-11-07
 */
@Getter
@Setter
public class CaffeineProperties {

  /**
   * Initial capacity of the Caffeine cache region.
   */
  private int initialCapacity = CacheConstant.DEFAULT_INITIAL_CAPACITY;

  /**
   * Maximum number of entries permitted before eviction.
   */
  private long maximumSize = CacheConstant.DEFAULT_MAXIMUM_SIZE;

  /**
   * Time-to-live duration after write in minutes.
   */
  private long expireAfterWriteMinutes = CacheConstant.DEFAULT_EXPIRE_MINUTES;
}
