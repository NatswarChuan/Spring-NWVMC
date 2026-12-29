package io.github.natswarchuan.module.cache.helper;

import com.fasterxml.jackson.databind.ObjectMapper;
import io.github.natswarchuan.common.constant.CacheConstant;
import io.github.natswarchuan.common.util.ObjectMapperFactoryUtil;
import io.github.natswarchuan.core.annotation.AutoComponent;
import io.github.natswarchuan.module.cache.dto.CacheInvalidationMessageDto;
import io.github.natswarchuan.module.cache.util.SpringCacheTierOpsUtil;
import io.github.natswarchuan.module.cache.util.TwoTierCacheProxyUtil;
import java.util.List;
import java.util.Objects;
import lombok.extern.slf4j.Slf4j;

/**
 * Coordinates cross-pod L1 Caffeine cache invalidation messages encoded as JSON over scoped Redis
 * Pub/Sub channels with pod-origin echo filtering (zero compile-time Spring Data Redis imports).
 *
 * @author NatswarChuan
 * @version 0.1.8
 * @since 2026-12-29
 */
@Slf4j
@AutoComponent
public final class RedisCacheInvalidationHelper {

  /** Backward-compatible 2-arg single-key JSON invalidation encoder. */
  public String encodeKeyEviction(final String regionName, final String key) {
    return encodeKeyEviction(regionName, key, null);
  }

  /** Encodes a single-key JSON invalidation message. */
  public String encodeKeyEviction(
      final String regionName, final String key, final String originPodId) {
    return serializePayload(
        CacheInvalidationMessageDto.builder()
            .action(CacheConstant.ACTION_EVICT)
            .region(regionName)
            .key(key)
            .originPodId(originPodId)
            .build());
  }

  /** Backward-compatible 2-arg prefix-wide JSON invalidation encoder. */
  public String encodePrefixEviction(final String regionName, final String prefix) {
    return encodePrefixEviction(regionName, prefix, null);
  }

  /** Encodes a prefix-wide JSON invalidation message. */
  public String encodePrefixEviction(
      final String regionName, final String prefix, final String originPodId) {
    return serializePayload(
        CacheInvalidationMessageDto.builder()
            .action(CacheConstant.ACTION_PREFIX)
            .region(regionName)
            .key(prefix)
            .originPodId(originPodId)
            .build());
  }

  /** Encodes a region-clear JSON invalidation message. */
  public String encodeRegionClear(final String regionName, final String originPodId) {
    return serializePayload(
        CacheInvalidationMessageDto.builder()
            .action(CacheConstant.ACTION_CLEAR)
            .region(regionName)
            .originPodId(originPodId)
            .build());
  }

  /** Serializes a {@link CacheInvalidationMessageDto} into JSON string or empty on error. */
  public String serializePayload(final CacheInvalidationMessageDto dto) {
    try {
      final ObjectMapper mapper = ObjectMapperFactoryUtil.resolveOrDefault(null);
      return mapper.writeValueAsString(dto);
    } catch (final Exception ex) {
      log.warn(CacheConstant.LOG_WARN_CACHE_PUBSUB_PUBLISH_FAILED, dto.getRegion(), ex.getMessage());
      return null;
    }
  }

  /** Backward-compatible 2-arg invalidation handler without local pod echo filtering. */
  public void applyInvalidationMessage(final Object l1CacheManager, final String message) {
    applyInvalidationMessage(l1CacheManager, message, null);
  }

  /** Applies an incoming JSON Pub/Sub invalidation message, skipping self-originated echoes. */
  public void applyInvalidationMessage(
      final Object l1CacheManager, final String message, final String localPodId) {
    if (Objects.isNull(l1CacheManager)) {
      return;
    }
    if (Objects.isNull(message)) {
      return;
    }
    final CacheInvalidationMessageDto dto = parseJsonMessage(message);
    if (Objects.isNull(dto)) {
      return;
    }
    if (Objects.nonNull(localPodId)) {
      if (Objects.equals(localPodId, dto.getOriginPodId())) {
        return;
      }
    }
    dispatchInvalidation(l1CacheManager, dto);
  }

  /** Parses JSON payload strictly, ignoring malformed or legacy pipe-delimited messages at DEBUG. */
  public CacheInvalidationMessageDto parseJsonMessage(final String message) {
    if (!message.trim().startsWith("{")) {
      log.debug(CacheConstant.LOG_DEBUG_CACHE_INVALIDATION_IGNORED);
      return null;
    }
    try {
      final ObjectMapper mapper = ObjectMapperFactoryUtil.resolveOrDefault(null);
      return mapper.readValue(message, CacheInvalidationMessageDto.class);
    } catch (final Exception ex) {
      log.debug(CacheConstant.LOG_DEBUG_CACHE_INVALIDATION_IGNORED);
      return null;
    }
  }

  /** Executes local L1 eviction matching the parsed invalidation action. */
  public void dispatchInvalidation(
      final Object l1CacheManager, final CacheInvalidationMessageDto dto) {
    if (Objects.isNull(dto.getRegion())) {
      return;
    }
    final Object cache = TwoTierCacheProxyUtil.invokeGetCache(l1CacheManager, dto.getRegion());
    if (Objects.isNull(cache)) {
      return;
    }
    if (Objects.equals(CacheConstant.ACTION_CLEAR, dto.getAction())) {
      SpringCacheTierOpsUtil.clearSingleCache(cache);
      return;
    }
    if (Objects.equals(CacheConstant.ACTION_PREFIX, dto.getAction())) {
      SpringCacheTierOpsUtil.evictPrefixOrClearTiers(List.of(cache), dto.getKey());
      return;
    }
    if (Objects.nonNull(dto.getKey())) {
      SpringCacheTierOpsUtil.evictKeyAcrossTiers(List.of(cache), dto.getKey());
    }
  }
}
