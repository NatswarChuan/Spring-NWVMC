package io.github.natswarchuan.module.webhook.provider;

import io.github.natswarchuan.module.webhook.dto.WebhookDeliveryReceiptDto;
import io.github.natswarchuan.module.webhook.dto.WebhookDispatchRequestDto;

/**
 * Service Provider Interface (SPI) executing outbound signed webhook HTTP POST deliveries.
 *
 * @author NatswarChuan
 * @version 0.1.1
 * @since 2026-12-03
 */
public interface WebhookHttpTransportProvider {

  /**
   * Dispatches a serialized, HMAC-signed webhook payload to a subscriber callback URI.
   *
   * @param request encapsulated webhook dispatch descriptor
   * @return delivery receipt capturing HTTP status, latency, and outcome
   */
  WebhookDeliveryReceiptDto dispatchPost(WebhookDispatchRequestDto request);
}
