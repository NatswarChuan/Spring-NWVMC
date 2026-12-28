package io.github.natswarchuan.module.idempotent.dto;

import java.time.Instant;
import java.util.concurrent.atomic.AtomicReference;
import lombok.Builder;
import lombok.Getter;

/**
 * Immutable request parameter object for atomic Caffeine bucket computation inside {@link
 * io.github.natswarchuan.module.idempotent.helper.IdempotencyManagerHelper}.
 *
 * @author NatswarChuan
 * @version 0.1.2
 * @since 2026-12-08
 */
@Getter
@Builder
public final class IdempotentEntryComputeRequestDto {

  /** Normalized client idempotency key. */
  private final String key;

  /** Existing cached idempotency record inside bucket (nullable). */
  private final IdempotentRecordDto existing;

  /** SHA-256 hex digest of incoming payload. */
  private final String payloadHash;

  /** Current UTC instant captured once for expiration checks. */
  private final Instant now;

  /** Validated positive TTL in seconds. */
  private final long safeTtl;

  /** Atomic holder receiving cached entry on matching HTTP idempotency hits (AOP returns 409 key lock). */
  private final AtomicReference<IdempotentRecordDto> hitHolder;
}
