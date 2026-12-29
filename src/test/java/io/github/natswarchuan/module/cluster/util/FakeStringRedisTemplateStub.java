package io.github.natswarchuan.module.cluster.util;

import io.github.natswarchuan.module.cluster.constant.ClusterConstant;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.TimeUnit;
import org.springframework.data.redis.core.script.RedisScript;

/**
 * Top-level in-memory {@code StringRedisTemplate} stub executing the 4 framework Lua scripts
 * faithfully for {@link RedisClusterSpiPackTest}.
 *
 * @author NatswarChuan
 * @version 0.1.7
 * @since 2026-12-29
 */
public final class FakeStringRedisTemplateStub {

  private final Map<String, String> values = new ConcurrentHashMap<>();
  private final Map<String, List<String>> lists = new ConcurrentHashMap<>();
  private final Map<String, Long> counters = new ConcurrentHashMap<>();
  private final Map<String, String> published = new ConcurrentHashMap<>();

  public Long execute(
      final RedisScript<Long> script, final List<String> keys, final Object... args) {
    final String lua = script.getScriptAsString();
    final String key = keys.get(0);
    if (Objects.equals(lua, ClusterConstant.LUA_SET_NX_PX)) {
      final String existing = values.putIfAbsent(key, String.valueOf(args[0]));
      if (Objects.isNull(existing)) {
        return 1L;
      }
      return 0L;
    }
    if (Objects.equals(lua, ClusterConstant.LUA_COMPARE_AND_DELETE)) {
      if (Objects.equals(values.get(key), String.valueOf(args[0]))) {
        values.remove(key);
        return 1L;
      }
      return 0L;
    }
    if (Objects.equals(lua, ClusterConstant.LUA_COMPARE_AND_SET_PX)) {
      if (Objects.equals(values.get(key), String.valueOf(args[0]))) {
        values.put(key, String.valueOf(args[1]));
        return 1L;
      }
      return 0L;
    }
    if (Objects.equals(lua, ClusterConstant.LUA_RATE_LIMIT_INCR)) {
      return counters.merge(key, 1L, Long::sum);
    }
    if (Objects.equals(lua, ClusterConstant.LUA_AUDIT_RPUSH_TRIM_EXPIRE)) {
      final List<String> entries =
          lists.computeIfAbsent(key, ignored -> new java.util.concurrent.CopyOnWriteArrayList<>());
      entries.add(String.valueOf(args[0]));
      final int maxKeep = Math.abs(Integer.parseInt(String.valueOf(args[1])));
      while (entries.size() > maxKeep) {
        entries.remove(0);
      }
      return 1L;
    }
    return 0L;
  }

  public FakeRedisValueOpsStub opsForValue() {
    return new FakeRedisValueOpsStub(values);
  }

  public FakeRedisListOpsStub opsForList() {
    return new FakeRedisListOpsStub(lists);
  }

  public Boolean delete(final Object key) {
    final String k = String.valueOf(key);
    counters.remove(k);
    return Objects.nonNull(values.remove(k));
  }

  public Boolean hasKey(final Object key) {
    return values.containsKey(String.valueOf(key));
  }

  public Boolean expire(final Object key, final long timeout, final TimeUnit unit) {
    return Boolean.TRUE;
  }

  public void convertAndSend(final String channel, final Object message) {
    published.put(channel, String.valueOf(message));
  }

  public Map<String, String> getPublished() {
    return published;
  }
}
