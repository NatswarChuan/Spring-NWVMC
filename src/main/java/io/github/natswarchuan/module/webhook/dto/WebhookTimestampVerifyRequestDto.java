package io.github.natswarchuan.module.webhook.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

/**
 * Immutable verification request binding webhook payload, shared secret, header signature, and
 * sender timestamp to prevent replay attacks.
 *
 * @author NatswarChuan
 * @version 0.1.8
 * @since 2026-12-29
 */
@Getter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class WebhookTimestampVerifyRequestDto {

  /** Raw serialized JSON webhook body. */
  private String payload;

  /** Shared HMAC-SHA256 webhook secret key. */
  private String secretKey;

  /** Incoming {@code X-Webhook-Signature} header value. */
  private String headerSignature;

  /** Incoming {@code X-Webhook-Timestamp} Unix epoch seconds value. */
  private long timestampEpochSeconds;

  /** Maximum allowed clock drift in seconds (defaults to 300s when {@code <= 0}). */
  private long maxSkewSeconds;
}
