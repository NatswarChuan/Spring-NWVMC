package io.github.natswarchuan.module.cache.util;

import static org.assertj.core.api.Assertions.assertThat;

import io.github.natswarchuan.module.cache.helper.RedisCacheInvalidationHelper;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.cache.Cache;
import org.springframework.cache.CacheManager;

/**
 * Unit tests verifying {@link TwoTierCacheProxyUtil}, {@link SpringCacheRedisTtlUtil}, and {@link
 * RedisCacheInvalidationHelper} across L1/L2 TTL-aware backfill, full {@link Cache} contract, and
 * cross-pod Pub/Sub invalidation encoding/application.
 *
 * @author NatswarChuan
 * @version 0.1.7
 * @since 2026-12-29
 */
public class TwoTierCacheProxyAndTtlTest {

  @Test
  @DisplayName("Two-tier Cache proxy enforces L2 TTL backfill, Callable loader, and evictIfPresent")
  public void testTwoTierCacheFullContract() {
    final FakeRedisNativeCacheStub l2Native = new FakeRedisNativeCacheStub();
    final FakeRedisCacheStub l1 = new FakeRedisCacheStub(null);
    final FakeRedisCacheStub l2 = new FakeRedisCacheStub(l2Native);
    final FakeSpringCacheManagerStub l1Mgr = new FakeSpringCacheManagerStub();
    final FakeSpringCacheManagerStub l2Mgr = new FakeSpringCacheManagerStub();
    l1Mgr.register("items", l1);
    l2Mgr.register("items", l2);

    final FakeRedisConnectionFactoryStub connFactory = new FakeRedisConnectionFactoryStub();
    final CacheManager manager =
        (CacheManager) TwoTierCacheProxyUtil.createTwoTierCacheManager(l1Mgr, l2Mgr, connFactory);
    assertThat(manager.equals(manager)).isTrue();
    assertThat(manager.equals("other")).isFalse();
    assertThat(manager.getCacheNames()).contains("items");
    final Cache cache = manager.getCache("items");
    assertThat(cache).isNotNull();
    assertThat(cache.equals(cache)).isTrue();
    assertThat(cache.getName()).isEqualTo("items");
    assertThat(cache.getNativeCache()).isSameAs(l1);

    // L2 alive -> backfills into L1
    l2.put("k-alive", "val-alive");
    l2Native.putTtl("items::k-alive", 15_000L);
    assertThat(cache.get("k-alive").get()).isEqualTo("val-alive");
    assertThat(l1.getEntries()).containsEntry("k-alive", "val-alive");

    // Default inspectPttlOnBackfill=false backfills directly without extra PTTL round-trip
    l2.put("k-exp", "val-exp");
    l2Native.putTtl("items::k-exp", -2L);
    assertThat(cache.get("k-exp", String.class)).isEqualTo("val-exp");
    assertThat(l1.getEntries()).containsEntry("k-exp", "val-exp");
    assertThat(SpringCacheRedisTtlUtil.isBackfillAllowed(-2L)).isFalse();
    assertThat(SpringCacheRedisTtlUtil.isBackfillAllowed(15_000L)).isTrue();

    // Callable loader populates both tiers once
    final AtomicInteger calls = new AtomicInteger();
    final String loaded =
        cache.get(
            "k-load",
            () -> {
              calls.incrementAndGet();
              return "loaded-1";
            });
    assertThat(loaded).isEqualTo("loaded-1");
    assertThat(cache.get("k-load", String.class)).isEqualTo("loaded-1");
    assertThat(calls.get()).isEqualTo(1);

    // putIfAbsent & evictIfPresent & invalidate publish cross-pod invalidation messages
    assertThat(cache.putIfAbsent("k-load", "other").get()).isEqualTo("loaded-1");
    assertThat(cache.evictIfPresent("k-load")).isTrue();
    assertThat(cache.evictIfPresent("k-load")).isFalse();
    assertThat(cache.invalidate()).isTrue();
    assertThat(connFactory.getPublishedMessages())
        .anyMatch(msg -> msg.contains("\"action\":\"EVICT\"") && msg.contains("\"key\":\"k-load\""))
        .anyMatch(msg -> msg.contains("\"action\":\"CLEAR\"") && msg.contains("\"region\":\"items\""));
    assertThat(connFactory.getLastConnection().isClosed()).isTrue();

    // Pub/Sub invalidation helper
    l1.put("prefix:1", "v1");
    l1.put("exact", "v2");
    final RedisCacheInvalidationHelper invHelper = new RedisCacheInvalidationHelper();
    invHelper.applyInvalidationMessage(l1Mgr, invHelper.encodeKeyEviction("items", "exact"));
    assertThat(l1.getEntries()).doesNotContainKey("exact");
    invHelper.applyInvalidationMessage(l1Mgr, invHelper.encodePrefixEviction("items", "prefix:"));
    assertThat(l1.getEntries()).isEmpty();
  }
}
