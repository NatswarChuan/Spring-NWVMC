package io.github.natswarchuan.module.cache.bridge;


import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.common.constant.BridgeConstant;
import io.github.natswarchuan.common.util.ReflectionMetadataCacheUtil;
import io.github.natswarchuan.config.properties.RedisCacheProperties;
import java.lang.reflect.Method;
import java.time.Duration;
import java.util.Objects;
import lombok.extern.slf4j.Slf4j;

/**
 * Enterprise decoupled reflection bridge creating Spring Data Redis CacheManager instances.
 *
 * <p>Prevents {@link NoClassDefFoundError} when host projects do not include Redis dependencies on the classpath.
 *
 * @author NatswarChuan
 * @version 0.0.1
 * @since 2026-11-08
 */
@Slf4j
public final class RedisCacheManagerBridge {

  private RedisCacheManagerBridge() {
    // Utility bridge class - prevent instantiation
  }

  /**
   * Constructs a RedisCacheManager reflectively using the supplied Redis connection factory.
   *
   * @param properties Redis cache configuration properties
   * @param connectionFactory host Redis connection factory instance
   * @return configured CacheManager instance or null if Redis classes are missing
   */
  public static Object build(final RedisCacheProperties properties, final Object connectionFactory) {
    if (Objects.isNull(connectionFactory)) {
      return null;
    }
    if (Objects.isNull(properties)) {
      return null;
    }
    try {
      final Class<?> configClass =
          ReflectionMetadataCacheUtil.resolveClass(BridgeConstant.CLASS_REDIS_CACHE_CONFIGURATION);
      final Method defaultMethod =
          ReflectionMetadataCacheUtil.resolveMethod(configClass, CommonConstant.STR_DEFAULT_CACHE_CONFIG);
      Object config = defaultMethod.invoke(null);

      final Method ttlMethod = ReflectionMetadataCacheUtil.resolveMethod(
          configClass, CommonConstant.STR_ENTRY_TTL, Duration.class);
      config = ttlMethod.invoke(config, Duration.ofSeconds(properties.getTimeToLiveSeconds()));

      final Method prefixMethod = ReflectionMetadataCacheUtil.resolveMethod(
          configClass, CommonConstant.STR_PREFIX_CACHE_NAME_WITH, String.class);
      config = prefixMethod.invoke(config, properties.getKeyPrefix());

      if (!properties.isCacheNullValues()) {
        final Method disableNullMethod = ReflectionMetadataCacheUtil.resolveMethod(
            configClass, CommonConstant.STR_DISABLE_CACHING_NULL_VALUES);
        config = disableNullMethod.invoke(config);
      }

      final Class<?> managerClass =
          ReflectionMetadataCacheUtil.resolveClass(BridgeConstant.CLASS_REDIS_CACHE_MANAGER);
      final Class<?> factoryClass =
          ReflectionMetadataCacheUtil.resolveClass(BridgeConstant.CLASS_REDIS_CONNECTION_FACTORY);
      final Method builderMethod = ReflectionMetadataCacheUtil.resolveMethod(
          managerClass, CommonConstant.STR_BUILDER, factoryClass);
      final Object builder = builderMethod.invoke(null, connectionFactory);

      final Method cacheDefaultsMethod = ReflectionMetadataCacheUtil.resolveMethod(
          builder.getClass(), CommonConstant.STR_CACHE_DEFAULTS, configClass);
      cacheDefaultsMethod.invoke(builder, config);

      final Method buildMethod =
          ReflectionMetadataCacheUtil.resolveMethod(builder.getClass(), CommonConstant.STR_BUILD);
      return buildMethod.invoke(builder);
    } catch (final Exception ex) {
      log.warn(CommonConstant.STR_UNABLE_TO_BUILD_REDIS_CACHE_MANAGER, ex.getMessage(), ex);
      return null;
    }
  }
}
