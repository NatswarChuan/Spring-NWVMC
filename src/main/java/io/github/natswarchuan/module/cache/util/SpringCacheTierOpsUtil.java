package io.github.natswarchuan.module.cache.util;

import com.github.benmanes.caffeine.cache.Cache;
import io.github.natswarchuan.common.constant.BridgeConstant;
import io.github.natswarchuan.common.constant.CacheConstant;
import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.common.util.ReflectionMetadataCacheUtil;
import io.github.natswarchuan.module.security.context.TenantContextHolder;
import java.lang.reflect.Method;
import java.util.List;
import java.util.Objects;
import java.util.concurrent.ConcurrentMap;
import lombok.extern.slf4j.Slf4j;

/**
 * Stateless utility methods for reading, writing, backfilling, and evicting individual Spring
 * {@code Cache} tier instances via cached reflection metadata.
 *
 * @author NatswarChuan
 * @version 0.1.2
 * @since 2026-12-08
 */
@Slf4j
public final class SpringCacheTierOpsUtil {

  private SpringCacheTierOpsUtil() {
    throw new UnsupportedOperationException(CommonConstant.MSG_UTILITY_CLASS);
  }

  /**
   * Reads and unwraps {@code Cache.ValueWrapper#get()} from one Spring {@code Cache} tier.
   *
   * @param cache target Spring {@code Cache} handle
   * @param key cache entry key
   * @return unwrapped cached value, or {@code null} when absent
   */
  public static Object readSingleCacheValue(final Object cache, final String key) {
    try {
      final Method getMethod = ReflectionMetadataCacheUtil.resolveMethod(
          cache.getClass(), BridgeConstant.STR_GET, Object.class);
      if (Objects.isNull(getMethod)) {
        return null;
      }
      final Object wrapper = getMethod.invoke(cache, key);
      if (Objects.isNull(wrapper)) {
        return null;
      }
      final Method unwrap =
          ReflectionMetadataCacheUtil.resolveMethod(wrapper.getClass(), BridgeConstant.STR_GET);
      if (Objects.isNull(unwrap)) {
        return null;
      }
      return unwrap.invoke(wrapper);
    } catch (final Exception ex) {
      return null;
    }
  }

  /**
   * Backfills preceding cache tiers sequentially using {@code value} when not already populated.
   *
   * @param caches ordered list of Spring {@code Cache} handles
   * @param key cache entry key
   * @param value resolved value to backfill
   * @param <C> Spring cache handle type
   */
  public static <C> void backfillUpperTiers(
      final List<C> caches, final String key, final Object value) {
    for (int i = CommonConstant.ZERO; i < caches.size(); i++) {
      final C cache = caches.get(i);
      if (Objects.nonNull(readSingleCacheValue(cache, key))) {
        break;
      }
      writeSingleCacheValue(cache, key, value);
    }
  }

  /**
   * Writes {@code key} and {@code value} to every configured Spring cache tier.
   *
   * @param caches ordered list of Spring {@code Cache} handles
   * @param key cache entry key
   * @param value cached value
   * @param <C> Spring cache handle type
   */
  public static <C> void putValueAcrossTiers(
      final List<C> caches, final String key, final Object value) {
    for (final C cache : caches) {
      writeSingleCacheValue(cache, key, value);
    }
  }

  /**
   * Writes one entry into a Spring {@code Cache} instance reflectively.
   *
   * @param cache target Spring {@code Cache} handle
   * @param key cache entry key
   * @param value value to store
   */
  public static void writeSingleCacheValue(
      final Object cache, final String key, final Object value) {
    try {
      final Method putMethod = ReflectionMetadataCacheUtil.resolveMethod(
          cache.getClass(), BridgeConstant.STR_PUT, Object.class, Object.class);
      if (Objects.nonNull(putMethod)) {
        putMethod.invoke(cache, key, value);
      }
    } catch (final Exception ex) {
      log.debug(CommonConstant.STR_REFLECTIVE_CAFFEINE_CACHE_MANAGER_IN, ex.getMessage(), ex);
    }
  }

  /**
   * Evicts one entry key from every configured Spring cache tier.
   *
   * @param caches ordered list of Spring {@code Cache} handles
   * @param key cache entry key to evict
   * @param <C> Spring cache handle type
   */
  public static <C> void evictKeyAcrossTiers(final List<C> caches, final String key) {
    for (final C cache : caches) {
      try {
        final Method evictMethod = ReflectionMetadataCacheUtil.resolveMethod(
            cache.getClass(), BridgeConstant.STR_EVICT, Object.class);
        if (Objects.nonNull(evictMethod)) {
          evictMethod.invoke(cache, key);
        }
      } catch (final Exception ex) {
        log.debug(CommonConstant.STR_REFLECTIVE_CAFFEINE_CACHE_MANAGER_IN, ex.getMessage(), ex);
      }
    }
  }

  /**
   * Prefixes a non-empty evaluated cache key with the active tenant scope to prevent cross-tenant
   * cache collisions across L1 Caffeine and L2 Redis tiers.
   *
   * @param rawKey evaluated cache key
   * @return tenant-namespaced key or empty string
   */
  public static String namespaceKeyWithTenant(final String rawKey) {
    if (rawKey.isEmpty()) {
      return rawKey;
    }
    final String activeTenant = TenantContextHolder.getTenantId();
    if (Objects.isNull(activeTenant)) {
      return CacheConstant.DEFAULT_CACHE_TENANT_SCOPE + CommonConstant.COLON_SEPARATOR + rawKey;
    }
    if (activeTenant.isBlank()) {
      return CacheConstant.DEFAULT_CACHE_TENANT_SCOPE + CommonConstant.COLON_SEPARATOR + rawKey;
    }
    return activeTenant.trim() + CommonConstant.COLON_SEPARATOR + rawKey;
  }

  /**
   * Clears entries matching {@code entityPrefix} on native Caffeine/ConcurrentMap/Redis stores;
   * invokes {@code clear()} only when {@code entityPrefix} is {@code null}.
   *
   * @param caches ordered list of Spring {@code Cache} handles
   * @param entityPrefix optional key prefix to evict selectively
   * @param <C> Spring cache handle type
   */
  public static <C> void evictPrefixOrClearTiers(
      final List<C> caches, final String entityPrefix) {
    for (final C cache : caches) {
      if (Objects.isNull(entityPrefix)) {
        clearSingleCache(cache);
        continue;
      }
      if (tryEvictPrefixFromNativeCaffeine(cache, entityPrefix)) {
        continue;
      }
      if (SpringCacheRedisEvictionUtil.tryEvictPrefixFromRedisCache(cache, entityPrefix)) {
        continue;
      }
      log.debug(CommonConstant.STR_REFLECTIVE_CAFFEINE_CACHE_MANAGER_IN, entityPrefix, cache);
    }
  }

  /**
   * Attempts prefix-only invalidation when the native store is Caffeine or a {@link ConcurrentMap}.
   *
   * @param cache target Spring {@code Cache} handle
   * @param entityPrefix key prefix to remove
   * @return {@code true} if prefix eviction succeeded via native in-memory map
   */
  @SuppressWarnings(CommonConstant.SUPPRESS_UNCHECKED)
  public static boolean tryEvictPrefixFromNativeCaffeine(
      final Object cache, final String entityPrefix) {
    if (Objects.isNull(entityPrefix)) {
      return false;
    }
    try {
      final Object targetCache = unwrapDecoratedCache(cache);
      final Method getNative = ReflectionMetadataCacheUtil.resolveMethod(
          targetCache.getClass(), BridgeConstant.STR_GET_NATIVE_CACHE);
      if (Objects.isNull(getNative)) {
        return false;
      }
      final Object nativeStore = getNative.invoke(targetCache);
      if (nativeStore instanceof Cache<?, ?> caffeineCache) {
        ((Cache<Object, Object>) caffeineCache)
            .asMap()
            .keySet()
            .removeIf(key -> startsWithEntityPrefix(key, entityPrefix));
        return true;
      }
      if (nativeStore instanceof ConcurrentMap<?, ?> mapStore) {
        mapStore.keySet().removeIf(key -> startsWithEntityPrefix(key, entityPrefix));
        return true;
      }
    } catch (final Exception ex) {
      return false;
    }
    return false;
  }

  /** Unwraps decorated caches such as {@code TransactionAwareCacheDecorator#getTargetCache()}. */
  public static Object unwrapDecoratedCache(final Object cache) {
    Object current = cache;
    for (int depth = CommonConstant.ZERO; depth < CommonConstant.FIVE; depth++) {
      final Method getTarget = ReflectionMetadataCacheUtil.resolveMethod(
          current.getClass(),
          io.github.natswarchuan.common.constant.BatchCopyConstant.METHOD_GET_TARGET_CACHE);
      if (Objects.isNull(getTarget)) {
        return current;
      }
      try {
        final Object next = getTarget.invoke(current);
        if (Objects.isNull(next)) {
          return current;
        }
        current = next;
      } catch (final Exception ignored) {
        return current;
      }
    }
    return current;
  }

  /**
   * Checks safely whether a non-null cache key begins with {@code entityPrefix}.
   *
   * @param key candidate cache key
   * @param entityPrefix expected string prefix
   * @return {@code true} when {@code key} is non-null and begins with {@code entityPrefix}
   */
  public static boolean startsWithEntityPrefix(final Object key, final String entityPrefix) {
    if (Objects.isNull(key)) {
      return false;
    }
    return key.toString().startsWith(entityPrefix);
  }

  /**
   * Invokes {@code Cache#clear()} on one Spring cache tier reflectively.
   *
   * @param cache target Spring {@code Cache} handle
   */
  public static void clearSingleCache(final Object cache) {
    try {
      final Method clearMethod = ReflectionMetadataCacheUtil.resolveMethod(
          cache.getClass(), BridgeConstant.STR_CLEAR);
      if (Objects.nonNull(clearMethod)) {
        clearMethod.invoke(cache);
      }
    } catch (final Exception ex) {
      log.debug(CommonConstant.STR_REFLECTIVE_CAFFEINE_CACHE_MANAGER_IN, ex.getMessage(), ex);
    }
  }
}
