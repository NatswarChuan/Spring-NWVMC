package io.github.natswarchuan.module.cache.util;

import io.github.natswarchuan.common.constant.BridgeConstant;
import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.common.util.ReflectionMetadataCacheUtil;
import java.lang.reflect.Method;
import java.nio.charset.StandardCharsets;
import java.util.Objects;
import lombok.extern.slf4j.Slf4j;

/**
 * Pure reflective Redis cache prefix-eviction utility invoking {@code RedisCacheWriter#clean} so
 * entity-scoped invalidations do not wipe unrelated entities or tenants.
 *
 * @author NatswarChuan
 * @version 0.1.4
 * @since 2026-12-21
 */
@Slf4j
public final class SpringCacheRedisEvictionUtil {

  private SpringCacheRedisEvictionUtil() {
    throw new UnsupportedOperationException(CommonConstant.MSG_UTILITY_CLASS);
  }

  /**
   * Attempts scoped Redis pattern invalidation via {@code RedisCacheWriter#clean(String, byte[])}.
   *
   * @param cache target Spring {@code Cache} handle
   * @param entityPrefix tenant- and entity-scoped key prefix
   * @return {@code true} when pattern eviction succeeded against a Redis cache writer
   */
  public static boolean tryEvictPrefixFromRedisCache(
      final Object cache, final String entityPrefix) {
    try {
      final Method getNative = ReflectionMetadataCacheUtil.resolveMethod(
          cache.getClass(), BridgeConstant.STR_GET_NATIVE_CACHE);
      final Method getName = ReflectionMetadataCacheUtil.resolveMethod(
          cache.getClass(), BridgeConstant.STR_GET_NAME);
      if (Objects.isNull(getNative)) {
        return false;
      }
      if (Objects.isNull(getName)) {
        return false;
      }
      final Object nativeWriter = getNative.invoke(cache);
      final Class<?> writerClass =
          ReflectionMetadataCacheUtil.resolveClass(BridgeConstant.CLASS_REDIS_CACHE_WRITER);
      if (Objects.isNull(nativeWriter)) {
        return false;
      }
      if (Objects.isNull(writerClass)) {
        return false;
      }
      if (!writerClass.isInstance(nativeWriter)) {
        return false;
      }
      final String cacheName = String.valueOf(getName.invoke(cache));
      final String keyPrefix = resolveRedisKeyPrefix(cache, cacheName);
      final byte[] pattern =
          (keyPrefix + entityPrefix + BridgeConstant.REDIS_WILDCARD)
              .getBytes(StandardCharsets.UTF_8);
      final Method cleanMethod = ReflectionMetadataCacheUtil.resolveMethod(
          writerClass, BridgeConstant.STR_CLEAN, String.class, byte[].class);
      if (Objects.isNull(cleanMethod)) {
        return false;
      }
      cleanMethod.invoke(nativeWriter, cacheName, pattern);
      return true;
    } catch (final Exception ex) {
      log.debug(CommonConstant.STR_REFLECTIVE_CAFFEINE_CACHE_MANAGER_IN, ex.getMessage(), ex);
      return false;
    }
  }

  /**
   * Reads configured Redis key prefix reflectively from {@code RedisCache#getCacheConfiguration}.
   *
   * @param cache target Spring {@code Cache} handle
   * @param cacheName configured cache region name
   * @return resolved Redis key prefix or empty string
   */
  public static String resolveRedisKeyPrefix(final Object cache, final String cacheName) {
    try {
      final Method getConfig = ReflectionMetadataCacheUtil.resolveMethod(
          cache.getClass(), BridgeConstant.STR_GET_CACHE_CONFIGURATION);
      if (Objects.isNull(getConfig)) {
        return CommonConstant.EMPTY_STRING;
      }
      final Object config = getConfig.invoke(cache);
      if (Objects.isNull(config)) {
        return CommonConstant.EMPTY_STRING;
      }
      final Method getKeyPrefixFor = ReflectionMetadataCacheUtil.resolveMethod(
          config.getClass(), BridgeConstant.STR_GET_KEY_PREFIX_FOR, String.class);
      if (Objects.isNull(getKeyPrefixFor)) {
        return CommonConstant.EMPTY_STRING;
      }
      return Objects.toString(
          getKeyPrefixFor.invoke(config, cacheName), CommonConstant.EMPTY_STRING);
    } catch (final Exception ex) {
      return CommonConstant.EMPTY_STRING;
    }
  }
}
