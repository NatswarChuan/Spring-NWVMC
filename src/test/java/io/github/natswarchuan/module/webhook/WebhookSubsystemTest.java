package io.github.natswarchuan.module.webhook;

import com.fasterxml.jackson.databind.ObjectMapper;
import io.github.natswarchuan.common.util.UuidUtil;
import io.github.natswarchuan.module.webhook.constant.WebhookConstant;
import io.github.natswarchuan.module.webhook.dto.WebhookDeliveryReceiptDto;
import io.github.natswarchuan.module.webhook.dto.WebhookPayloadDto;
import io.github.natswarchuan.module.webhook.dto.WebhookSubscriptionDto;
import io.github.natswarchuan.module.webhook.exception.WebhookDeliveryException;
import io.github.natswarchuan.module.webhook.helper.WebhookDispatcherHelper;
import io.github.natswarchuan.module.webhook.helper.WebhookHmacSignerHelper;
import java.time.Instant;
import java.util.Collections;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * Unit test suite for the Declarative Outbound Webhook Subsystem.
 *
 * @author NatswarChuan
 */
class WebhookSubsystemTest {

  private WebhookHmacSignerHelper webhookHmacSignerHelper;
  private WebhookDispatcherHelper webhookDispatcherHelper;
  private ObjectMapper objectMapper;

  @BeforeEach
  void setUp() {
    webhookHmacSignerHelper = new WebhookHmacSignerHelper();
    objectMapper = new ObjectMapper();
    objectMapper.registerModule(new com.fasterxml.jackson.datatype.jsr310.JavaTimeModule());
    webhookDispatcherHelper = new WebhookDispatcherHelper(webhookHmacSignerHelper, objectMapper);
    webhookDispatcherHelper.clearAll();
  }

  @Test
  @DisplayName("Should correctly compute and verify HMAC-SHA256 signature")
  void testHmacSignatureComputationAndVerification() {
    String payload = "{\"event\":\"CREATED\",\"id\":\"0194e1a0-0000-7000-8000-000000000001\"}";
    String secret = "whsec_super_secret_test_key_12345";

    String signature = webhookHmacSignerHelper.computeSignature(payload, secret);
    Assertions.assertNotNull(signature);
    Assertions.assertTrue(signature.startsWith(WebhookConstant.SIGNATURE_PREFIX));

    boolean isValid = webhookHmacSignerHelper.verifySignature(payload, secret, signature);
    Assertions.assertTrue(isValid);

    boolean isTampered = webhookHmacSignerHelper.verifySignature(payload.concat("tampered"), secret, signature);
    Assertions.assertFalse(isTampered);
  }

  @Test
  @DisplayName("Should throw WebhookDeliveryException when secret key is empty or null")
  void testHmacSignatureThrowsOnEmptySecret() {
    Assertions.assertThrows(
        WebhookDeliveryException.class,
        () -> webhookHmacSignerHelper.computeSignature("test", null)
    );
    Assertions.assertThrows(
        WebhookDeliveryException.class,
        () -> webhookHmacSignerHelper.computeSignature("test", "   ")
    );
  }

  @Test
  @DisplayName("Should register subscription and filter by entity and event")
  void testRegisterAndFilterSubscriptions() {
    WebhookSubscriptionDto orderSub = WebhookSubscriptionDto.builder()
        .endpointUrl("https://webhook.site/order-events")
        .secretKey("sec_order_key")
        .targetEntity("Order")
        .subscribedEvents(List.of(WebhookConstant.EVENT_ACTION_CREATED, WebhookConstant.EVENT_ACTION_STATE_CHANGED))
        .build();

    WebhookSubscriptionDto savedSub = webhookDispatcherHelper.registerSubscription(orderSub);
    Assertions.assertNotNull(savedSub.getSubscriptionId());
    Assertions.assertTrue(savedSub.isActive());

    List<WebhookSubscriptionDto> matched = webhookDispatcherHelper.findMatchingSubscriptions(
        "Order",
        WebhookConstant.EVENT_ACTION_CREATED
    );
    Assertions.assertEquals(1, matched.size());

    List<WebhookSubscriptionDto> notMatched = webhookDispatcherHelper.findMatchingSubscriptions(
        "Product",
        WebhookConstant.EVENT_ACTION_CREATED
    );
    Assertions.assertEquals(0, notMatched.size());
  }

  @Test
  @DisplayName("Should dispatch payload to matching subscriber and record audit receipt")
  void testDispatchPayloadToSubscriber() {
    WebhookSubscriptionDto productSub = WebhookSubscriptionDto.builder()
        .endpointUrl("https://api.partner.com/webhooks/catalog")
        .secretKey("sec_partner_catalog_999")
        .targetEntity("Product")
        .subscribedEvents(List.of(WebhookConstant.EVENT_ACTION_CREATED))
        .build();
    webhookDispatcherHelper.registerSubscription(productSub);

    WebhookPayloadDto<String> payload = WebhookPayloadDto.<String>builder()
        .deliveryId(UuidUtil.generateUuidV7())
        .entityName("Product")
        .eventAction(WebhookConstant.EVENT_ACTION_CREATED)
        .timestamp(Instant.now())
        .traceId("trace-test-uuidv7")
        .data("iPhone 16 Pro Max")
        .build();

    List<WebhookDeliveryReceiptDto> receipts = webhookDispatcherHelper.dispatchToSubscribers(payload);
    Assertions.assertEquals(1, receipts.size());

    WebhookDeliveryReceiptDto receipt = receipts.get(0);
    Assertions.assertEquals(WebhookConstant.DELIVERY_STATUS_SUCCESS, receipt.getStatus());
    Assertions.assertEquals(200, receipt.getHttpStatusCode());
    Assertions.assertEquals(1, webhookDispatcherHelper.getDeliveryAuditHistory().size());
  }

  @Test
  @DisplayName("Should reject invalid subscription with null or blank endpoint URL")
  void testRejectInvalidSubscriptionUrl() {
    WebhookSubscriptionDto invalidSub = WebhookSubscriptionDto.builder()
        .endpointUrl("")
        .secretKey("sec_key")
        .build();

    Assertions.assertThrows(
        WebhookDeliveryException.class,
        () -> webhookDispatcherHelper.registerSubscription(invalidSub)
    );
  }
}
