package io.github.natswarchuan.core.proxy.dto;

import lombok.Builder;
import lombok.Getter;

/**
 * Immutable token descriptor carrying an acquired dynamic proxy idempotency key alongside its
 * resolved TTL duration so completion preserves per-endpoint {@code @Idempotent(ttlSeconds)} overrides.
 *
 * @author NatswarChuan
 * @version 0.1.1
 * @since 2026-12-03
 */
@Getter
@Builder(toBuilder = true)
public final class IdempotencyGuardTokenDto {

  private final String key;
  private final long ttlSeconds;
  private final String claimToken;
}
