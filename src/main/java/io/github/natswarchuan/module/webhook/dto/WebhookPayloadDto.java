package io.github.natswarchuan.module.webhook.dto;

import java.time.Instant;
import java.util.UUID;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * Data transfer object encapsulating the signed outbound webhook payload.
 *
 * @param <T> the payload entity or metadata type
 * @author NatswarChuan
 */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder(toBuilder = true)
public class WebhookPayloadDto<T> {

  /**
   * Unique delivery ID generated via UUIDv7.
   */
  private UUID deliveryId;

  /**
   * The name of the entity triggering the webhook (e.g. "Product", "Order").
   */
  private String entityName;

  /**
   * The event action: CREATED, UPDATED, DELETED, or STATE_CHANGED.
   */
  private String eventAction;

  /**
   * UTC timestamp when the event occurred.
   */
  private Instant timestamp;

  /**
   * Trace correlation ID associated with the originating request.
   */
  private String traceId;

  /** Optional custom HTTP header carrying HMAC signature configured via {@code @EntityWebhook}. */
  private String secretHeader;

  /**
   * The actual payload data (full entity or summary).
   */
  private T data;
}

