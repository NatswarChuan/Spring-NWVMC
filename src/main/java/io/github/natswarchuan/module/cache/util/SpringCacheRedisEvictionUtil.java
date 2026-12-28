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
    if (Objects.isNull(entityPrefix)) {
      return false;
    }
    if (entityPrefix.isBlank()) {
      return false;
    }
    try {
      final Object targetCache = SpringCacheTierOpsUtil.unwrapDecoratedCache(cache);
      final Object nativeWriter = resolveNativeCacheWriter(targetCache);
      if (Objects.isNull(nativeWriter)) {
        return false;
      }
      return invokeRedisWriterClean(targetCache, nativeWriter, entityPrefix);
    } catch (final Exception ex) {
      log.debug(CommonConstant.STR_REFLECTIVE_CAFFEINE_CACHE_MANAGER_IN, ex.getMessage(), ex);
      return false;
    }
  }

  /** Extracts the underlying {@code RedisCacheWriter} instance when present and compatible. */
  public static Object resolveNativeCacheWriter(final Object targetCache) throws Exception {
    final Method getNative = ReflectionMetadataCacheUtil.resolveMethod(
        targetCache.getClass(), BridgeConstant.STR_GET_NATIVE_CACHE);
    if (Objects.isNull(getNative)) {
      return null;
    }
    final Object nativeWriter = getNative.invoke(targetCache);
    final Class<?> writerClass =
        ReflectionMetadataCacheUtil.resolveClass(BridgeConstant.CLASS_REDIS_CACHE_WRITER);
    if (Objects.isNull(nativeWriter)) {
      return null;
    }
    if (Objects.isNull(writerClass)) {
      return null;
    }
    if (!writerClass.isInstance(nativeWriter)) {
      return null;
    }
    return nativeWriter;
  }

  /** Invokes {@code RedisCacheWriter#clean(String, byte[])} with prefix-scoped wildcard bytes. */
  public static boolean invokeRedisWriterClean(
      final Object targetCache, final Object nativeWriter, final String entityPrefix)
      throws Exception {
    final Method getName = ReflectionMetadataCacheUtil.resolveMethod(
        targetCache.getClass(), BridgeConstant.STR_GET_NAME);
    if (Objects.isNull(getName)) {
      return false;
    }
    final Class<?> writerClass =
        ReflectionMetadataCacheUtil.resolveClass(BridgeConstant.CLASS_REDIS_CACHE_WRITER);
    final Method cleanMethod = ReflectionMetadataCacheUtil.resolveMethod(
        writerClass, BridgeConstant.STR_CLEAN, String.class, byte[].class);
    if (Objects.isNull(cleanMethod)) {
      return false;
    }
    final String cacheName = String.valueOf(getName.invoke(targetCache));
    final String keyPrefix = resolveRedisKeyPrefix(targetCache, cacheName);
    final String escapedEntityPrefix = escapeRedisGlob(entityPrefix);
    final byte[] pattern =
        (keyPrefix + escapedEntityPrefix + BridgeConstant.REDIS_WILDCARD)
            .getBytes(StandardCharsets.UTF_8);
    cleanMethod.invoke(nativeWriter, cacheName, pattern);
    return true;
  }

  /** Escapes Redis glob metacharacters ({@code \ * ? [ ]}) inside a literal prefix. */
  public static String escapeRedisGlob(final String raw) {
    final StringBuilder escaped = new StringBuilder(raw.length());
    for (int i = CommonConstant.ZERO; i < raw.length(); i++) {
      final char ch = raw.charAt(i);
      if (isRedisGlobMeta(ch)) {
        escaped.append('\\');
      }
      escaped.append(ch);
    }
    return escaped.toString();
  }

  /** Returns {@code true} when {@code ch} is a Redis GLOB pattern metacharacter. */
  public static boolean isRedisGlobMeta(final char ch) {
    if (ch == '\\') {
      return true;
    }
    if (ch == '*') {
      return true;
    }
    if (ch == '?') {
      return true;
    }
    if (ch == '[') {
      return true;
    }
    return ch == ']';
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
