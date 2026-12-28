package io.github.natswarchuan.module.webhook.dto;

import java.util.UUID;
import lombok.Builder;
import lombok.Getter;

/**
 * Parameter object describing a failed outbound webhook delivery attempt for receipt construction.
 *
 * @author NatswarChuan
 * @version 0.1.5
 * @since 2026-12-27
 */
@Getter
@Builder
public class WebhookFailureContextDto {

  /** Unique correlation delivery identifier. */
  private final UUID deliveryId;

  /** Target webhook endpoint URL. */
  private final String endpointUrl;

  /** Attempt count executed prior to failure. */
  private final int attempt;

  /** Diagnostic error message describing the failure. */
  private final String errorMessage;

  /** Dispatch start timestamp in epoch milliseconds. */
  private final long startTime;
}
