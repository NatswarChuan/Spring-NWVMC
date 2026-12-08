package io.github.natswarchuan.fixture;

import io.github.natswarchuan.module.webhook.constant.WebhookConstant;
import io.github.natswarchuan.module.webhook.dto.WebhookDeliveryReceiptDto;
import io.github.natswarchuan.module.webhook.dto.WebhookDispatchRequestDto;
import io.github.natswarchuan.module.webhook.provider.WebhookHttpTransportProvider;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.locks.LockSupport;

/**
 * Top-level recording webhook transport stub capturing asynchronous virtual-thread HTTP dispatches.
 *
 * @author NatswarChuan
 * @version 0.1.2
 * @since 2026-12-08
 */
public class SampleStep3RecordingWebhookTransport implements WebhookHttpTransportProvider {

  public final List<WebhookDispatchRequestDto> capturedRequests = new CopyOnWriteArrayList<>();

  /**
   * Captures the dispatch request cleanly without network I/O.
   *
   * @param request signed outbound dispatch descriptor
   * @return synthetic success receipt
   */
  @Override
  public WebhookDeliveryReceiptDto dispatchPost(final WebhookDispatchRequestDto request) {
    capturedRequests.add(request);
    return WebhookDeliveryReceiptDto.builder()
        .deliveryId(request.getDeliveryId())
        .endpointUrl(request.getEndpointUrl())
        .httpStatusCode(WebhookConstant.HTTP_STATUS_SUCCESS_MIN)
        .status(WebhookConstant.DELIVERY_STATUS_SUCCESS)
        .build();
  }

  /**
   * Waits briefly for virtual-thread background webhook delivery to record expected request count.
   *
   * @param expectedCount minimum number of captured requests expected
   */
  public void awaitCapturedCount(final int expectedCount) {
    for (int i = 0; i < 100; i++) {
      if (capturedRequests.size() >= expectedCount) {
        return;
      }
      LockSupport.parkNanos(20_000_000L);
    }
  }
}
