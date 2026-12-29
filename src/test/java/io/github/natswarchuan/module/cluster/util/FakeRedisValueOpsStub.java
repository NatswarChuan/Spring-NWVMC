package io.github.natswarchuan.module.cluster.util;

import java.util.Map;

/**
 * Top-level fake {@code ValueOperations} stub for {@link RedisClusterSpiPackTest}.
 *
 * @author NatswarChuan
 * @version 0.1.7
 * @since 2026-12-29
 */
public final class FakeRedisValueOpsStub {

  private final Map<String, String> values;

  public FakeRedisValueOpsStub(final Map<String, String> values) {
    this.values = values;
  }

  public String get(final Object key) {
    return values.get(String.valueOf(key));
  }
}
