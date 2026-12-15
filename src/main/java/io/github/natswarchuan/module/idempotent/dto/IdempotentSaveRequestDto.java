package io.github.natswarchuan.module.idempotent.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

/**
 * Immutable parameter object carrying completed idempotent response metadata for storage in the
 * bounded L1 Caffeine cache.
 *
 * @author NatswarChuan
 * @version 0.0.1
 * @since 2026-11-14
 */
@Getter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class IdempotentSaveRequestDto {

  /** Unique client idempotency key token. */
  private String idempotencyKey;

  /** Raw serialized request body string. */
  private String rawPayload;

  /** Completed response payload object. */
  private Object responseBody;

  /** HTTP status code returned by initial execution. */
  private int httpStatusCode;

  /** Cache TTL validity duration in seconds. */
  private long ttlSeconds;

  /** Exclusive UUIDv7 claim token held by completing execution (nullable). */
  private String claimToken;
}

