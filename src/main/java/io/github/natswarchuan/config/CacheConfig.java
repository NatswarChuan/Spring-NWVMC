package io.github.natswarchuan.config;

import com.github.benmanes.caffeine.cache.Caffeine;
import io.github.natswarchuan.common.constant.BridgeConstant;
import io.github.natswarchuan.common.constant.CacheConstant;
import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.common.constant.LogConstant;
import io.github.natswarchuan.common.util.ReflectionMetadataCacheUtil;
import io.github.natswarchuan.config.properties.CacheEngineProperties;
import io.github.natswarchuan.config.properties.ControllerToApiProperties;
import io.github.natswarchuan.core.annotation.AutoBean;
import io.github.natswarchuan.core.annotation.AutoConfigurationBean;
import io.github.natswarchuan.core.bridge.RuntimeContext;
import io.github.natswarchuan.module.cache.helper.CacheEngineFactoryHelper;
import java.lang.reflect.Method;
import java.util.Objects;
import java.util.concurrent.TimeUnit;
import lombok.extern.slf4j.Slf4j;

/**
 * Global cache configuration delegating CacheManager construction to {@link CacheEngineFactoryHelper}
 * driven by {@link ControllerToApiProperties#getCache()} settings.
 *
 * <p>Supports CAFFEINE (default), REDIS, TWO_TIER composite, SIMPLE, and NONE cache engines with
 * zero compile-time Spring imports.
 *
 * @author NatswarChuan
 * @version 0.0.3
 * @since 2026-11-02
 */
@Slf4j
@AutoConfigurationBean
public class CacheConfig {

  /**
   * Initializes the CacheManager driven by declarative {@code app.framework.cache} settings.
   *
   * @param properties bound framework configuration properties
   * @param cacheEngineFactoryHelper multi-engine cache factory helper
   * @param runtimeContext pure Java runtime context used for optional Redis lookup
   * @return configured CacheManager instance or Caffeine builder fallback
   */
  @AutoBean(targetTypeName = BridgeConstant.CLASS_CACHE_MANAGER)
  public Object cacheManager(
      final ControllerToApiProperties properties,
      final CacheEngineFactoryHelper cacheEngineFactoryHelper,
      final RuntimeContext runtimeContext) {
    log.debug(LogConstant.START_METHOD, CommonConstant.OP_CACHE_CONFIG);
    final CacheEngineProperties cacheProps = resolveCacheProperties(properties);
    final Object redisConnectionFactory = resolveOptionalRedisConnectionFactory(runtimeContext);
    final Object resolved =
        cacheEngineFactoryHelper.resolveCacheManager(cacheProps, redisConnectionFactory);
    if (Objects.nonNull(resolved)) {
      log.debug(LogConstant.FINISH_METHOD, CommonConstant.OP_CACHE_CONFIG);
      return resolved;
    }
    log.debug(LogConstant.FINISH_METHOD, CommonConstant.OP_CACHE_CONFIG);
    return createFallbackCaffeineBuilder(cacheProps);
  }

  /**
   * Resolves effective {@link CacheEngineProperties} with safe default initialization.
   *
   * @param properties framework root properties (may be {@code null})
   * @return non-null cache engine properties
   */
  public CacheEngineProperties resolveCacheProperties(final ControllerToApiProperties properties) {
    if (Objects.isNull(properties)) {
      return new CacheEngineProperties();
    }
    if (Objects.isNull(properties.getCache())) {
      return new CacheEngineProperties();
    }
    return properties.getCache();
  }

  /**
   * Looks up an optional host {@code RedisConnectionFactory} bean when available on the classpath.
   *
   * @param runtimeContext framework runtime context (may be {@code null})
   * @return optional RedisConnectionFactory bean, or {@code null} when unconfigured
   */
  public Object resolveOptionalRedisConnectionFactory(final RuntimeContext runtimeContext) {
    if (Objects.isNull(runtimeContext)) {
      return null;
    }
    final Class<?> redisFactoryClass =
        ReflectionMetadataCacheUtil.resolveClass(BridgeConstant.CLASS_REDIS_CONNECTION_FACTORY);
    if (Objects.isNull(redisFactoryClass)) {
      return null;
    }
    try {
      return runtimeContext.getBean(redisFactoryClass);
    } catch (final Exception ex) {
      log.debug(CommonConstant.STR_REFLECTIVE_CAFFEINE_CACHE_MANAGER_IN, ex.getMessage(), ex);
      return null;
    }
  }

  /**
   * Builds a standalone Caffeine builder fallback when host Spring Cache classes are absent.
   *
   * @param cacheProps cache engine properties
   * @return configured Caffeine builder instance
   */
  public Object createFallbackCaffeineBuilder(final CacheEngineProperties cacheProps) {
    final long maxSize = cacheProps.getCaffeine().getMaximumSize();
    final int initCap = cacheProps.getCaffeine().getInitialCapacity();
    final long expireMins = cacheProps.getCaffeine().getExpireAfterWriteMinutes();
    final Caffeine<Object, Object> builder =
        Caffeine.newBuilder()
            .initialCapacity(initCap)
            .maximumSize(maxSize)
            .expireAfterWrite(expireMins, TimeUnit.MINUTES)
            .recordStats();
    try {
      final Class<?> managerClass =
          ReflectionMetadataCacheUtil.resolveClass(BridgeConstant.CLASS_CAFFEINE_CACHE_MANAGER);
      final Object cacheManager =
          ReflectionMetadataCacheUtil.resolveConstructor(managerClass, String[].class)
              .newInstance(
                  (Object)
                      new String[] {
                        CacheConstant.CACHE_ENTITY_METADATA, CacheConstant.CACHE_ENTITY_BY_ID
                      });
      final Method setCaffeine =
          ReflectionMetadataCacheUtil.resolveMethod(
              managerClass, CommonConstant.STR_SET_CAFFEINE, Caffeine.class);
      setCaffeine.invoke(cacheManager, builder);
      return cacheManager;
    } catch (final Exception ex) {
      log.debug(CommonConstant.STR_REFLECTIVE_CAFFEINE_CACHE_MANAGER_IN, ex.getMessage(), ex);
      return builder;
    }
  }
}
