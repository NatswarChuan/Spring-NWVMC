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
    throw new UnsupportedOperationException(CommonConstant.MSG_UTILITY_CLASS);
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
      final Object baseConfig = configureRedisCacheConfig(configClass, properties);
      final Object jsonConfig = applyJsonValueSerializerIfAvailable(configClass, baseConfig);
      return buildCacheManagerFromConfig(configClass, jsonConfig, connectionFactory);
    } catch (final Exception ex) {
      log.warn(CommonConstant.STR_UNABLE_TO_BUILD_REDIS_CACHE_MANAGER, ex.getMessage(), ex);
      return null;
    }
  }

  /** Creates and configures a {@code RedisCacheConfiguration} with TTL, prefix, and null policy. */
  public static Object configureRedisCacheConfig(
      final Class<?> configClass, final RedisCacheProperties properties) throws Exception {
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
    return config;
  }

  /** Instantiates a {@code RedisCacheManager} from the given cache configuration and factory. */
  public static Object buildCacheManagerFromConfig(
      final Class<?> configClass, final Object config, final Object connectionFactory)
      throws Exception {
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
  }

  /**
   * Configures Jackson JSON Redis value serialization reflectively when Spring Data Redis
   * serializer classes are available on the classpath, avoiding unsafe JDK serialization defaults.
   *
   * @param configClass {@code RedisCacheConfiguration} class
   * @param baseConfig current configuration instance
   * @return updated configuration instance (or {@code baseConfig} on fallback)
   */
  public static Object applyJsonValueSerializerIfAvailable(
      final Class<?> configClass, final Object baseConfig) {
    try {
      final Class<?> jsonSerializerClass = ReflectionMetadataCacheUtil.resolveClass(
          BridgeConstant.CLASS_GENERIC_JACKSON2_JSON_REDIS_SERIALIZER);
      final Class<?> pairClass =
          ReflectionMetadataCacheUtil.resolveClass(BridgeConstant.CLASS_REDIS_SERIALIZATION_PAIR);
      final Class<?> redisSerializerClass =
          ReflectionMetadataCacheUtil.resolveClass(BridgeConstant.CLASS_REDIS_SERIALIZER);
      if (Objects.isNull(jsonSerializerClass)) {
        return baseConfig;
      }
      if (Objects.isNull(pairClass)) {
        return baseConfig;
      }
      final Object serializer =
          ReflectionMetadataCacheUtil.resolveConstructor(jsonSerializerClass).newInstance();
      final Method fromSerializer = ReflectionMetadataCacheUtil.resolveMethod(
          pairClass, BridgeConstant.STR_FROM_SERIALIZER, redisSerializerClass);
      final Object serializationPair = fromSerializer.invoke(null, serializer);
      final Method serializeValuesWith = ReflectionMetadataCacheUtil.resolveMethod(
          configClass, BridgeConstant.STR_SERIALIZE_VALUES_WITH, pairClass);
      return serializeValuesWith.invoke(baseConfig, serializationPair);
    } catch (final Exception ex) {
      log.debug(CommonConstant.STR_UNABLE_TO_BUILD_REDIS_CACHE_MANAGER, ex.getMessage(), ex);
      return baseConfig;
    }
  }
}
