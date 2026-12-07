package io.github.natswarchuan.module.webhook.util;

import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.common.constant.StandardHttpStatus;
import io.github.natswarchuan.module.webhook.constant.WebhookConstant;
import io.github.natswarchuan.module.webhook.dto.WebhookDeliveryReceiptDto;
import io.github.natswarchuan.module.webhook.dto.WebhookSubscriptionDto;
import io.github.natswarchuan.module.webhook.exception.WebhookDeliveryException;
import java.time.Instant;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

/**
 * Pure Java utility matching incoming entity names and event actions against webhook subscription
 * filters.
 *
 * @author NatswarChuan
 * @version 0.0.1
 * @since 2026-11-14
 */
public final class WebhookSubscriptionMatcherUtil {

  private WebhookSubscriptionMatcherUtil() {
    throw new UnsupportedOperationException(CommonConstant.MSG_UTILITY_CLASS);
  }

  /**
   * Checks whether a subscription entity filter pattern matches the target entity name.
   *
   * @param subscribedEntity registered pattern ({@code "*"} or explicit entity name)
   * @param targetEntity actual target entity name
   * @return {@code true} if the subscription matches
   */
  public static boolean matchesEntity(final String subscribedEntity, final String targetEntity) {
    if (Objects.isNull(subscribedEntity)) {
      return true;
    }
    if (subscribedEntity.equals(CommonConstant.STR_SYMBOL_15)) {
      return true;
    }
    return subscribedEntity.equalsIgnoreCase(targetEntity);
  }

  /**
   * Checks whether the event action is included in the subscription's event list.
   *
   * @param subscribedEvents list of subscribed event actions
   * @param eventAction actual event action string
   * @return {@code true} if matched
   */
  public static boolean matchesEvent(
      final List<String> subscribedEvents, final String eventAction) {
    if (Objects.isNull(subscribedEvents)) {
      return true;
    }
    if (subscribedEvents.isEmpty()) {
      return true;
    }
    for (final String event : subscribedEvents) {
      if (event.equalsIgnoreCase(eventAction)) {
        return true;
      }
    }
    return false;
  }

  /**
   * Validates webhook subscription payload structure before registration.
   *
   * @param subscription inbound subscription descriptor
   */
  public static void validateSubscriptionPayload(final WebhookSubscriptionDto subscription) {
    if (Objects.isNull(subscription)) {
      throw new WebhookDeliveryException(
          StandardHttpStatus.BAD_REQUEST,
          WebhookConstant.ERR_INVALID_ENDPOINT_URL,
          CommonConstant.STR_SUBSCRIPTION_CANNOT_BE_NULL);
    }
    if (Objects.isNull(subscription.getEndpointUrl())) {
      throw new WebhookDeliveryException(
          StandardHttpStatus.BAD_REQUEST,
          WebhookConstant.ERR_INVALID_ENDPOINT_URL,
          CommonConstant.STR_ENDPOINT_URL_CANNOT_BE_NULL);
    }
    if (subscription.getEndpointUrl().isBlank()) {
      throw new WebhookDeliveryException(
          StandardHttpStatus.BAD_REQUEST,
          WebhookConstant.ERR_INVALID_ENDPOINT_URL,
          CommonConstant.STR_ENDPOINT_URL_CANNOT_BE_BLANK);
    }
  }

  /**
   * Constructs a failed delivery receipt object with latency calculation.
   *
   * @param deliveryId unique delivery ID
   * @param endpointUrl destination URL
   * @param attempt attempt count
   * @param errorMessage error diagnostic
   * @param startTime dispatch start timestamp millis
   * @return failed delivery receipt
   */
  public static WebhookDeliveryReceiptDto buildFailedReceipt(
      final UUID deliveryId,
      final String endpointUrl,
      final int attempt,
      final String errorMessage,
      final long startTime) {
    final long latency = Math.max(CommonConstant.ZERO_LONG, System.currentTimeMillis() - startTime);
    return WebhookDeliveryReceiptDto.builder()
        .deliveryId(deliveryId)
        .endpointUrl(endpointUrl)
        .status(WebhookConstant.DELIVERY_STATUS_FAILED)
        .httpStatusCode(StandardHttpStatus.INTERNAL_SERVER_ERROR.value())
        .latencyMs(latency)
        .attemptCount(attempt)
        .errorMessage(errorMessage)
        .completedAt(Instant.now())
        .build();
  }
}

