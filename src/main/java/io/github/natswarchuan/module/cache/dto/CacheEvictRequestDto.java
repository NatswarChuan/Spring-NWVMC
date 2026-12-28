package io.github.natswarchuan.module.cache.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

/**
 * Typed DTO encapsulating {@code @AutoCacheEvict} parameters without fragile pipe-delimited strings.
 *
 * @author NatswarChuan
 * @version 0.1.6
 * @since 2026-12-28
 */
@Getter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CacheEvictRequestDto {

  /** Whether to evict all entries matching the entity prefix/region. */
  private boolean allEntries;

  /** Target Spring cache region name. */
  private String regionName;

  /** Optional tenant- and entity-scoped key prefix. */
  private String entityPrefix;

  /** Optional exact tenant-scoped cache entry key. */
  private String key;
}
