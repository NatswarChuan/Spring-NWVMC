package io.github.natswarchuan.module.realtime.util;

import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.common.constant.EventConstant;
import java.util.List;
import java.util.Objects;
import java.util.concurrent.ConcurrentMap;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * Atomic concurrent channel-map registry utility for Server-Sent Events emitters.
 *
 * <p>Guarantees eviction-and-insertion atomicity and direct channel-key cleanup so multi-tenant
 * prefixes are never double-appended during timeout, error, or heartbeat pruning callbacks.
 *
 * @author NatswarChuan
 * @version 0.1.2
 * @since 2026-12-08
 */
public final class SseChannelRegistryUtil {

  private SseChannelRegistryUtil() {
    throw new UnsupportedOperationException(CommonConstant.MSG_UTILITY_CLASS);
  }

  /**
   * Atomically registers an SSE emitter under {@code channelKey}, evicting oldest excess emitters
   * within the same {@link ConcurrentMap#compute} critical section.
   *
   * @param emitterMap channel-keyed emitter registry
   * @param channelKey resolved channel key (already tenant-scoped when active)
   * @param emitter SSE emitter instance
   * @param maxPerEntity maximum emitters retained per channel
   */
  public static void addEmitterAtomically(
      final ConcurrentMap<String, CopyOnWriteArrayList<Object>> emitterMap,
      final String channelKey,
      final Object emitter,
      final int maxPerEntity) {
    if (Objects.isNull(emitterMap)) {
      return;
    }
    if (Objects.isNull(channelKey)) {
      return;
    }
    if (Objects.isNull(emitter)) {
      return;
    }
    emitterMap.compute(
        channelKey,
        (key, existing) -> appendWithCapacityLimit(existing, emitter, maxPerEntity));
  }

  /**
   * Inserts an emitter into an active channel list after evicting surplus oldest emitters.
   *
   * @param existing existing emitter list or {@code null}
   * @param emitter newly created SSE emitter
   * @param maxPerEntity maximum allowed list size
   * @return non-null updated channel list
   */
  public static CopyOnWriteArrayList<Object> appendWithCapacityLimit(
      final CopyOnWriteArrayList<Object> existing, final Object emitter, final int maxPerEntity) {
    CopyOnWriteArrayList<Object> target = existing;
    if (Objects.isNull(target)) {
      target = new CopyOnWriteArrayList<>();
    }
    evictExcessOldest(target, maxPerEntity);
    target.add(emitter);
    return target;
  }

  /**
   * Evicts and completes oldest emitters while {@code emitters.size() >= maxPerEntity}.
   *
   * @param emitters mutable concurrent emitter list
   * @param maxPerEntity cap before insertion
   */
  public static void evictExcessOldest(final List<Object> emitters, final int maxPerEntity) {
    final int effectiveMax = resolveEffectiveMax(maxPerEntity);
    while (emitters.size() >= effectiveMax) {
      if (emitters.isEmpty()) {
        return;
      }
      final Object evicted = emitters.remove(CommonConstant.ZERO);
      SseEmitterReflectionUtil.completeEmitterSafely(evicted);
    }
  }

  /**
   * Resolves a safe positive cap per channel.
   *
   * @param maxPerEntity configured max emitters
   * @return positive cap
   */
  public static int resolveEffectiveMax(final int maxPerEntity) {
    if (maxPerEntity <= CommonConstant.ZERO) {
      return EventConstant.DEFAULT_MAX_SSE_EMITTERS_PER_ENTITY;
    }
    return maxPerEntity;
  }

  /**
   * Atomically removes an emitter using its exact resolved {@code channelKey} and prunes empty
   * buckets to prevent unbounded map growth.
   *
   * @param emitterMap channel-keyed emitter registry
   * @param channelKey exact channel key stored in {@code emitterMap}
   * @param emitter emitter instance to remove
   * @return {@code true} when an emitter was removed
   */
  public static boolean removeByExactChannelKey(
      final ConcurrentMap<String, CopyOnWriteArrayList<Object>> emitterMap,
      final String channelKey,
      final Object emitter) {
    if (Objects.isNull(emitterMap)) {
      return false;
    }
    if (Objects.isNull(channelKey)) {
      return false;
    }
    if (Objects.isNull(emitter)) {
      return false;
    }
    final boolean[] removed = new boolean[] {false};
    emitterMap.computeIfPresent(
        channelKey, (key, list) -> removeFromChannelList(list, emitter, removed));
    return removed[CommonConstant.ZERO];
  }

  /**
   * Removes an emitter from a bucket list and returns {@code null} when the bucket becomes empty.
   *
   * @param list existing channel list
   * @param emitter emitter to remove
   * @param removed single-element removal flag holder
   * @return updated list or {@code null} when empty
   */
  public static CopyOnWriteArrayList<Object> removeFromChannelList(
      final CopyOnWriteArrayList<Object> list, final Object emitter, final boolean[] removed) {
    if (list.remove(emitter)) {
      removed[CommonConstant.ZERO] = true;
    }
    if (list.isEmpty()) {
      return null;
    }
    return list;
  }
}
