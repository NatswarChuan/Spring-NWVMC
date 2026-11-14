package io.github.natswarchuan.config.properties;

import io.github.natswarchuan.common.constant.CacheConstant;
import lombok.Getter;
import lombok.Setter;

/**
 * Configuration container for multi-engine caching (Caffeine, Redis, Two-Tier, Simple, None).
 *
 * @author NatswarChuan
 * @version 0.0.1
 * @since 2026-11-07
 */
@Getter
@Setter
public class CacheEngineProperties {

  /**
   * Chosen cache engine type: CAFFEINE, REDIS, TWO_TIER, SIMPLE, or NONE.
   */
  private String type = CacheConstant.CACHE_TYPE_CAFFEINE;

  /**
   * Caffeine L1 in-memory cache configuration settings.
   */
  private CaffeineProperties caffeine = new CaffeineProperties();

  /**
   * Redis L2 distributed cache configuration settings.
   */
  private RedisCacheProperties redis = new RedisCacheProperties();
}
