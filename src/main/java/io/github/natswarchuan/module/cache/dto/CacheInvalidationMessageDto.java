package io.github.natswarchuan.module.cache.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

/**
 * JSON payload broadcast over scoped Redis Pub/Sub cache invalidation channels to evict stale L1
 * Caffeine entries on sibling pods while filtering self-originated echoes.
 *
 * @author NatswarChuan
 * @version 0.1.8
 * @since 2026-12-29
 */
@Getter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CacheInvalidationMessageDto {

  /** Invalidation action ({@code EVICT}, {@code PREFIX}, or {@code CLEAR}). */
  private String action;

  /** Target cache region name. */
  private String region;

  /** Target cache entry key or prefix (empty for {@code CLEAR}). */
  private String key;

  /** UUIDv7 pod identifier that emitted this message (used to skip local echoes). */
  private String originPodId;
}
