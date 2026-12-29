package io.github.natswarchuan.module.cache.helper;

import io.github.natswarchuan.common.constant.CacheConstant;
import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.core.annotation.AutoComponent;
import io.github.natswarchuan.module.cache.util.SpringCacheTierOpsUtil;
import io.github.natswarchuan.module.cache.util.TwoTierCacheProxyUtil;
import java.util.List;
import java.util.Objects;
import lombok.extern.slf4j.Slf4j;

/**
 * Coordinates cross-pod L1 Caffeine cache invalidation messages serialized over Redis Pub/Sub
 * channel {@code nwvmc:cache:evict} without compile-time Spring Data Redis imports.
 *
 * @author NatswarChuan
 * @version 0.1.7
 * @since 2026-12-29
 */
@Slf4j
@AutoComponent
public final class RedisCacheInvalidationHelper {

  /** Encodes a single-key invalidation message. */
  public String encodeKeyEviction(final String regionName, final String key) {
    return regionName + CommonConstant.PIPE_SEPARATOR + key;
  }

  /** Encodes a prefix-wide invalidation message. */
  public String encodePrefixEviction(final String regionName, final String prefix) {
    return regionName
        + CommonConstant.PIPE_SEPARATOR
        + CacheConstant.TOKEN_PREFIX
        + CommonConstant.PIPE_SEPARATOR
        + prefix;
  }

  /** Applies an incoming Pub/Sub invalidation message against a local L1 {@code CacheManager}. */
  public void applyInvalidationMessage(final Object l1CacheManager, final String message) {
    if (Objects.isNull(l1CacheManager)) {
      return;
    }
    if (Objects.isNull(message)) {
      return;
    }
    final String[] parts = message.split(CommonConstant.PIPE_REGEX, CommonConstant.THREE);
    if (parts.length < CommonConstant.TWO) {
      return;
    }
    final Object cache =
        TwoTierCacheProxyUtil.invokeGetCache(l1CacheManager, parts[CommonConstant.ZERO]);
    if (Objects.isNull(cache)) {
      return;
    }
    if (parts.length == CommonConstant.THREE) {
      if (Objects.equals(CacheConstant.TOKEN_PREFIX, parts[CommonConstant.ONE])) {
        SpringCacheTierOpsUtil.evictPrefixOrClearTiers(
            List.of(cache), parts[CommonConstant.TWO]);
        return;
      }
    }
    SpringCacheTierOpsUtil.evictKeyAcrossTiers(List.of(cache), parts[CommonConstant.ONE]);
  }
}
