package io.github.natswarchuan.module.webhook.dto;

import java.time.Instant;
import java.util.UUID;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * Data transfer object encapsulating the delivery attempt result and telemetry.
 *
 * @author NatswarChuan
 */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder(toBuilder = true)
public class WebhookDeliveryReceiptDto {

  /**
   * Unique delivery ID.
   */
  private UUID deliveryId;

  /**
   * Target destination endpoint URL.
   */
  private String endpointUrl;

  /**
   * Delivery status: SUCCESS, FAILED, or RETRYING.
   */
  private String status;

  /**
   * HTTP response status code received from subscriber (e.g. 200, 503).
   */
  private int httpStatusCode;

  /**
   * Latency in milliseconds for the HTTP dispatch call.
   */
  private long latencyMs;

  /**
   * The attempt count for this delivery (1 for first attempt).
   */
  private int attemptCount;

  /**
   * Error description or exception message if failed.
   */
  private String errorMessage;

  /**
   * UTC timestamp when the delivery completed.
   */
  private Instant completedAt;
}

