package io.github.natswarchuan.module.idempotent.dto;

import lombok.Builder;
import lombok.Getter;

/**
 * Immutable parameter object encapsulating fenced completion metadata for an active in-flight AOP
 * or dynamic proxy idempotency entry.
 *
 * @author NatswarChuan
 * @version 0.1.3
 * @since 2026-12-14
 */
@Getter
@Builder
public final class IdempotentCompletionRequestDto {

  /** Namespaced idempotency cache bucket key. */
  private final String scopedKey;

  /** Live entry currently residing in the concurrent cache bucket (nullable). */
  private final IdempotentRecordDto existing;

  /** Normalized positive retention window in seconds. */
  private final long safeTtl;

  /** Exclusive UUIDv7 fencing token held by the completing execution thread (nullable). */
  private final String callerClaimToken;
}
