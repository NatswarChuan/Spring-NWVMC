package io.github.natswarchuan.module.cache.util;

import io.github.natswarchuan.common.constant.BridgeConstant;
import io.github.natswarchuan.common.constant.CacheConstant;
import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.common.util.ReflectionMetadataCacheUtil;
import java.lang.reflect.Method;
import java.nio.charset.StandardCharsets;
import java.util.Objects;

/**
 * Pure-Java reflective utility inspecting remaining Redis {@code PTTL} for L2 cache entries so
 * L1 Caffeine backfills skip already-expired entries and respect remaining TTL windows.
 *
 * @author NatswarChuan
 * @version 0.1.7
 * @since 2026-12-29
 */
public final class SpringCacheRedisTtlUtil {

  private SpringCacheRedisTtlUtil() {
    throw new UnsupportedOperationException(CommonConstant.MSG_UTILITY_CLASS);
  }

  /**
   * Returns remaining TTL in milliseconds for {@code region::key} on Redis when resolvable, or
   * {@link CacheConstant#REDIS_PTTL_NO_EXPIRATION} when unavailable.
   */
  public static long resolveRemainingTtlMillis(
      final Object l2Cache, final String regionName, final String key) {
    if (Objects.isNull(l2Cache)) {
      return CacheConstant.REDIS_PTTL_NO_EXPIRATION;
    }
    try {
      final Method getNative =
          ReflectionMetadataCacheUtil.resolveMethod(
              l2Cache.getClass(), BridgeConstant.METHOD_GET_NATIVE_CACHE);
      if (Objects.isNull(getNative)) {
        return CacheConstant.REDIS_PTTL_NO_EXPIRATION;
      }
      final Object writer = getNative.invoke(l2Cache);
      if (Objects.isNull(writer)) {
        return CacheConstant.REDIS_PTTL_NO_EXPIRATION;
      }
      return queryWriterPttlOrDefault(writer, regionName, key);
    } catch (final Exception ex) {
      return CacheConstant.REDIS_PTTL_NO_EXPIRATION;
    }
  }

  /** Attempts to query {@code connection.keyCommands().pTtl(bytes)} via cached reflection. */
  public static long queryWriterPttlOrDefault(
      final Object writer, final String regionName, final String key) {
    try {
      final Method getFactory =
          ReflectionMetadataCacheUtil.resolveMethod(
              writer.getClass(), BridgeConstant.METHOD_GET_CONNECTION_FACTORY);
      if (Objects.isNull(getFactory)) {
        return CacheConstant.REDIS_PTTL_NO_EXPIRATION;
      }
      final Object factory = getFactory.invoke(writer);
      if (Objects.isNull(factory)) {
        return CacheConstant.REDIS_PTTL_NO_EXPIRATION;
      }
      final Method getConn =
          ReflectionMetadataCacheUtil.resolveMethod(
              factory.getClass(), BridgeConstant.METHOD_GET_CONNECTION);
      if (Objects.isNull(getConn)) {
        return CacheConstant.REDIS_PTTL_NO_EXPIRATION;
      }
      final Object connection = getConn.invoke(factory);
      if (Objects.isNull(connection)) {
        return CacheConstant.REDIS_PTTL_NO_EXPIRATION;
      }
      final String redisKey = regionName + CacheConstant.REDIS_KEY_SEPARATOR + key;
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
