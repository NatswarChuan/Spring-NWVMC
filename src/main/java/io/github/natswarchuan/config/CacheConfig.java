package io.github.natswarchuan.config;


import io.github.natswarchuan.common.constant.CommonConstant;
import com.github.benmanes.caffeine.cache.Caffeine;
import io.github.natswarchuan.common.constant.BridgeConstant;
import io.github.natswarchuan.common.constant.CacheConstant;
import io.github.natswarchuan.common.util.ReflectionMetadataCacheUtil;
import io.github.natswarchuan.core.annotation.AutoBean;
import io.github.natswarchuan.core.annotation.AutoConfigurationBean;
import java.lang.reflect.Method;
import java.util.concurrent.TimeUnit;
import lombok.extern.slf4j.Slf4j;

/**
 * High-performance L1 local cache configuration utilizing Caffeine.
 *
 * <p>Provides an in-memory caching mechanism for entity metadata and hot records
 * to optimize read operations and reduce database round-trips with zero compile-time Spring imports.
 *
 * @author NatswarChuan
 * @version 0.0.1
 * @since 2026-11-02
 */
@Slf4j
@AutoConfigurationBean
public class CacheConfig {

  /**
   * Initializes the CacheManager managing Caffeine cache regions reflectively.
   *
   * @return the configured CacheManager with hit-rate statistics and automatic TTL expiration
   */
  @AutoBean(targetTypeName = BridgeConstant.CLASS_CACHE_MANAGER)
  public Object cacheManager() {
    final Caffeine<Object, Object> caffeineBuilder = Caffeine.newBuilder()
        .initialCapacity(CacheConstant.DEFAULT_INITIAL_CAPACITY)
        .maximumSize(CacheConstant.DEFAULT_MAXIMUM_SIZE)
        .expireAfterWrite(CacheConstant.DEFAULT_EXPIRE_MINUTES, TimeUnit.MINUTES)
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
      setCaffeine.invoke(cacheManager, caffeineBuilder);
      return cacheManager;
    } catch (final Exception ex) {
      log.debug(CommonConstant.STR_REFLECTIVE_CAFFEINE_CACHE_MANAGER_IN, ex.getMessage());
      return caffeineBuilder;
    }
  }
}
