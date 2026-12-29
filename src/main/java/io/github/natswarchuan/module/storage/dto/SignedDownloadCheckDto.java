package io.github.natswarchuan.module.storage.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

/**
 * Immutable verification descriptor for HMAC-SHA256 signed local download requests.
 *
 * @author NatswarChuan
 * @version 0.1.7
 * @since 2026-12-29
 */
@Getter
@Builder(toBuilder = true)
@NoArgsConstructor
@AllArgsConstructor
public class SignedDownloadCheckDto {

  /** Bound tenant identifier (empty string when single-tenant). */
  private String tenantId;

  /** UTC epoch seconds expiry timestamp from query string. */
  private long expiresEpochSeconds;

  /** URL-safe Base64 HMAC-SHA256 signature token from query string. */
  private String signature;

  /** HTTP request verb bound into the HMAC-SHA256 canonical payload (defaults to {@code GET}). */
  private String httpMethod;
}
