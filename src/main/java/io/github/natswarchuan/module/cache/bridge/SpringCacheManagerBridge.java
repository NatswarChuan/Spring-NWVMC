package io.github.natswarchuan.module.cache.bridge;

import io.github.natswarchuan.common.constant.BridgeConstant;
import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.common.util.ReflectionMetadataCacheUtil;
import io.github.natswarchuan.core.bridge.RuntimeContext;
import io.github.natswarchuan.module.cache.util.SpringCacheTierOpsUtil;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Objects;
import lombok.extern.slf4j.Slf4j;

/**
 * Pure Java reflection bridge connecting {@code AutoCacheAspect} to host Spring {@code
 * CacheManager} beans (Caffeine, Redis, Two-Tier Composite, Simple, NoOp) with L1/L2 read-through
 * backfill and synchronized invalidation.
 *
 * @author NatswarChuan
 * @version 0.1.3
 * @since 2026-12-08
 */
@Slf4j
public final class SpringCacheManagerBridge {

  private SpringCacheManagerBridge() {
    throw new UnsupportedOperationException(CommonConstant.MSG_UTILITY_CLASS);
  }

  /**
   * Resolves the active host Spring {@code CacheManager} bean from {@link RuntimeContext} if
   * present.
   *
   * @param context framework runtime context (nullable)
   * @return host {@code CacheManager} bean or {@code null} in standalone mode
   */
  public static Object resolveCacheManager(final RuntimeContext context) {
    if (Objects.isNull(context)) {
      return null;
    }
    final Class<?> managerClass =
        ReflectionMetadataCacheUtil.resolveClass(BridgeConstant.CLASS_CACHE_MANAGER);
    if (Objects.isNull(managerClass)) {
      return null;
    }
    try {
      return context.getBean(managerClass);
    } catch (final Exception ex) {
      log.debug(CommonConstant.STR_REFLECTIVE_CAFFEINE_CACHE_MANAGER_IN, ex.getMessage(), ex);
      return null;
    }
  }

  /**
   * Resolves ordered Spring {@code Cache} handles for {@code regionName}, expanding composite
   * L1+L2 managers so reads backfill L1 and writes/evictions propagate across every tier.
   *
   * @param cacheManager host {@code CacheManager} instance
   * @param regionName logical cache region name
   * @return non-null ordered list of Spring {@code Cache} objects
   */
  @SuppressWarnings(CommonConstant.SUPPRESS_UNCHECKED)
  public static <C> List<C> resolveRegionCaches(
      final Object cacheManager, final String regionName) {
    final List<C> resolved = new ArrayList<>();
    if (Objects.isNull(cacheManager)) {
      return resolved;
    }
    final List<Object> delegates = extractCompositeManagers(cacheManager);
    if (delegates.isEmpty()) {
      appendSingleRegionCache(cacheManager, regionName, (List<Object>) resolved);
      return resolved;
    }
    for (final Object delegate : delegates) {
      appendSingleRegionCache(delegate, regionName, (List<Object>) resolved);
    }
    return resolved;
  }

  /** Extracts delegate cache managers when {@code cacheManager} is a composite manager. */
  public static List<Object> extractCompositeManagers(final Object cacheManager) {
    final List<Object> delegates = new ArrayList<>();
    try {
      final Object rawList = readRawCompositeDelegates(cacheManager);
      appendDelegateItems(rawList, delegates);
    } catch (final Exception ex) {
      log.debug(CommonConstant.STR_COMPOSITE_CACHE_MANAGER_CREATION_FAI, ex.getMessage(), ex);
    }
    return delegates;
  }

  /**
   * Reads delegate cache-manager collection from a getter method or backing {@code cacheManagers}
   * field.
   *
   * @param cacheManager composite cache manager candidate
   * @return raw collection of delegate cache managers or {@code null}
   * @throws Exception if reflective field/method invocation fails
   */
  public static Object readRawCompositeDelegates(final Object cacheManager) throws Exception {
    final Method getter = ReflectionMetadataCacheUtil.resolveMethod(
        cacheManager.getClass(), BridgeConstant.STR_GET_CACHE_MANAGERS);
    if (Objects.nonNull(getter)) {
      return getter.invoke(cacheManager);
    }
    final Field field = ReflectionMetadataCacheUtil.resolveFieldByName(
        cacheManager.getClass(), BridgeConstant.FIELD_CACHE_MANAGERS);
    if (Objects.isNull(field)) {
      return null;
    }
    return field.get(cacheManager);
  }

  /**
   * Copies non-null delegate cache managers from {@code rawList} into {@code target}.
   *
   * @param rawList candidate collection returned reflectively
   * @param target ordered destination delegate list
   */
  public static void appendDelegateItems(final Object rawList, final List<Object> target) {
    if (!(rawList instanceof Collection<?> managerCollection)) {
      return;
    }
    for (final Object item : managerCollection) {
      if (Objects.nonNull(item)) {
        target.add(item);
      }
    }
  }

  /** Looks up {@code regionName} on a single {@code CacheManager} and appends when non-null. */
  public static void appendSingleRegionCache(
      final Object cacheManager, final String regionName, final List<Object> target) {
    try {
      final Method getCache = ReflectionMetadataCacheUtil.resolveMethod(
          cacheManager.getClass(), BridgeConstant.STR_GET_CACHE, String.class);
      if (Objects.isNull(getCache)) {
        return;
      }
      final Object cache = getCache.invoke(cacheManager, regionName);
      if (Objects.nonNull(cache)) {
        target.add(cache);
      }
    } catch (final Exception ex) {
      log.debug(CommonConstant.STR_REFLECTIVE_CAFFEINE_CACHE_MANAGER_IN, ex.getMessage(), ex);
    }
  }

  /**
   * Reads a cached value sequentially across ordered cache tiers, backfilling higher L1 tiers on
   * downstream hits.
   *
   * @param caches ordered Spring {@code Cache} handles
   * @param key cache entry key
   * @param <T> expected cached value type
   * @param <C> Spring cache handle type
   * @return unwrapped cached value, or {@code null} on miss
   */
  @SuppressWarnings(CommonConstant.SUPPRESS_UNCHECKED)
  public static <T, C> T getValueAcrossTiers(final List<C> caches, final String key) {
    for (int i = CommonConstant.ZERO; i < caches.size(); i++) {
      final Object hitValue = SpringCacheTierOpsUtil.readSingleCacheValue(caches.get(i), key);
      if (Objects.isNull(hitValue)) {
        continue;
      }
      if (i > CommonConstant.ZERO) {
        SpringCacheTierOpsUtil.backfillUpperTiers(caches, key, hitValue);
      }
      return (T) hitValue;
    }
    return null;
  }

  /**
   * Executes a cacheable invocation via Spring {@code CacheManager} tiers cleanly.
   * Note: multi-tier {@code CompositeCacheManager} L1-only eviction does not broadcast invalidation
   * across sibling pods; register Redis Pub/Sub invalidation listeners for multi-pod L1 coherence.
   */
  public static Object proceedViaSpringCache(
      final org.aspectj.lang.ProceedingJoinPoint joinPoint,
      final Object springCacheMgr,
      final String cacheKeyComposite)
      throws Throwable {
    final int sepIdx = cacheKeyComposite.indexOf(CommonConstant.PIPE_SEPARATOR);
    if (sepIdx < CommonConstant.ZERO) {
      return joinPoint.proceed();
    }
    final String regionName = cacheKeyComposite.substring(CommonConstant.ZERO, sepIdx);
    final String key = cacheKeyComposite.substring(sepIdx + CommonConstant.ONE);
    final List<Object> caches = resolveRegionCaches(springCacheMgr, regionName);
    if (caches.isEmpty()) {
      return joinPoint.proceed();
    }
    final Object cachedValue = getValueAcrossTiers(caches, key);
    if (Objects.nonNull(cachedValue)) {
      return cachedValue;
    }
    final Object computed = joinPoint.proceed();
    if (Objects.nonNull(computed)) {
      SpringCacheTierOpsUtil.putValueAcrossTiers(caches, key, computed);
    }
    return computed;
  }

  /** Executes typed cache eviction without fragile pipe-delimited strings. */
  public static void evictViaSpringCache(
      final Object springCacheMgr,
      final io.github.natswarchuan.module.cache.dto.CacheEvictRequestDto request) {
    if (Objects.isNull(request)) {
      return;
    }
    final List<Object> caches = resolveRegionCaches(springCacheMgr, request.getRegionName());
    if (caches.isEmpty()) {
      return;
    }
    if (request.isAllEntries()) {
      SpringCacheTierOpsUtil.evictPrefixOrClearTiers(
          caches, toNullableString(request.getEntityPrefix()));
      return;
    }
    if (Objects.nonNull(request.getKey())) {
      if (!request.getKey().isEmpty()) {
        SpringCacheTierOpsUtil.evictKeyAcrossTiers(caches, request.getKey());
      }
    }
  }

  /**
   * Executes cache eviction against active Spring {@code CacheManager} tiers for one
   * {@code @AutoCacheEvict} pointcut invocation.
   *
   * @param springCacheMgr resolved host {@code CacheManager}
   * @param cacheSpec pipe-delimited {@code allEntries|region|entityPrefix|key} descriptor
   */
  public static void evictViaSpringCache(final Object springCacheMgr, final String cacheSpec) {
    final String[] parts = cacheSpec.split(CommonConstant.PIPE_REGEX, CommonConstant.FOUR);
    if (parts.length < CommonConstant.THREE) {
      return;
    }
    evictViaSpringCache(
        springCacheMgr,
        io.github.natswarchuan.module.cache.dto.CacheEvictRequestDto.builder()
            .allEntries(Boolean.parseBoolean(parts[CommonConstant.ZERO]))
            .regionName(parts[CommonConstant.ONE])
            .entityPrefix(parts[CommonConstant.TWO])
            .key(resolveOptionalFourthToken(parts))
            .build());
  }

  /** Resolves optional key token from 4-part composite cache spec. */
  public static String resolveOptionalFourthToken(final String[] parts) {
    if (parts.length > CommonConstant.THREE) {
      return parts[CommonConstant.THREE];
    }
    return CommonConstant.EMPTY_STRING;
  }

  /** Converts blank strings to {@code null} for prefix-vs-full-clear detection. */
  public static String toNullableString(final String value) {
    if (Objects.isNull(value)) {
      return null;
    }
    if (value.isBlank()) {
      return null;
    }
    return value;
  }
}
