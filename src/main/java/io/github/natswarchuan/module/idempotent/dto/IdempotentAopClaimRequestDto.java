package io.github.natswarchuan.module.idempotent.dto;

import lombok.Builder;
import lombok.Getter;

/**
 * Immutable parameter object encapsulating concurrent AOP in-flight claim inputs and the pre-minted
 * UUIDv7 fencing token returned to the claiming execution thread.
 *
 * @author NatswarChuan
 * @version 0.1.3
 * @since 2026-12-14
 */
@Getter
@Builder
public final class IdempotentAopClaimRequestDto {

  /** Namespaced idempotency cache bucket key. */
  private final String scopedKey;

  /** Existing entry inside the cache bucket (nullable). */
  private final IdempotentRecordDto existing;

  /** Configured TTL duration in seconds. */
  private final long ttlSeconds;

  /** Pre-minted UUIDv7 fencing claim token assigned when exclusive lock succeeds. */
  private final String mintedClaimToken;
}
