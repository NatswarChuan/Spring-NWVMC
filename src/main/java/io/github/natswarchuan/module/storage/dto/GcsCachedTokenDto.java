package io.github.natswarchuan.module.storage.dto;

import java.time.Instant;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

/**
 * Immutable snapshot pairing a cached GCS OAuth2 bearer token with its issuing client email and
 * expiration timestamp to prevent cross-account torn reads.
 *
 * @author NatswarChuan
 * @version 0.1.8
 * @since 2026-12-29
 */
@Getter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class GcsCachedTokenDto {

  /** Service account client email that requested this token. */
  private String clientEmail;

  /** OAuth2 bearer access token value. */
  private String accessToken;

  /** UTC expiration timestamp returned by Google OAuth2. */
  private Instant expiresAt;
}
