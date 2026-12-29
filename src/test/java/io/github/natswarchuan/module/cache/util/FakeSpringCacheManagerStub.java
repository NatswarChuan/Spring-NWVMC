package io.github.natswarchuan.module.cache.util;

import java.util.Collection;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Top-level fake Spring {@code CacheManager} stub for {@link TwoTierCacheProxyAndTtlTest}.
 *
 * @author NatswarChuan
 * @version 0.1.7
 * @since 2026-12-29
 */
public final class FakeSpringCacheManagerStub {

  private final Map<String, FakeRedisCacheStub> regions = new ConcurrentHashMap<>();

  public void register(final String name, final FakeRedisCacheStub cache) {
    regions.put(name, cache);
  }

  public Object getCache(final String name) {
    return regions.get(name);
  }

  public Collection<String> getCacheNames() {
    return regions.keySet();
  }
}
