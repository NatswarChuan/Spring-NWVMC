package io.github.natswarchuan.module.idempotent.dto;

import java.time.Instant;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * Data transfer object recording an idempotency transaction state and cached outcome.
 *
 * @author NatswarChuan
 * @version 0.0.1
 * @since 2026-11-07
 */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder(toBuilder = true)
public class IdempotentRecordDto {

  /**
   * Unique idempotency key token supplied by client.
   */
  private String idempotencyKey;

  /**
   * Cryptographic SHA-256 fingerprint hash of the request payload.
   */
  private String payloadHash;

  /**
   * Execution status: PROCESSING, HIT, or COMPLETED.
   */
  private String status;

  /**
   * Serialized response payload cached for identical subsequent requests.
   */
  private Object responseBody;

  /**
   * HTTP status code originally produced.
   */
  private int httpStatusCode;

  /**
   * Instant when key was first registered.
   */
  private Instant createdAt;

  /**
   * Instant when record expires and is evicted.
   */
  private Instant expiresAt;

  /**
   * UUIDv7 fencing token preventing late in-flight completions from overwriting newer claims.
   */
  private String claimToken;
}

