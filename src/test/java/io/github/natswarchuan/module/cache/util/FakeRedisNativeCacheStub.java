package io.github.natswarchuan.module.cache.util;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Top-level fake Redis native cache stub exposing {@code getConnectionFactory()} -> {@code
 * getConnection()} -> {@code keyCommands()} -> {@code pTtl(byte[])} for TTL backfill tests.
 *
 * @author NatswarChuan
 * @version 0.1.7
 * @since 2026-12-29
 */
public final class FakeRedisNativeCacheStub implements AutoCloseable {

  private final Map<String, Long> pttlByKey = new ConcurrentHashMap<>();

  public void putTtl(final String fullKey, final long millis) {
    pttlByKey.put(fullKey, millis);
  }

  public FakeRedisNativeCacheStub getConnectionFactory() {
    return this;
  }

  public FakeRedisNativeCacheStub getConnection() {
    return this;
  }

  public FakeRedisNativeCacheStub keyCommands() {
    return this;
  }

  public Long pTtl(final byte[] rawKey) {
    final String k = new String(rawKey, java.nio.charset.StandardCharsets.UTF_8);
    return pttlByKey.getOrDefault(k, -2L);
  }

  @Override
  public void close() {
    // No-op stub close
  }
}
