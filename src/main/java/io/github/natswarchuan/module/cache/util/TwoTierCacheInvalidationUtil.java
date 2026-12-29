package io.github.natswarchuan.module.cache.util;

import io.github.natswarchuan.common.constant.CacheConstant;
import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.module.cache.dto.TwoTierCachePairDto;
import io.github.natswarchuan.module.cache.helper.RedisCacheInvalidationHelper;
import java.lang.reflect.Method;
import java.util.Objects;
import lombok.extern.slf4j.Slf4j;

/**
 * Stateless helper publishing scoped JSON cache invalidation messages and managing reflective
 * {@code RedisMessageListenerContainer} shutdown without exceeding class line ceilings.
 *
 * @author NatswarChuan
 * @version 0.1.8
 * @since 2026-12-29
 */
@Slf4j
public final class TwoTierCacheInvalidationUtil {

  private TwoTierCacheInvalidationUtil() {
    throw new UnsupportedOperationException(CommonConstant.MSG_UTILITY_CLASS);
  }

  /** Broadcasts a JSON single-key invalidation message on the pair's scoped channel. */
  public static void broadcastKeyEviction(final TwoTierCachePairDto pair, final String key) {
    final String json =
        new RedisCacheInvalidationHelper()
            .encodeKeyEviction(pair.getRegionName(), key, pair.getOriginPodId());
    final String channel = resolveChannel(pair);
    RedisPubSubBridgeUtil.publishViaConnectionFactory(
        pair.getRedisConnectionFactory(), channel, json);
  }

  /** Broadcasts a JSON region-clear invalidation message on the pair's scoped channel. */
  public static void broadcastRegionClear(final TwoTierCachePairDto pair) {
    final String json =
        new RedisCacheInvalidationHelper()
            .encodeRegionClear(pair.getRegionName(), pair.getOriginPodId());
    final String channel = resolveChannel(pair);
    RedisPubSubBridgeUtil.publishViaConnectionFactory(
        pair.getRedisConnectionFactory(), channel, json);
  }

  /** Resolves configured invalidation channel defaulting to {@link CacheConstant#CHANNEL_CACHE_EVICT}. */
  public static String resolveChannel(final TwoTierCachePairDto pair) {
    return Objects.requireNonNullElse(
        pair.getInvalidationChannel(), CacheConstant.CHANNEL_CACHE_EVICT);
  }

  /** Tracks a started Pub/Sub listener container for clean {@code ContextClosedEvent} shutdown. */
  public static void registerListenerContainer(final Object container) {
    if (Objects.nonNull(container)) {
      CacheConstant.ACTIVE_REDIS_PUBSUB_CONTAINERS.add(container);
    }
  }

  /** Stops and destroys all active Redis Pub/Sub listener containers on context close. */
  public static void stopAllListenerContainers() {
    for (final Object container : CacheConstant.ACTIVE_REDIS_PUBSUB_CONTAINERS) {
      stopListenerContainer(container, CacheConstant.CHANNEL_CACHE_EVICT_SUFFIX);
    }
    CacheConstant.ACTIVE_REDIS_PUBSUB_CONTAINERS.clear();
  }

  /** Stops and destroys a reflective {@code RedisMessageListenerContainer} on shutdown. */
  public static void stopListenerContainer(final Object container, final String channel) {
    if (Objects.isNull(container)) {
      return;
    }
    try {
      final Method stop =
          io.github.natswarchuan.common.util.ReflectionMetadataCacheUtil.resolveMethod(
              container.getClass(), CacheConstant.METHOD_STOP);
      if (Objects.nonNull(stop)) {
        stop.invoke(container);
      }
      final Method destroy =
          io.github.natswarchuan.common.util.ReflectionMetadataCacheUtil.resolveMethod(
              container.getClass(), CacheConstant.METHOD_DESTROY);
      if (Objects.nonNull(destroy)) {
        destroy.invoke(container);
      }
    } catch (final Exception ex) {
      log.warn(CacheConstant.LOG_WARN_CACHE_PUBSUB_LIFECYCLE, channel, ex.getMessage());
    }
  }
}
