package io.github.natswarchuan.module.webhook;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpHandler;
import io.github.natswarchuan.module.webhook.constant.WebhookConstant;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import lombok.Getter;
import lombok.Setter;

/**
 * Top-level HTTP server handler capturing outbound signed webhook POST requests for live transport
 * integration testing.
 *
 * @author NatswarChuan
 * @version 0.1.1
 * @since 2026-12-03
 */
@Getter
@Setter
public class WebhookCallbackCaptureHandler implements HttpHandler {

  private volatile String capturedBody;
  private volatile String capturedSignature;
  private volatile String capturedEvent;
  private volatile String capturedDeliveryId;
  private volatile int responseStatus = 200;

  @Override
  public void handle(final HttpExchange exchange) throws IOException {
    this.capturedSignature =
        exchange.getRequestHeaders().getFirst(WebhookConstant.HEADER_WEBHOOK_SIGNATURE);
    this.capturedEvent =
        exchange.getRequestHeaders().getFirst(WebhookConstant.HEADER_WEBHOOK_EVENT);
    this.capturedDeliveryId =
        exchange.getRequestHeaders().getFirst(WebhookConstant.HEADER_WEBHOOK_DELIVERY_ID);
    try (InputStream in = exchange.getRequestBody()) {
      this.capturedBody = new String(in.readAllBytes(), StandardCharsets.UTF_8);
    }
    exchange.sendResponseHeaders(responseStatus, -1);
    exchange.close();
  }
}
