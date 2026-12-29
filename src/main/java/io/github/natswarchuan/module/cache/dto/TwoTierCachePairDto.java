package io.github.natswarchuan.module.cache.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

/**
 * Pairs named L1 and L2 reflective cache instances so two-tier proxy handlers comply with S107.
 *
 * @author NatswarChuan
 * @version 0.1.7
 * @since 2026-12-29
 */
@Getter
@Builder(toBuilder = true)
@NoArgsConstructor
@AllArgsConstructor
public final class TwoTierCachePairDto {

  private String regionName;
  private Object l1Cache;
  private Object l2Cache;
  private Object redisConnectionFactory;
  private String originPodId;
  private String invalidationChannel;
  private boolean inspectPttlOnBackfill;
}
