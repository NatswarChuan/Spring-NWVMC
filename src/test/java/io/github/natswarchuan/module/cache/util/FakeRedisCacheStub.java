package io.github.natswarchuan.module.cache.util;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.cache.support.SimpleValueWrapper;

/**
 * Top-level fake Spring {@code Cache} stub holding an in-memory map and optional native Redis TTL
 * probe for {@link TwoTierCacheProxyAndTtlTest}.
 *
 * @author NatswarChuan
 * @version 0.1.7
 * @since 2026-12-29
 */
public final class FakeRedisCacheStub {

  private final Map<String, Object> entries = new ConcurrentHashMap<>();
  private final FakeRedisNativeCacheStub nativeStub;

  public FakeRedisCacheStub(final FakeRedisNativeCacheStub nativeStub) {
    this.nativeStub = nativeStub;
  }

  public Object getNativeCache() {
    if (java.util.Objects.nonNull(nativeStub)) {
      return nativeStub;
    }
    return entries;
  }

  public Object get(final Object key) {
    final Object val = entries.get(String.valueOf(key));
    if (java.util.Objects.isNull(val)) {
      return null;
    }
    return new SimpleValueWrapper(val);
  }

  public void put(final Object key, final Object value) {
    entries.put(String.valueOf(key), value);
  }

  public void evict(final Object key) {
    entries.remove(String.valueOf(key));
  }

  public void clear() {
    entries.clear();
  }

  public Map<String, Object> getEntries() {
    return entries;
  }
}
