package io.github.natswarchuan.module.cluster.util;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;

/**
 * Top-level fake {@code ListOperations} stub for {@link RedisClusterSpiPackTest}.
 *
 * @author NatswarChuan
 * @version 0.1.7
 * @since 2026-12-29
 */
public final class FakeRedisListOpsStub {

  private final Map<String, List<String>> lists;

  public FakeRedisListOpsStub(final Map<String, List<String>> lists) {
    this.lists = lists;
  }

  public Long rightPush(final Object key, final Object value) {
    final List<String> list =
        lists.computeIfAbsent(String.valueOf(key), k -> new ArrayList<>());
    list.add(String.valueOf(value));
    return (long) list.size();
  }

  public void trim(final Object key, final long start, final long end) {
    final List<String> list = lists.get(String.valueOf(key));
    if (java.util.Objects.isNull(list)) {
      return;
    }
    final int size = list.size();
    final int from = Math.max(0, size + (int) start);
    if (from > 0) {
      lists.put(String.valueOf(key), new ArrayList<>(list.subList(from, size)));
    }
  }

  public List<String> range(final Object key, final long start, final long end) {
    return lists.getOrDefault(String.valueOf(key), Collections.emptyList());
  }
}
