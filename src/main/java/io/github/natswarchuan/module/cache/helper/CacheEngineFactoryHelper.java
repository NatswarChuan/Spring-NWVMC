package io.github.natswarchuan.module.cache.helper;



import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.common.util.ReflectionMetadataCacheUtil;
import io.github.natswarchuan.module.cache.bridge.RedisCacheManagerBridge;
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

    final String normalizedType = cacheType.trim().toUpperCase(java.util.Locale.ROOT);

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
      final Class<?> clazz =
          ReflectionMetadataCacheUtil.resolveClass(BridgeConstant.CLASS_CAFFEINE_CACHE_MANAGER);
      final Object cacheManager =
          ReflectionMetadataCacheUtil.resolveConstructor(clazz).newInstance();
      final Object caffeine = Caffeine.newBuilder()
          .initialCapacity(effectiveProps.getInitialCapacity())
          .maximumSize(effectiveProps.getMaximumSize())
          .expireAfterWrite(effectiveProps.getExpireAfterWriteMinutes(), TimeUnit.MINUTES)
          .recordStats();
      final Method setCaffeine = ReflectionMetadataCacheUtil.resolveMethod(
          clazz, CommonConstant.STR_SET_CAFFEINE, Caffeine.class);
      setCaffeine.invoke(cacheManager, caffeine);
      log.info(
          CommonConstant.STR_CONFIGURED_CAFFEINE_L1_CACHE_MANAGER,
          effectiveProps.getInitialCapacity(),
          effectiveProps.getMaximumSize(),
          effectiveProps.getExpireAfterWriteMinutes()
      );
      return cacheManager;
    } catch (final Exception ex) {
      log.warn(CommonConstant.STR_CAFFEINE_CACHE_MANAGER_INSTANTIATION, ex.getMessage(), ex);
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
      log.warn(CommonConstant.STR_REDIS_CACHE_MANAGER_REQUESTED_BUT_CO);
      return createCaffeineCacheManager(fallbackCaffeineProps);
    }
    final Object redisManager = createRedisCacheManager(redisProps, connectionFactory);
    if (Objects.isNull(redisManager)) {
      log.warn(CommonConstant.STR_REDIS_CACHE_MANAGER_CREATION_FAILED);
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
      log.warn(CommonConstant.STR_TWO_TIER_CACHE_REQUESTED_BUT_CONNECT);
      return l1Caffeine;
    }
    final Object l2Redis = createRedisCacheManager(redisProps, connectionFactory);
    if (Objects.isNull(l2Redis)) {
      return l1Caffeine;
    }
    try {
      final CaffeineProperties effL1 = resolveEffectiveCaffeineProps(caffeineProps);
      final RedisCacheProperties effL2 = resolveEffectiveRedisProps(redisProps);
      if (effL1.getExpireAfterWriteMinutes()
              * io.github.natswarchuan.common.constant.RateLimitConstant.DEFAULT_WINDOW_SECONDS
          > effL2.getTimeToLiveSeconds()) {
        log.warn(CacheConstant.LOG_WARN_L1_TTL_EXCEEDS_L2, effL1.getExpireAfterWriteMinutes(), effL2.getTimeToLiveSeconds());
      }
      final String originPodId = io.github.natswarchuan.common.util.UuidUtil.generateUuidV7String();
      final String channel = effL2.getKeyPrefix() + CacheConstant.CHANNEL_CACHE_EVICT_SUFFIX;
      final io.github.natswarchuan.module.cache.dto.TwoTierCachePairDto pairDto =
          io.github.natswarchuan.module.cache.dto.TwoTierCachePairDto.builder()
              .l1Cache(l1Caffeine).l2Cache(l2Redis).redisConnectionFactory(connectionFactory)
              .originPodId(originPodId).invalidationChannel(channel)
              .inspectPttlOnBackfill(effL2.isInspectPttlOnBackfill()).build();
      final Object twoTierManager =
          io.github.natswarchuan.module.cache.util.TwoTierCacheProxyUtil
              .createTwoTierCacheManager(pairDto);
      if (Objects.nonNull(twoTierManager)) {
        final io.github.natswarchuan.module.cache.helper.RedisCacheInvalidationHelper invalidator =
            new io.github.natswarchuan.module.cache.helper.RedisCacheInvalidationHelper();
        final Object container =
            io.github.natswarchuan.module.cache.util.RedisPubSubBridgeUtil.subscribeChannel(
                connectionFactory,
                channel,
                msg -> invalidator.applyInvalidationMessage(l1Caffeine, msg, originPodId));
        if (Objects.nonNull(container)) {
          io.github.natswarchuan.module.cache.util.TwoTierCacheInvalidationUtil
              .registerListenerContainer(container);
        }
        log.info(CommonConstant.STR_CONFIGURED_TWO_TIER_COMPOSITE_CACHE);
        return twoTierManager;
      }
      return l1Caffeine;
    } catch (final Exception ex) {
      log.warn(CommonConstant.STR_COMPOSITE_CACHE_MANAGER_CREATION_FAI, ex.getMessage(), ex);
      return l1Caffeine;
    }
  }

  /**
   * Builds simple in-memory ConcurrentMapCacheManager.
   *
   * @return configured simple cache manager
   */
  public Object createSimpleCacheManager() {
    log.info(CommonConstant.STR_CONFIGURED_SIMPLE_IN_MEMORY_CONCURRE);
    try {
      final Class<?> clazz =
          ReflectionMetadataCacheUtil.resolveClass(BridgeConstant.CLASS_CONCURRENT_MAP_CACHE_MANAGER);
      return ReflectionMetadataCacheUtil.resolveConstructor(clazz).newInstance();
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
    log.info(CommonConstant.STR_CONFIGURED_NO_OP_CACHE_MANAGER_CACHI);
    try {
      final Class<?> clazz =
          ReflectionMetadataCacheUtil.resolveClass(BridgeConstant.CLASS_NO_OP_CACHE_MANAGER);
      return ReflectionMetadataCacheUtil.resolveConstructor(clazz).newInstance();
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
