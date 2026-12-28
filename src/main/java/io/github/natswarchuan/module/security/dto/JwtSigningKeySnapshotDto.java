package io.github.natswarchuan.module.security.dto;

import javax.crypto.SecretKey;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;

/**
 * Immutable snapshot pairing an HMAC signing secret with its derived {@link SecretKey} so runtime
 * key rotations update atomically via a single {@code volatile} or {@code AtomicReference} slot.
 *
 * @author NatswarChuan
 * @version 0.1.6
 * @since 2026-12-28
 */
@Getter
@Builder
@AllArgsConstructor
public class JwtSigningKeySnapshotDto {

  /** Active raw signing secret string used for rotation comparison. */
  private final String secret;

  /** Derived JJWT HMAC {@link SecretKey} matching {@link #secret}. */
  private final SecretKey signingKey;
}
