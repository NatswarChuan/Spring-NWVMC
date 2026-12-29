package io.github.natswarchuan.module.cache.util;

import io.github.natswarchuan.common.constant.BridgeConstant;
import io.github.natswarchuan.common.constant.CacheConstant;
import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.common.util.ReflectionMetadataCacheUtil;
import java.lang.reflect.Method;
import java.nio.charset.StandardCharsets;
import java.util.Objects;

/**
 * Pure-Java reflective utility inspecting remaining Redis {@code PTTL} for L2 cache entries using
 * the active {@code RedisConnectionFactory} and resolved cache key prefix.
 *
 * @author NatswarChuan
 * @version 0.1.8
 * @since 2026-12-29
 */
public final class SpringCacheRedisTtlUtil {

  private SpringCacheRedisTtlUtil() {
    throw new UnsupportedOperationException(CommonConstant.MSG_UTILITY_CLASS);
  }

  /**
   * Backward-compatible 3-arg delegate returning {@link CacheConstant#REDIS_PTTL_NO_EXPIRATION}
   * when no explicit {@code RedisConnectionFactory} is supplied.
   */
  public static long resolveRemainingTtlMillis(
      final Object l2Cache, final String regionName, final String key) {
    return resolveRemainingTtlMillis(null, l2Cache, regionName, key);
  }

  /** Queries remaining TTL in milliseconds for the prefixed Redis key via {@code connectionFactory}. */
  public static long resolveRemainingTtlMillis(
      final Object connectionFactory,
      final Object l2Cache,
      final String regionName,
      final String key) {
    if (Objects.isNull(connectionFactory)) {
      return CacheConstant.REDIS_PTTL_NO_EXPIRATION;
    }
    if (Objects.isNull(key)) {
      return CacheConstant.REDIS_PTTL_NO_EXPIRATION;
    }
    final String prefix =
        SpringCacheRedisEvictionUtil.resolveRedisKeyPrefix(l2Cache, regionName);
    final String redisKey = prefix + key;
    return queryConnectionFactoryPttl(connectionFactory, redisKey);
  }

  /** Obtains a reflective Redis connection from {@code connectionFactory} and invokes {@code pTtl}. */
  public static long queryConnectionFactoryPttl(
      final Object connectionFactory, final String redisKey) {
    try {
      final Method getConn =
          ReflectionMetadataCacheUtil.resolveMethod(
              connectionFactory.getClass(), BridgeConstant.METHOD_GET_CONNECTION);
      if (Objects.isNull(getConn)) {
        return CacheConstant.REDIS_PTTL_NO_EXPIRATION;
      }
      final Object connection = getConn.invoke(connectionFactory);
      if (Objects.isNull(connection)) {
        return CacheConstant.REDIS_PTTL_NO_EXPIRATION;
      }
      return invokePttlAndClose(connection, redisKey.getBytes(StandardCharsets.UTF_8));
    } catch (final Exception ex) {
      return CacheConstant.REDIS_PTTL_NO_EXPIRATION;
    }
  }

  /** Invokes {@code pTtl} on a reflective {@code RedisConnection} and always closes it. */
  public static long invokePttlAndClose(final Object connection, final byte[] rawKey) {
    try {
      final Method keyCmds =
          ReflectionMetadataCacheUtil.resolveMethod(
              connection.getClass(), BridgeConstant.METHOD_KEY_COMMANDS);
      Object target = connection;
      if (Objects.nonNull(keyCmds)) {
        target = keyCmds.invoke(connection);
      }
      final Method pTtl =
          ReflectionMetadataCacheUtil.resolveMethod(
              target.getClass(), BridgeConstant.METHOD_PTTL, byte[].class);
      if (Objects.isNull(pTtl)) {
        return CacheConstant.REDIS_PTTL_NO_EXPIRATION;
      }
      final Object result = pTtl.invoke(target, (Object) rawKey);
      if (result instanceof Long millis) {
        return millis;
      }
      return CacheConstant.REDIS_PTTL_NO_EXPIRATION;
    } catch (final Exception ex) {
      return CacheConstant.REDIS_PTTL_NO_EXPIRATION;
    } finally {
      closeQuietly(connection);
    }
  }

  /** Closes a reflective {@code AutoCloseable} connection without throwing. */
  public static void closeQuietly(final Object candidate) {
    if (candidate instanceof AutoCloseable closeable) {
      try {
        closeable.close();
      } catch (final Exception ignored) {
        // Ignored on cleanup
      }
    }
  }

  /** Returns {@code true} when an L2 TTL value indicates an entry may be safely backfilled to L1. */
  public static boolean isBackfillAllowed(final long remainingTtlMillis) {
    if (remainingTtlMillis == CacheConstant.REDIS_PTTL_NO_EXPIRATION) {
      return true;
    }
    return remainingTtlMillis > CommonConstant.ZERO_LONG;
  }
}
