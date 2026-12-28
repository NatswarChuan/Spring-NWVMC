package io.github.natswarchuan.module.aop.aspect;

import com.github.benmanes.caffeine.cache.Cache;
import com.github.benmanes.caffeine.cache.Caffeine;
import io.github.natswarchuan.common.constant.AspectOrderConstant;
import io.github.natswarchuan.common.constant.CacheConstant;
import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.common.constant.LogConstant;
import io.github.natswarchuan.common.util.ChildCollectionSyncUtil;
import io.github.natswarchuan.common.util.SpelExpressionEvaluationUtil;
import io.github.natswarchuan.core.annotation.AutoCacheEvict;
import io.github.natswarchuan.core.annotation.AutoCacheable;
import io.github.natswarchuan.core.annotation.AutoComponent;
import io.github.natswarchuan.core.bridge.RuntimeContext;
import io.github.natswarchuan.module.cache.bridge.SpringCacheManagerBridge;
import io.github.natswarchuan.module.cache.util.SpringCacheTierOpsUtil;
import java.lang.reflect.Method;
import java.util.Arrays;
import java.util.Objects;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;
import java.util.concurrent.TimeUnit;
import lombok.extern.slf4j.Slf4j;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.aspectj.lang.reflect.MethodSignature;
import jakarta.annotation.Priority;

/**
 * Runtime AOP aspect activating declarative {@link AutoCacheable} and {@link AutoCacheEvict}
 * semantics with entity-scoped cache isolation to prevent cross-entity cache stampedes.
 *
 * @author NatswarChuan
 * @version 0.0.3
 * @since 2026-11-20
 */
@Slf4j
@Aspect
@AutoComponent
@Priority(AspectOrderConstant.ORDER_AUTO_CACHE)
public class AutoCacheAspect {

  private final RuntimeContext frameworkContext;
  private final ConcurrentMap<String, Cache<String, Object>> cacheRegions =
      new ConcurrentHashMap<>();

  /** Standalone constructor falling back to local bounded Caffeine regions. */
  public AutoCacheAspect() {
    this(null);
  }

  /** Spring runtime constructor wiring configured {@code CacheManager} and Two-Tier caches. */
  public AutoCacheAspect(final RuntimeContext frameworkContext) {
    this.frameworkContext = frameworkContext;
  }

  @Around("@annotation(autoCacheable)")
  public Object applyAutoCacheable(
      final ProceedingJoinPoint joinPoint, final AutoCacheable autoCacheable) throws Throwable {
    final String regionName = resolvePrimaryRegionName(autoCacheable.value());
    final String rawKey = evaluateKey(joinPoint, autoCacheable.key(), null);
    if (rawKey.isEmpty()) {
      log.warn(
          LogConstant.LOG_UNEXPECTED_EXCEPTION,
          CommonConstant.OP_CACHE_ASPECT + CommonConstant.COLON_SEPARATOR + autoCacheable.key());
      return joinPoint.proceed();
    }
    final String key = SpringCacheTierOpsUtil.namespaceKeyWithTenant(rawKey);
    log.debug(LogConstant.START_METHOD_WITH_PARAM, CommonConstant.OP_CACHE_ASPECT, key);
    final Object springCacheMgr = SpringCacheManagerBridge.resolveCacheManager(frameworkContext);
    if (Objects.nonNull(springCacheMgr)) {
      return SpringCacheManagerBridge.proceedViaSpringCache(
          joinPoint, springCacheMgr, regionName + CommonConstant.PIPE_SEPARATOR + key);
    }
    final Cache<String, Object> region = resolveOrCreateRegion(regionName);
    final Object cachedValue = region.getIfPresent(key);
    if (Objects.nonNull(cachedValue)) {
      log.debug(LogConstant.FINISH_METHOD_WITH_RESULT, CommonConstant.OP_CACHE_ASPECT, key);
      return cachedValue;
    }
    final Object computed = joinPoint.proceed();
    if (Objects.nonNull(computed)) {
      region.put(key, computed);
    }
    log.debug(LogConstant.FINISH_METHOD, CommonConstant.OP_CACHE_ASPECT);
    return computed;
  }

  @Around("@annotation(autoCacheEvict)")
  public Object applyAutoCacheEvict(
      final ProceedingJoinPoint joinPoint, final AutoCacheEvict autoCacheEvict) throws Throwable {
    final Object result = joinPoint.proceed();
    final String regionName = resolvePrimaryRegionName(autoCacheEvict.value());
    final Object springCacheMgr = SpringCacheManagerBridge.resolveCacheManager(frameworkContext);
    if (Objects.nonNull(springCacheMgr)) {
      final String entityPrefix =
          Objects.toString(
              resolveEntityPrefixFromArgs(joinPoint.getArgs()), CommonConstant.EMPTY_STRING);
      final String key = SpringCacheTierOpsUtil.namespaceKeyWithTenant(
        evaluateKey(joinPoint, autoCacheEvict.key(), result));
      SpringCacheManagerBridge.evictViaSpringCache(
          springCacheMgr,
          io.github.natswarchuan.module.cache.dto.CacheEvictRequestDto.builder()
              .allEntries(autoCacheEvict.allEntries())
              .regionName(regionName)
              .entityPrefix(entityPrefix)
              .key(key)
              .build());
      return result;
    }
    final Cache<String, Object> region = resolveOrCreateRegion(regionName);
    if (autoCacheEvict.allEntries()) {
      evictEntityScopedOrRegion(region, joinPoint.getArgs());
      return result;
    }
    final String key = SpringCacheTierOpsUtil.namespaceKeyWithTenant(
        evaluateKey(joinPoint, autoCacheEvict.key(), result));
    if (!key.isEmpty()) {
      region.invalidate(key);
    }
    return result;
  }

  /** Delegates tenant-scoping of evaluated cache keys to {@link SpringCacheTierOpsUtil}. */
  public String namespaceKeyWithTenant(final String rawKey) {
    return SpringCacheTierOpsUtil.namespaceKeyWithTenant(rawKey);
  }

  /** Resolves tenant-scoped FQCN entity prefix from leading proxy/service invocation arguments. */
  public String resolveEntityPrefixFromArgs(final Object[] args) {
    if (Objects.isNull(args)) {
      return null;
    }
    if (args.length == CommonConstant.ZERO) {
      return null;
    }
    if (args[CommonConstant.ZERO] instanceof Class<?> entityClass) {
      return SpringCacheTierOpsUtil.namespaceKeyWithTenant(
          entityClass.getName() + CommonConstant.COLON_SEPARATOR);
    }
    return null;
  }

  /** Resolves the target cache region name from annotation metadata with safe fallback. */
  public String resolvePrimaryRegionName(final String[] values) {
    if (Objects.isNull(values)) {
      return CacheConstant.CACHE_ENTITY_BY_ID;
    }
    if (values.length == CommonConstant.ZERO) {
      return CacheConstant.CACHE_ENTITY_BY_ID;
    }
    return values[CommonConstant.ZERO];
  }

  /** Resolves or creates a bounded L1 Caffeine cache region. */
  public Cache<String, Object> resolveOrCreateRegion(final String regionName) {
    return cacheRegions.computeIfAbsent(
        regionName,
        key ->
            Caffeine.newBuilder()
                .maximumSize(CacheConstant.DEFAULT_MAXIMUM_SIZE)
                .expireAfterWrite(CacheConstant.DEFAULT_EXPIRE_MINUTES, TimeUnit.MINUTES)
                .build());
  }

  /** Invalidates only keys scoped to the target entity class when {@code args[0]} is a Class. */
  public void evictEntityScopedOrRegion(
      final Cache<String, Object> region, final Object[] args) {
    if (Objects.isNull(args)) {
      region.invalidateAll();
      return;
    }
    if (args.length == CommonConstant.ZERO) {
      region.invalidateAll();
      return;
    }
    if (args[CommonConstant.ZERO] instanceof Class<?> entityClass) {
      final String entityPrefix = SpringCacheTierOpsUtil.namespaceKeyWithTenant(
          entityClass.getName() + CommonConstant.COLON_SEPARATOR);
      region.asMap().keySet().removeIf(entryKey -> entryKey.startsWith(entityPrefix));
      return;
    }
    region.invalidateAll();
  }

  /** Evaluates cache keys deterministically for entity contracts or via guarded SpEL fallback. */
  public String evaluateKey(
      final ProceedingJoinPoint joinPoint, final String keyExpression, final Object result) {
    if (Objects.isNull(keyExpression)) {
      return CommonConstant.EMPTY_STRING;
    }
    final Object[] baseArgs = joinPoint.getArgs();
    final String knownKey = resolveKnownEntityCacheKey(keyExpression, baseArgs, result);
    if (Objects.nonNull(knownKey)) {
      return knownKey;
    }
    if (!keyExpression.contains(CommonConstant.HASH_SYMBOL)) {
      return keyExpression;
    }
    final MethodSignature signature = (MethodSignature) joinPoint.getSignature();
    final Method method = signature.getMethod();
    final String[] paramNames = SpelExpressionEvaluationUtil.resolveParameterNames(method);
    final String[] extendedNames = Arrays.copyOf(paramNames, paramNames.length + CommonConstant.ONE);
    extendedNames[paramNames.length] = CommonConstant.PARAM_RESULT;
    final Object[] extendedArgs = Arrays.copyOf(baseArgs, baseArgs.length + CommonConstant.ONE);
    extendedArgs[baseArgs.length] = result;
    final String evaluated =
        SpelExpressionEvaluationUtil.evaluateSpelExpression(keyExpression, extendedNames, extendedArgs);
    return sanitizeResolvedSpelKey(evaluated, keyExpression);
  }

  /** Resolves deterministic entity-scoped cache keys without restricted {@code Class} SpEL reflection. */
  public String resolveKnownEntityCacheKey(
      final String keyExpression, final Object[] args, final Object result) {
    if (Objects.isNull(args)) {
      return null;
    }
    if (args.length == CommonConstant.ZERO) {
      return null;
    }
    if (!(args[CommonConstant.ZERO] instanceof Class<?> entityClass)) {
      return null;
    }
    if (Objects.equals(keyExpression, CacheConstant.SPEL_KEY_ENTITY_NAME)) {
      return entityClass.getName();
    }
    if (Objects.equals(keyExpression, CacheConstant.SPEL_KEY_ENTITY_UPSERT)) {
      return buildUpsertEntityCacheKey(entityClass, args, result);
    }
    if (Objects.equals(keyExpression, CacheConstant.SPEL_KEY_ENTITY_BY_ID)) {
      return buildSecondArgEntityCacheKey(entityClass, args);
    }
    if (Objects.equals(keyExpression, CacheConstant.SPEL_KEY_ENTITY_SOURCE_ID)) {
      return buildSecondArgEntityCacheKey(entityClass, args);
    }
    return null;
  }

  /** Builds {@code FQCN:arg1} key when a non-null second identifier argument exists. */
  public String buildSecondArgEntityCacheKey(final Class<?> entityClass, final Object[] args) {
    if (args.length <= CommonConstant.ONE) {
      return CommonConstant.EMPTY_STRING;
    }
    if (Objects.isNull(args[CommonConstant.ONE])) {
      return CommonConstant.EMPTY_STRING;
    }
    return entityClass.getName() + CommonConstant.COLON_SEPARATOR + args[CommonConstant.ONE];
  }

  /** Builds {@code FQCN:entityId} key from result or payload for create/upsert mutations. */
  public String buildUpsertEntityCacheKey(
      final Class<?> entityClass, final Object[] args, final Object result) {
    final UUID targetId = resolveUpsertTargetId(args, result);
    if (Objects.isNull(targetId)) {
      return CommonConstant.EMPTY_STRING;
    }
    return entityClass.getName() + CommonConstant.COLON_SEPARATOR + targetId;
  }

  /** Extracts identifier from mutation result or second payload argument cleanly. */
  public UUID resolveUpsertTargetId(final Object[] args, final Object result) {
    final UUID fromResult = ChildCollectionSyncUtil.extractEntityId(result);
    if (Objects.nonNull(fromResult)) {
      return fromResult;
    }
    if (args.length <= CommonConstant.ONE) {
      return null;
    }
    return ChildCollectionSyncUtil.extractEntityId(args[CommonConstant.ONE]);
  }

  /** Prevents raw unresolved SpEL templates containing {@code #} from becoming cache keys. */
  public String sanitizeResolvedSpelKey(final String evaluated, final String rawExpression) {
    if (Objects.isNull(evaluated)) {
      return CommonConstant.EMPTY_STRING;
    }
    if (Objects.equals(evaluated, rawExpression)) {
      return CommonConstant.EMPTY_STRING;
    }
    if (evaluated.contains(CommonConstant.HASH_SYMBOL)) {
      return CommonConstant.EMPTY_STRING;
    }
    return evaluated;
  }
}
