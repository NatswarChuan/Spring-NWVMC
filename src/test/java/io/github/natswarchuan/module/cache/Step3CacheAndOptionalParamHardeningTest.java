package io.github.natswarchuan.module.cache;

import static org.assertj.core.api.Assertions.assertThat;

import io.github.natswarchuan.common.constant.CacheConstant;
import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.config.CacheConfig;
import io.github.natswarchuan.config.properties.CacheEngineProperties;
import io.github.natswarchuan.config.properties.CaffeineProperties;
import io.github.natswarchuan.core.annotation.AutoParam;
import io.github.natswarchuan.module.cache.helper.CacheEngineFactoryHelper;
import io.github.natswarchuan.module.storage.controller.FileStorageController;
import io.github.natswarchuan.module.timetravel.controller.TimeTravelDynamicApiController;
import java.lang.reflect.Method;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.cache.CacheManager;

/**
 * Verifies dynamic custom region provisioning in cache managers and optional {@link AutoParam}
 * declarations on built-in time-travel and file-storage controllers.
 *
 * @author NatswarChuan
 * @version 0.1.2
 * @since 2026-12-08
 */
@DisplayName("Step 3 Dynamic Cache Regions and Optional AutoParam Hardening")
public class Step3CacheAndOptionalParamHardeningTest {

  @Test
  @DisplayName("Caffeine, Simple, and Fallback CacheManagers resolve custom @AutoCacheable regions dynamically")
  public void cacheManagers_ResolveCustomRegionsDynamically() {
    final CacheEngineFactoryHelper factoryHelper = new CacheEngineFactoryHelper();
    final Object caffeineRaw = factoryHelper.createCaffeineCacheManager(new CaffeineProperties());
    assertThat(caffeineRaw).isInstanceOf(CacheManager.class);
    final CacheManager caffeineManager = (CacheManager) caffeineRaw;
    assertThat(caffeineManager.getCache("novaCategorySalesAnalytics")).isNotNull();
    assertThat(caffeineManager.getCache(CacheConstant.CACHE_ENTITY_BY_ID)).isNotNull();

    final Object simpleRaw = factoryHelper.createSimpleCacheManager();
    assertThat(simpleRaw).isInstanceOf(CacheManager.class);
    final CacheManager simpleManager = (CacheManager) simpleRaw;
    assertThat(simpleManager.getCache("novaCategorySalesAnalytics")).isNotNull();
    assertThat(simpleManager.getCache(CacheConstant.CACHE_ENTITY_BY_ID)).isNotNull();

    final Object fallbackRaw = new CacheConfig().createFallbackCaffeineBuilder(new CacheEngineProperties());
    assertThat(fallbackRaw).isInstanceOf(CacheManager.class);
    final CacheManager fallbackManager = (CacheManager) fallbackRaw;
    assertThat(fallbackManager.getCache("novaCategorySalesAnalytics")).isNotNull();
    assertThat(fallbackManager.getCache(CacheConstant.CACHE_ENTITY_BY_ID)).isNotNull();
  }

  @Test
  @DisplayName("Optional timestamp and folder @AutoParam attributes default to required = false")
  public void optionalControllerAutoParams_DeclareRequiredFalse() throws Exception {
    final Method snapshotMethod =
        TimeTravelDynamicApiController.class.getMethod(
            "getHistoricalSnapshot", String.class, UUID.class, String.class);
    final AutoParam timestampParam =
        snapshotMethod.getParameters()[CommonConstant.TWO].getAnnotation(AutoParam.class);
    assertThat(timestampParam).isNotNull();
    assertThat(timestampParam.required()).isFalse();

    final Method uploadMethod =
        FileStorageController.class.getMethod("uploadFile", Object.class, String.class);
    final AutoParam folderParam =
        uploadMethod.getParameters()[CommonConstant.ONE].getAnnotation(AutoParam.class);
    assertThat(folderParam).isNotNull();
    assertThat(folderParam.required()).isFalse();
  }
}
