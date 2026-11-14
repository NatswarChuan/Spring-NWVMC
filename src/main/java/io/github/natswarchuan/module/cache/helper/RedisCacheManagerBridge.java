package io.github.natswarchuan.module.cache.helper;

import io.github.natswarchuan.common.constant.BridgeConstant;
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
      final Class<?> configClass = Class.forName(BridgeConstant.CLASS_REDIS_CACHE_CONFIGURATION);
      final Method defaultMethod = configClass.getMethod("defaultCacheConfig");
      Object config = defaultMethod.invoke(null);

      final Method ttlMethod = configClass.getMethod("entryTtl", Duration.class);
      config = ttlMethod.invoke(config, Duration.ofSeconds(properties.getTimeToLiveSeconds()));

      final Method prefixMethod = configClass.getMethod("prefixCacheNameWith", String.class);
      config = prefixMethod.invoke(config, properties.getKeyPrefix());

      if (!properties.isCacheNullValues()) {
        final Method disableNullMethod = configClass.getMethod("disableCachingNullValues");
        config = disableNullMethod.invoke(config);
      }

      final Class<?> managerClass = Class.forName(BridgeConstant.CLASS_REDIS_CACHE_MANAGER);
      final Class<?> factoryClass = Class.forName(BridgeConstant.CLASS_REDIS_CONNECTION_FACTORY);
      final Method builderMethod = managerClass.getMethod("builder", factoryClass);
      final Object builder = builderMethod.invoke(null, connectionFactory);

      final Method cacheDefaultsMethod = builder.getClass().getMethod("cacheDefaults", configClass);
      cacheDefaultsMethod.invoke(builder, config);

      final Method buildMethod = builder.getClass().getMethod("build");
      return buildMethod.invoke(builder);
    } catch (final Exception ex) {
      log.warn("Unable to build RedisCacheManager reflectively: {}", ex.getMessage());
      return null;
    }
  }
}
