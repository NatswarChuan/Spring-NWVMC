package io.github.natswarchuan.module.lock.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

/**
 * S107-safe request DTO encapsulating fenced lock acquisition parameters (mirroring
 * {@code IdempotentSaveRequestDto}).
 *
 * @author NatswarChuan
 * @version 0.1.6
 * @since 2026-12-28
 */
@Getter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class LockAcquireRequestDto {

  /** Unique resource lock key. */
  private String lockKey;

  /** Unique caller fencing token (typically UUIDv7). */
  private String ownerToken;

  /** Maximum wait duration in milliseconds. */
  private long waitMs;

  /** Advisory or enforced lease TTL in milliseconds. */
  private long leaseMs;
}
