package io.github.natswarchuan.module.cache.helper;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import io.github.natswarchuan.common.constant.CacheConstant;
import io.github.natswarchuan.module.cache.util.SpringCacheRedisTtlUtil;
import io.github.natswarchuan.module.cache.util.TwoTierCacheInvalidationUtil;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.cache.Cache;
import org.springframework.cache.CacheManager;

/**
 * Unit tests verifying JSON cache invalidation encoding, pod-origin echo filtering, malformed
 * legacy pipe-message rejection, and {@code SpringCacheRedisTtlUtil} factory-based lookup.
 *
 * @author NatswarChuan
 * @version 0.1.8
 * @since 2026-12-29
 */
public class TwoTierCacheInvalidationAndTtlTest {

  @Test
  @DisplayName("JSON invalidation skips local pod echo and ignores legacy pipe payloads")
  public void testJsonInvalidationAndEchoFilter() {
    final RedisCacheInvalidationHelper helper = new RedisCacheInvalidationHelper();
    final CacheManager manager = mock(CacheManager.class);
    final Cache region = mock(Cache.class);
    when(manager.getCache("products")).thenReturn(region);

    final String ownMsg = helper.encodeKeyEviction("products", "k1", "pod-a");
    assertThat(ownMsg).contains("\"originPodId\":\"pod-a\"").contains("\"action\":\"EVICT\"");

    helper.applyInvalidationMessage(manager, ownMsg, "pod-a");
    verify(region, never()).evict("k1");

    helper.applyInvalidationMessage(manager, "products|k1", "pod-a");
    verify(region, never()).evict("k1");

    helper.applyInvalidationMessage(manager, ownMsg, "pod-b");
    verify(region).evict("k1");
  }

  @Test
  @DisplayName("SpringCacheRedisTtlUtil returns NO_EXPIRATION without factory and clears container registry")
  public void testTtlFallbackAndContainerRegistryCleanup() {
    assertThat(SpringCacheRedisTtlUtil.resolveRemainingTtlMillis(null, "products", "k1"))
        .isEqualTo(CacheConstant.REDIS_PTTL_NO_EXPIRATION);
    assertThat(SpringCacheRedisTtlUtil.resolveRemainingTtlMillis(null, null, "products", "k1"))
        .isEqualTo(CacheConstant.REDIS_PTTL_NO_EXPIRATION);
    TwoTierCacheInvalidationUtil.stopAllListenerContainers();
    assertThat(CacheConstant.ACTIVE_REDIS_PUBSUB_CONTAINERS).isEmpty();
  }
}
