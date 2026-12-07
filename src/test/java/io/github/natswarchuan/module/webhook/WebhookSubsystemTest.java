package io.github.natswarchuan.module.webhook;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.sun.net.httpserver.HttpServer;
import io.github.natswarchuan.common.util.UuidUtil;
import io.github.natswarchuan.module.webhook.constant.WebhookConstant;
import io.github.natswarchuan.module.webhook.dto.WebhookDeliveryReceiptDto;
import io.github.natswarchuan.module.webhook.dto.WebhookPayloadDto;
import io.github.natswarchuan.module.webhook.dto.WebhookSubscriptionDto;
import io.github.natswarchuan.module.webhook.exception.WebhookDeliveryException;
import io.github.natswarchuan.module.webhook.helper.WebhookDispatcherHelper;
import io.github.natswarchuan.module.webhook.helper.WebhookHmacSignerHelper;
import io.github.natswarchuan.module.webhook.provider.JavaHttpClientWebhookTransportProvider;
import io.github.natswarchuan.module.webhook.provider.WebhookHttpTransportProvider;
import java.net.InetSocketAddress;
import java.time.Instant;
import java.util.List;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * Unit and live-HTTP integration test suite for the Declarative Outbound Webhook Subsystem.
 *
 * @author NatswarChuan
 * @version 0.1.1
 */
class WebhookSubsystemTest {

  private WebhookHmacSignerHelper webhookHmacSignerHelper;
  private WebhookHttpTransportProvider mockTransportProvider;
  private WebhookDispatcherHelper webhookDispatcherHelper;
  private ObjectMapper objectMapper;

  @BeforeEach
  void setUp() {
    webhookHmacSignerHelper = new WebhookHmacSignerHelper();
    mockTransportProvider = mock(WebhookHttpTransportProvider.class);
    objectMapper = new ObjectMapper();
    objectMapper.registerModule(new com.fasterxml.jackson.datatype.jsr310.JavaTimeModule());
    webhookDispatcherHelper =
        new WebhookDispatcherHelper(webhookHmacSignerHelper, objectMapper, mockTransportProvider);
    webhookDispatcherHelper.clearAll();
  }

  @Test
  @DisplayName("Should correctly compute and verify HMAC-SHA256 signature")
  void testHmacSignatureComputationAndVerification() {
    final String payload =
        "{\"event\":\"CREATED\",\"id\":\"0194e1a0-0000-7000-8000-000000000001\"}";
    final String secret = "whsec_super_secret_test_key_12345";

    final String signature = webhookHmacSignerHelper.computeSignature(payload, secret);
    Assertions.assertNotNull(signature);
    Assertions.assertTrue(signature.startsWith(WebhookConstant.SIGNATURE_PREFIX));

    Assertions.assertTrue(webhookHmacSignerHelper.verifySignature(payload, secret, signature));
    Assertions.assertFalse(
        webhookHmacSignerHelper.verifySignature(payload.concat("tampered"), secret, signature));
  }

  @Test
  @DisplayName("Should throw WebhookDeliveryException when secret key is empty or null")
  void testHmacSignatureThrowsOnEmptySecret() {
    Assertions.assertThrows(
        WebhookDeliveryException.class,
        () -> webhookHmacSignerHelper.computeSignature("test", null));
    Assertions.assertThrows(
        WebhookDeliveryException.class,
        () -> webhookHmacSignerHelper.computeSignature("test", "   "));
  }

  @Test
  @DisplayName("Should register subscription and filter by entity and event")
  void testRegisterAndFilterSubscriptions() {
    final WebhookSubscriptionDto orderSub =
        WebhookSubscriptionDto.builder()
            .endpointUrl("https://webhook.site/order-events")
            .secretKey("sec_order_key")
            .targetEntity("Order")
            .subscribedEvents(
                List.of(
                    WebhookConstant.EVENT_ACTION_CREATED,
                    WebhookConstant.EVENT_ACTION_STATE_CHANGED))
            .build();

    final WebhookSubscriptionDto savedSub = webhookDispatcherHelper.registerSubscription(orderSub);
    Assertions.assertNotNull(savedSub.getSubscriptionId());
    Assertions.assertTrue(savedSub.isActive());

    final List<WebhookSubscriptionDto> matched =
        webhookDispatcherHelper.findMatchingSubscriptions(
            "Order", WebhookConstant.EVENT_ACTION_CREATED);
    Assertions.assertEquals(1, matched.size());

    final List<WebhookSubscriptionDto> notMatched =
        webhookDispatcherHelper.findMatchingSubscriptions(
            "Product", WebhookConstant.EVENT_ACTION_CREATED);
    Assertions.assertEquals(0, notMatched.size());
  }

  @Test
  @DisplayName("Should dispatch payload to matching subscriber via transport SPI and record receipt")
  void testDispatchPayloadToSubscriber() {
    when(mockTransportProvider.dispatchPost(any()))
        .thenAnswer(
            inv -> {
              final io.github.natswarchuan.module.webhook.dto.WebhookDispatchRequestDto req =
                  inv.getArgument(0);
              return WebhookDeliveryReceiptDto.builder()
                  .deliveryId(req.getDeliveryId())
                  .endpointUrl(req.getEndpointUrl())
                  .status(WebhookConstant.DELIVERY_STATUS_SUCCESS)
                  .httpStatusCode(200)
                  .latencyMs(5L)
                  .attemptCount(1)
                  .completedAt(Instant.now())
                  .build();
            });

    final WebhookSubscriptionDto productSub =
        WebhookSubscriptionDto.builder()
            .endpointUrl("https://api.partner.com/webhooks/catalog")
            .secretKey("sec_partner_catalog_999")
            .targetEntity("Product")
            .subscribedEvents(List.of(WebhookConstant.EVENT_ACTION_CREATED))
            .build();
    webhookDispatcherHelper.registerSubscription(productSub);

    final WebhookPayloadDto<String> payload =
        WebhookPayloadDto.<String>builder()
            .deliveryId(UuidUtil.generateUuidV7())
            .entityName("Product")
            .eventAction(WebhookConstant.EVENT_ACTION_CREATED)
            .timestamp(Instant.now())
            .traceId("trace-test-uuidv7")
            .data("iPhone 16 Pro Max")
            .build();

    final List<WebhookDeliveryReceiptDto> receipts =
        webhookDispatcherHelper.dispatchToSubscribers(payload);
    Assertions.assertEquals(1, receipts.size());
    Assertions.assertEquals(WebhookConstant.DELIVERY_STATUS_SUCCESS, receipts.get(0).getStatus());
    Assertions.assertEquals(200, receipts.get(0).getHttpStatusCode());
    Assertions.assertEquals(1, webhookDispatcherHelper.getDeliveryAuditHistory().size());
  }

  @Test
  @DisplayName("SSRF guard rejects loopback, metadata IP, private RFC1918 subnets, and file URIs")
  void testRejectSsrfPrivateAndInternalTargets() {
    final List<String> forbiddenUrls =
        List.of(
            "",
            "file:///etc/passwd",
            "ftp://example.com/hook",
            "http://user:pass@example.com/hook",
            "http://127.0.0.1:8080/hook",
            "http://localhost/hook",
            "http://169.254.169.254/latest/meta-data",
            "http://10.0.0.5/internal",
            "http://192.168.1.10/internal",
            "http://[::1]/hook");
    for (final String forbiddenUrl : forbiddenUrls) {
      final WebhookSubscriptionDto invalidSub =
          WebhookSubscriptionDto.builder().endpointUrl(forbiddenUrl).secretKey("sec_key").build();
      Assertions.assertThrows(
          WebhookDeliveryException.class,
          () -> webhookDispatcherHelper.registerSubscription(invalidSub),
          "Expected SSRF rejection for URL: " + forbiddenUrl);
    }
  }

  @Test
  @DisplayName("Real JavaHttpClientWebhookTransportProvider delivers signed POST and records non-2xx failure")
  void testRealHttpClientTransportSignedPostAndFailureHandling() throws Exception {
    final WebhookCallbackCaptureHandler captureHandler = new WebhookCallbackCaptureHandler();
    final HttpServer server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
    server.createContext("/webhook-receiver", captureHandler);
    server.start();
    try {
      final JavaHttpClientWebhookTransportProvider realTransport =
          new JavaHttpClientWebhookTransportProvider();
      final String targetUrl =
          "http://127.0.0.1:" + server.getAddress().getPort() + "/webhook-receiver";
      final String bodyJson = "{\"orderId\":\"ORD-1\"}";
      final String secret = "whsec_live_test_secret";
      final String signature = webhookHmacSignerHelper.computeSignature(bodyJson, secret);

      final io.github.natswarchuan.module.webhook.dto.WebhookDispatchRequestDto okRequest =
          io.github.natswarchuan.module.webhook.dto.WebhookDispatchRequestDto.builder()
              .deliveryId(UuidUtil.generateUuidV7())
              .endpointUrl(targetUrl)
              .eventAction(WebhookConstant.EVENT_ACTION_CREATED)
              .timestamp(Instant.now())
              .serializedJson(bodyJson)
              .signature(signature)
              .startTimeMs(System.currentTimeMillis())
              .build();

      final WebhookDeliveryReceiptDto blockedLoopback = realTransport.dispatchPost(okRequest);
      Assertions.assertEquals(WebhookConstant.DELIVERY_STATUS_FAILED, blockedLoopback.getStatus());

      final WebhookDeliveryReceiptDto okReceipt =
          realTransport.dispatchPostWithLoopbackPolicy(okRequest, true);

      Assertions.assertEquals(WebhookConstant.DELIVERY_STATUS_SUCCESS, okReceipt.getStatus());
      Assertions.assertEquals(200, okReceipt.getHttpStatusCode());
      Assertions.assertEquals(bodyJson, captureHandler.getCapturedBody());
      Assertions.assertTrue(
          webhookHmacSignerHelper.verifySignature(
              captureHandler.getCapturedBody(), secret, captureHandler.getCapturedSignature()));

      captureHandler.setResponseStatus(500);
      final WebhookDeliveryReceiptDto failedReceipt =
          realTransport.dispatchPostWithLoopbackPolicy(
              io.github.natswarchuan.module.webhook.dto.WebhookDispatchRequestDto.builder()
                  .deliveryId(UuidUtil.generateUuidV7())
                  .endpointUrl(targetUrl)
                  .eventAction(WebhookConstant.EVENT_ACTION_UPDATED)
                  .timestamp(Instant.now())
                  .serializedJson(bodyJson)
                  .signature(signature)
                  .startTimeMs(System.currentTimeMillis())
                  .build(),
              true);
      Assertions.assertEquals(WebhookConstant.DELIVERY_STATUS_FAILED, failedReceipt.getStatus());
      Assertions.assertEquals(500, failedReceipt.getHttpStatusCode());
    } finally {
      server.stop(0);
    }
  }
}
