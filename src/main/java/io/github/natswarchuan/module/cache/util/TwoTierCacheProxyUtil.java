package io.github.natswarchuan.module.cache.util;

import io.github.natswarchuan.common.constant.BridgeConstant;
import io.github.natswarchuan.common.constant.CacheConstant;
import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.common.util.ReflectionMetadataCacheUtil;
import io.github.natswarchuan.exception.ProxyInvocationException;
import io.github.natswarchuan.module.cache.dto.TwoTierCachePairDto;
import java.lang.reflect.Proxy;
import java.util.List;
import java.util.Objects;
import java.util.concurrent.Callable;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;

/**
 * Pure-Java dynamic {@link Proxy} factory creating cohesive {@code TwoTierCache} and {@code
 * TwoTierCacheManager} beans over L1 Caffeine and L2 Redis with L2-TTL-aware backfill and zero
 * compile-time Spring imports.
 *
 * @author NatswarChuan
 * @version 0.1.7
 * @since 2026-12-29
 */
public final class TwoTierCacheProxyUtil {

  private TwoTierCacheProxyUtil() {
    throw new UnsupportedOperationException(CommonConstant.MSG_UTILITY_CLASS);
  }

  /** Builds a reflective {@code CacheManager} proxy pairing L1 Caffeine with L2 Redis. */
  public static Object createTwoTierCacheManager(final Object l1Manager, final Object l2Manager) {
    return createTwoTierCacheManager(l1Manager, l2Manager, null);
  }

  /** Builds a two-tier {@code CacheManager} proxy publishing cross-pod L1 evictions over Redis. */
  public static Object createTwoTierCacheManager(
      final Object l1Manager, final Object l2Manager, final Object redisConnectionFactory) {
    return createTwoTierCacheManager(
        TwoTierCachePairDto.builder()
            .l1Cache(l1Manager)
            .l2Cache(l2Manager)
            .redisConnectionFactory(redisConnectionFactory)
            .originPodId(io.github.natswarchuan.common.util.UuidUtil.generateUuidV7String())
            .invalidationChannel(CacheConstant.CHANNEL_CACHE_EVICT)
            .inspectPttlOnBackfill(false)
            .build());
  }

  /** Builds a configured two-tier {@code CacheManager} proxy from a descriptor DTO. */
  public static Object createTwoTierCacheManager(final TwoTierCachePairDto managerPair) {
    final Class<?> managerType =
        ReflectionMetadataCacheUtil.resolveClass(BridgeConstant.CLASS_SPRING_CACHE_MANAGER);
    if (Objects.isNull(managerType)) {
      return managerPair.getL1Cache();
    }
    final ConcurrentMap<String, Object> regionCache = new ConcurrentHashMap<>();
    return Proxy.newProxyInstance(
        managerType.getClassLoader(),
        new Class<?>[] {managerType},
        (proxy, method, args) -> {
          if (Objects.equals(method.getName(), CommonConstant.METHOD_EQUALS)) {
            return RedisPubSubBridgeUtil.isSameProxy(proxy, args);
          }
          if (Objects.equals(method.getName(), CommonConstant.METHOD_HASH_CODE)) {
            return System.identityHashCode(proxy);
          }
          return dispatchManagerCall(method.getName(), args, managerPair, regionCache);
        });
  }

  /** Dispatches {@code getCache}, {@code getCacheNames}, and {@code toString} on proxy. */
  public static Object dispatchManagerCall(
      final String methodName,
      final Object[] args,
      final TwoTierCachePairDto managerPair,
      final ConcurrentMap<String, Object> regionCache) {
    if (Objects.equals(methodName, BridgeConstant.STR_GET_CACHE)) {
      final String name = TwoTierCacheReflectUtil.extractFirstString(args);
      if (Objects.isNull(name)) {
        return null;
      }
      return regionCache.computeIfAbsent(name, r -> createRegionPairProxy(r, managerPair));
    }
    if (Objects.equals(methodName, BridgeConstant.METHOD_GET_CACHE_NAMES)) {
      return TwoTierCacheReflectUtil.readCacheNames(managerPair.getL1Cache());
    }
    if (Objects.equals(methodName, CommonConstant.METHOD_TO_STRING)) {
      return CacheConstant.TWO_TIER_MANAGER_LABEL;
    }
    return null;
  }

  /** Resolves and wraps a single named region across L1 and L2 managers. */
  public static Object createRegionPairProxy(
      final String regionName, final TwoTierCachePairDto managerPair) {
    final Class<?> cacheType =
        ReflectionMetadataCacheUtil.resolveClass(BridgeConstant.CLASS_SPRING_CACHE);
    if (Objects.isNull(cacheType)) {
      return TwoTierCacheReflectUtil.invokeGetCache(managerPair.getL1Cache(), regionName);
    }
    final TwoTierCachePairDto pair =
        managerPair.toBuilder()
            .regionName(regionName)
            .l1Cache(TwoTierCacheReflectUtil.invokeGetCache(managerPair.getL1Cache(), regionName))
            .l2Cache(TwoTierCacheReflectUtil.invokeGetCache(managerPair.getL2Cache(), regionName))
            .build();
    return Proxy.newProxyInstance(
        cacheType.getClassLoader(),
        new Class<?>[] {cacheType},
        (proxy, method, args) -> {
          if (Objects.equals(method.getName(), CommonConstant.METHOD_EQUALS)) {
            return RedisPubSubBridgeUtil.isSameProxy(proxy, args);
          }
          if (Objects.equals(method.getName(), CommonConstant.METHOD_HASH_CODE)) {
            return System.identityHashCode(proxy);
          }
          return dispatchCacheCall(method.getName(), args, pair);
        });
  }

  /** Dispatches full Spring {@code Cache} contract operations across L1 and L2 tiers. */
  public static Object dispatchCacheCall(
      final String methodName, final Object[] args, final TwoTierCachePairDto pair) {
    if (Objects.equals(methodName, BridgeConstant.METHOD_GET_NAME)) { return pair.getRegionName(); }
    if (Objects.equals(methodName, BridgeConstant.METHOD_GET_NATIVE_CACHE)) { return pair.getL1Cache(); }
    if (Objects.equals(methodName, BridgeConstant.STR_GET)) { return handleTwoTierGet(pair, args); }
    if (Objects.equals(methodName, BridgeConstant.STR_PUT)) { handleTwoTierPut(pair, args); return null; }
    if (Objects.equals(methodName, BridgeConstant.METHOD_PUT_IF_ABSENT)) { return handlePutIfAbsent(pair, args); }
    if (Objects.equals(methodName, BridgeConstant.STR_EVICT)) { handleTwoTierEvict(pair, args); return null; }
    if (Objects.equals(methodName, BridgeConstant.METHOD_EVICT_IF_PRESENT)) { return handleEvictIfPresent(pair, args); }
    return dispatchClearOrStandard(methodName, pair);
  }

  /** Handles {@code clear}, {@code invalidate}, and {@code toString} on cache proxy. */
  public static Object dispatchClearOrStandard(
      final String methodName, final TwoTierCachePairDto pair) {
    if (Objects.equals(methodName, BridgeConstant.METHOD_CLEAR)) {
      clearAndBroadcastRegion(pair);
      return null;
    }
    if (Objects.equals(methodName, BridgeConstant.METHOD_INVALIDATE)) {
      clearAndBroadcastRegion(pair);
      return Boolean.TRUE;
    }
    if (Objects.equals(methodName, CommonConstant.METHOD_TO_STRING)) {
      return CacheConstant.TWO_TIER_MANAGER_LABEL + pair.getRegionName();
    }
    return null;
  }

  /** Clears both tiers and broadcasts a scoped JSON region-clear message with pod origin. */
  public static void clearAndBroadcastRegion(final TwoTierCachePairDto pair) {
    SpringCacheTierOpsUtil.clearSingleCache(pair.getL1Cache());
    SpringCacheTierOpsUtil.clearSingleCache(pair.getL2Cache());
    TwoTierCacheInvalidationUtil.broadcastRegionClear(pair);
  }

  /** Dispatches 1-arg {@code get(key)}, 2-arg {@code get(key, Class)}, and {@code get(key, Callable)}. */
  public static Object handleTwoTierGet(final TwoTierCachePairDto pair, final Object[] args) {
    final String key = TwoTierCacheReflectUtil.extractFirstString(args);
    if (Objects.isNull(key)) {
      return null;
    }
    final Object resolved = readWithL2Backfill(pair, key);
    if (TwoTierCacheReflectUtil.isTwoArgInvocation(args)) {
      return handleTwoArgGet(pair, key, resolved, args[CommonConstant.ONE]);
    }
    if (Objects.isNull(resolved)) {
      return null;
    }
    return TwoTierCacheReflectUtil.wrapSimpleValue(resolved);
  }

  /** Resolves {@code get(key, Class)} or {@code get(key, Callable)} semantics cleanly. */
  public static Object handleTwoArgGet(
      final TwoTierCachePairDto pair,
      final String key,
      final Object resolved,
      final Object secondArg) {
    if (secondArg instanceof Callable<?> loader) {
      if (Objects.nonNull(resolved)) {
        return resolved;
      }
      return invokeLoaderAndPopulate(pair, key, loader);
    }
    return resolved;
  }

  /** Loads missing value via {@link Callable}, populating L2 then L1 before returning. */
  public static Object invokeLoaderAndPopulate(
      final TwoTierCachePairDto pair, final String key, final Callable<?> loader) {
    try {
      final Object loaded = loader.call();
      if (Objects.nonNull(loaded)) {
        SpringCacheTierOpsUtil.writeSingleCacheValue(pair.getL2Cache(), key, loaded);
        SpringCacheTierOpsUtil.writeSingleCacheValue(pair.getL1Cache(), key, loaded);
        TwoTierCacheInvalidationUtil.broadcastKeyEviction(pair, key);
      }
      return loaded;
    } catch (final RuntimeException runtimeEx) {
      throw runtimeEx;
    } catch (final Exception ex) {
      throw new ProxyInvocationException(key, ex);
    }
  }

  /** Performs L1 lookup and backfills from L2 only when remaining L2 TTL permits. */
  public static Object readWithL2Backfill(final TwoTierCachePairDto pair, final String key) {
    final Object l1Val = SpringCacheTierOpsUtil.readSingleCacheValue(pair.getL1Cache(), key);
    if (Objects.nonNull(l1Val)) {
      return l1Val;
    }
    final Object l2Val = SpringCacheTierOpsUtil.readSingleCacheValue(pair.getL2Cache(), key);
    if (Objects.isNull(l2Val)) {
      return null;
    }
    if (!pair.isInspectPttlOnBackfill()) {
      SpringCacheTierOpsUtil.writeSingleCacheValue(pair.getL1Cache(), key, l2Val);
      return l2Val;
    }
    final long remaining =
        SpringCacheRedisTtlUtil.resolveRemainingTtlMillis(
            pair.getRedisConnectionFactory(), pair.getL2Cache(), pair.getRegionName(), key);
    if (SpringCacheRedisTtlUtil.isBackfillAllowed(remaining)) {
      SpringCacheTierOpsUtil.writeSingleCacheValue(pair.getL1Cache(), key, l2Val);
    }
    return l2Val;
  }

  /** Handles {@code putIfAbsent(key, value)} returning existing wrapped value when present. */
  public static Object handlePutIfAbsent(final TwoTierCachePairDto pair, final Object[] args) {
    if (!TwoTierCacheReflectUtil.isTwoArgInvocation(args)) {
      return null;
    }
    final String key = TwoTierCacheReflectUtil.extractFirstString(args);
    if (Objects.isNull(key)) {
      return null;
    }
    final Object existing = readWithL2Backfill(pair, key);
    if (Objects.nonNull(existing)) {
      return TwoTierCacheReflectUtil.wrapSimpleValue(existing);
    }
    handleTwoTierPut(pair, args);
    return null;
  }

  /** Writes value into L2 then L1 tiers and broadcasts cross-pod invalidation. */
  public static void handleTwoTierPut(final TwoTierCachePairDto pair, final Object[] args) {
    if (!TwoTierCacheReflectUtil.isTwoArgInvocation(args)) {
      return;
    }
    final String key = TwoTierCacheReflectUtil.extractFirstString(args);
    if (Objects.isNull(key)) {
      return;
    }
    final Object value = args[CommonConstant.ONE];
    SpringCacheTierOpsUtil.writeSingleCacheValue(pair.getL2Cache(), key, value);
    SpringCacheTierOpsUtil.writeSingleCacheValue(pair.getL1Cache(), key, value);
    TwoTierCacheInvalidationUtil.broadcastKeyEviction(pair, key);
  }

  /** Evicts key from both L2 and L1 tiers and broadcasts JSON invalidation over Redis Pub/Sub. */
  public static void handleTwoTierEvict(final TwoTierCachePairDto pair, final Object[] args) {
    final String key = TwoTierCacheReflectUtil.extractFirstString(args);
    if (Objects.isNull(key)) {
      return;
    }
    SpringCacheTierOpsUtil.evictKeyAcrossTiers(List.of(pair.getL2Cache(), pair.getL1Cache()), key);
    TwoTierCacheInvalidationUtil.broadcastKeyEviction(pair, key);
  }

  /** Evicts key returning {@code true} when present in either tier prior to eviction. */
  public static Boolean handleEvictIfPresent(final TwoTierCachePairDto pair, final Object[] args) {
    final String key = TwoTierCacheReflectUtil.extractFirstString(args);
    if (Objects.isNull(key)) {
      return Boolean.FALSE;
    }
    final Object existing = readWithL2Backfill(pair, key);
    SpringCacheTierOpsUtil.evictKeyAcrossTiers(List.of(pair.getL2Cache(), pair.getL1Cache()), key);
    TwoTierCacheInvalidationUtil.broadcastKeyEviction(pair, key);
    return Objects.nonNull(existing);
  }

  /** Backwards-compatible delegate forwarding to {@link TwoTierCacheReflectUtil#invokeGetCache}. */
  public static Object invokeGetCache(final Object manager, final String regionName) {
    return TwoTierCacheReflectUtil.invokeGetCache(manager, regionName);
  }
}
