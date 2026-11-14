package io.github.natswarchuan.module.cache.helper;

import com.github.benmanes.caffeine.cache.Caffeine;
import io.github.natswarchuan.common.constant.BridgeConstant;
import io.github.natswarchuan.common.constant.CacheConstant;
import io.github.natswarchuan.config.properties.CaffeineProperties;
import io.github.natswarchuan.config.properties.CacheEngineProperties;
import io.github.natswarchuan.config.properties.RedisCacheProperties;
import io.github.natswarchuan.core.annotation.AutoComponent;
import java.lang.reflect.Method;
import java.util.List;
import java.util.Objects;
import java.util.concurrent.TimeUnit;
import lombok.extern.slf4j.Slf4j;

/**
 * Enterprise factory helper producing pluggable, production-ready cache managers.
 *
 * <p>Supports transparent automatic configuration for:
 * <ul>
 *   <li>{@code CAFFEINE}: High-throughput L1 in-memory caching.</li>
 *   <li>{@code REDIS}: High-availability L2 distributed caching for clustered deployments.</li>
 *   <li>{@code TWO_TIER}: Hybrid composite caching querying L1 first then L2.</li>
 *   <li>{@code SIMPLE}: Standard in-memory ConcurrentMapCacheManager.</li>
 *   <li>{@code NONE}: Explicitly disabled NoOpCacheManager.</li>
 * </ul>
 *
 * @author NatswarChuan
 * @version 0.0.1
 * @since 2026-11-07
 */
@Slf4j
@AutoComponent
public final class CacheEngineFactoryHelper {

  /**
   * Resolves and builds the appropriate CacheManager based on declarative configuration.
   *
   * @param properties cache configuration properties
   * @param redisConnectionFactory optional Redis connection factory if available in application context
   * @return configured CacheManager instance
   */
  public Object resolveCacheManager(
      final CacheEngineProperties properties,
      final Object redisConnectionFactory) {
    if (Objects.isNull(properties)) {
      return createCaffeineCacheManager(new CaffeineProperties());
    }

    final String cacheType = properties.getType();
    if (Objects.isNull(cacheType)) {
      return createCaffeineCacheManager(properties.getCaffeine());
    }

    final String normalizedType = cacheType.trim().toUpperCase();

    if (Objects.equals(normalizedType, CacheConstant.CACHE_TYPE_NONE)) {
      return createNoOpCacheManager();
    }

    if (Objects.equals(normalizedType, CacheConstant.CACHE_TYPE_SIMPLE)) {
      return createSimpleCacheManager();
    }

    if (Objects.equals(normalizedType, CacheConstant.CACHE_TYPE_REDIS)) {
      return resolveRedisCacheManager(properties.getRedis(), redisConnectionFactory, properties.getCaffeine());
    }

    if (Objects.equals(normalizedType, CacheConstant.CACHE_TYPE_TWO_TIER)) {
      return resolveTwoTierCacheManager(properties.getCaffeine(), properties.getRedis(), redisConnectionFactory);
    }

    return createCaffeineCacheManager(properties.getCaffeine());
  }

  /**
   * Builds high-throughput Caffeine in-memory L1 cache manager reflectively.
   *
   * @param properties Caffeine settings
   * @return configured CaffeineCacheManager instance
   */
  public Object createCaffeineCacheManager(final CaffeineProperties properties) {
    final CaffeineProperties effectiveProps = resolveEffectiveCaffeineProps(properties);
    try {
      final Class<?> clazz = Class.forName(BridgeConstant.CLASS_CAFFEINE_CACHE_MANAGER);
      final Object cacheManager = clazz.getConstructor(String[].class).newInstance(
          (Object) new String[]{CacheConstant.CACHE_ENTITY_METADATA, CacheConstant.CACHE_ENTITY_BY_ID}
      );
      final Object caffeine = Caffeine.newBuilder()
          .initialCapacity(effectiveProps.getInitialCapacity())
          .maximumSize(effectiveProps.getMaximumSize())
          .expireAfterWrite(effectiveProps.getExpireAfterWriteMinutes(), TimeUnit.MINUTES)
          .recordStats();
      final Method setCaffeine = clazz.getMethod("setCaffeine", Caffeine.class);
      setCaffeine.invoke(cacheManager, caffeine);
      log.info(
          "Configured Caffeine L1 CacheManager: initialCapacity={}, maxSize={}, expireMinutes={}",
          effectiveProps.getInitialCapacity(),
          effectiveProps.getMaximumSize(),
          effectiveProps.getExpireAfterWriteMinutes()
      );
      return cacheManager;
    } catch (final Exception ex) {
      log.warn("CaffeineCacheManager instantiation failed: {}", ex.getMessage());
      return null;
    }
  }

  /**
   * Resolves Redis cache manager or falls back to Caffeine if RedisConnectionFactory is absent.
   *
   * @param redisProps Redis settings
   * @param connectionFactory connection factory bean
   * @param fallbackCaffeineProps fallback Caffeine settings
   * @return active CacheManager instance
   */
  public Object resolveRedisCacheManager(
      final RedisCacheProperties redisProps,
      final Object connectionFactory,
      final CaffeineProperties fallbackCaffeineProps) {
    if (Objects.isNull(connectionFactory)) {
      log.warn("RedisCacheManager requested but connectionFactory is null. Falling back to Caffeine L1.");
      return createCaffeineCacheManager(fallbackCaffeineProps);
    }
    final Object redisManager = createRedisCacheManager(redisProps, connectionFactory);
    if (Objects.isNull(redisManager)) {
      log.warn("RedisCacheManager creation failed. Falling back to Caffeine L1.");
      return createCaffeineCacheManager(fallbackCaffeineProps);
    }
    return redisManager;
  }

  /**
   * Builds distributed Redis L2 cache manager.
   *
   * @param properties Redis settings
   * @param connectionFactory active Redis connection factory
   * @return configured CacheManager
   */
  public Object createRedisCacheManager(
      final RedisCacheProperties properties,
      final Object connectionFactory) {
    final RedisCacheProperties effectiveProps = resolveEffectiveRedisProps(properties);
    return RedisCacheManagerBridge.build(effectiveProps, connectionFactory);
  }

  /**
   * Resolves two-tier composite cache manager (L1 Caffeine + L2 Redis).
   *
   * @param caffeineProps Caffeine settings
   * @param redisProps Redis settings
   * @param connectionFactory Redis connection factory
   * @return composite or standalone CacheManager instance
   */
  public Object resolveTwoTierCacheManager(
      final CaffeineProperties caffeineProps,
      final RedisCacheProperties redisProps,
      final Object connectionFactory) {
    final Object l1Caffeine = createCaffeineCacheManager(caffeineProps);
    if (Objects.isNull(connectionFactory)) {
      log.warn("Two-Tier Cache requested but connectionFactory is null. Operating in standalone L1 mode.");
      return l1Caffeine;
    }
    final Object l2Redis = createRedisCacheManager(redisProps, connectionFactory);
    if (Objects.isNull(l2Redis)) {
      return l1Caffeine;
    }
    try {
      final Class<?> clazz = Class.forName(BridgeConstant.CLASS_COMPOSITE_CACHE_MANAGER);
      final Object compositeManager = clazz.getConstructor().newInstance();
      final Method setManagers = clazz.getMethod("setCacheManagers", java.util.Collection.class);
      setManagers.invoke(compositeManager, List.of(l1Caffeine, l2Redis));
      final Method setFallback = clazz.getMethod("setFallbackToNoOpCache", boolean.class);
      setFallback.invoke(compositeManager, false);
      log.info("Configured Two-Tier Composite CacheManager (L1 Caffeine + L2 Redis).");
      return compositeManager;
    } catch (final Exception ex) {
      log.warn("CompositeCacheManager creation failed: {}", ex.getMessage());
      return l1Caffeine;
    }
  }

  /**
   * Builds simple in-memory ConcurrentMapCacheManager.
   *
   * @return configured simple cache manager
   */
  public Object createSimpleCacheManager() {
    log.info("Configured Simple In-Memory ConcurrentMapCacheManager.");
    try {
      final Class<?> clazz = Class.forName(BridgeConstant.CLASS_CONCURRENT_MAP_CACHE_MANAGER);
      return clazz.getConstructor(String[].class).newInstance(
          (Object) new String[]{CacheConstant.CACHE_ENTITY_METADATA, CacheConstant.CACHE_ENTITY_BY_ID}
      );
    } catch (final Exception ex) {
      return null;
    }
  }

  /**
   * Builds explicit NoOpCacheManager disabling caching operations.
   *
   * @return configured NoOp cache manager
   */
  public Object createNoOpCacheManager() {
    log.info("Configured NoOpCacheManager (Caching disabled).");
    try {
      final Class<?> clazz = Class.forName(BridgeConstant.CLASS_NO_OP_CACHE_MANAGER);
      return clazz.getConstructor().newInstance();
    } catch (final Exception ex) {
      return null;
    }
  }

  public CaffeineProperties resolveEffectiveCaffeineProps(final CaffeineProperties properties) {
    if (Objects.isNull(properties)) {
      return new CaffeineProperties();
    }
    return properties;
  }

  public RedisCacheProperties resolveEffectiveRedisProps(final RedisCacheProperties properties) {
    if (Objects.isNull(properties)) {
      return new RedisCacheProperties();
    }
    return properties;
  }
}
