package io.github.natswarchuan.core.bridge;

import io.github.natswarchuan.module.webhook.dto.WebhookDeliveryReceiptDto;
import io.github.natswarchuan.module.webhook.dto.WebhookDispatchRequestDto;
import io.github.natswarchuan.module.webhook.provider.WebhookHttpTransportProvider;
import java.time.Instant;

/**
 * Top-level stub {@link WebhookHttpTransportProvider} verifying host SPI bean precedence in {@link
 * PureJavaBeanRegistrarBridgeHelperTest}.
 *
 * @author NatswarChuan
 * @version 0.1.1
 * @since 2026-12-03
 */
public class CustomSpiWebhookTransportStub implements WebhookHttpTransportProvider {

  @Override
  public WebhookDeliveryReceiptDto dispatchPost(final WebhookDispatchRequestDto request) {
    return WebhookDeliveryReceiptDto.builder()
        .deliveryId(request.getDeliveryId())
        .endpointUrl(request.getEndpointUrl())
        .status("SUCCESS")
        .httpStatusCode(200)
        .attemptCount(1)
        .completedAt(Instant.now())
        .build();
  }
}
