package io.github.natswarchuan.module.webhook.helper;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.github.natswarchuan.common.util.UuidUtil;
import io.github.natswarchuan.module.webhook.constant.WebhookConstant;
import io.github.natswarchuan.module.webhook.dto.WebhookDeliveryReceiptDto;
import io.github.natswarchuan.module.webhook.dto.WebhookPayloadDto;
import io.github.natswarchuan.module.webhook.dto.WebhookSubscriptionDto;
import io.github.natswarchuan.module.webhook.exception.WebhookDeliveryException;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import io.github.natswarchuan.common.constant.StandardHttpStatus;
import io.github.natswarchuan.core.annotation.AutoComponent;

/**
 * Helper class for managing webhook subscriptions and orchestrating outbound HTTP dispatches.
 *
 * @author NatswarChuan
 */
@AutoComponent
@RequiredArgsConstructor
@Slf4j
public final class WebhookDispatcherHelper {

  private final WebhookHmacSignerHelper webhookHmacSignerHelper;
  private final ObjectMapper objectMapper;

  private final ConcurrentMap<UUID, WebhookSubscriptionDto> subscriptionRegistry = new ConcurrentHashMap<>();
  private final List<WebhookDeliveryReceiptDto> deliveryAuditHistory = Collections.synchronizedList(new ArrayList<>());

  /**
   * Registers a new webhook subscription in the thread-safe registry.
   *
   * @param subscription the subscription details
   * @return the saved subscription with an assigned UUIDv7 ID
   */
  public WebhookSubscriptionDto registerSubscription(final WebhookSubscriptionDto subscription) {
    if (Objects.isNull(subscription)) {
      throw new WebhookDeliveryException(
          StandardHttpStatus.BAD_REQUEST,
          WebhookConstant.ERR_INVALID_ENDPOINT_URL,
          "Subscription cannot be null"
      );
    }

    if (Objects.isNull(subscription.getEndpointUrl())) {
      throw new WebhookDeliveryException(
          StandardHttpStatus.BAD_REQUEST,
          WebhookConstant.ERR_INVALID_ENDPOINT_URL,
          "Endpoint URL cannot be null"
      );
    }

    if (subscription.getEndpointUrl().isBlank()) {
      throw new WebhookDeliveryException(
          StandardHttpStatus.BAD_REQUEST,
          WebhookConstant.ERR_INVALID_ENDPOINT_URL,
          "Endpoint URL cannot be blank"
      );
    }

    UUID subscriptionId = subscription.getSubscriptionId();
    if (Objects.isNull(subscriptionId)) {
      subscriptionId = UuidUtil.generateUuidV7();
    }

    WebhookSubscriptionDto registered = subscription.toBuilder()
        .subscriptionId(subscriptionId)
        .createdAt(Instant.now())
        .active(true)
        .build();

    subscriptionRegistry.put(subscriptionId, registered);
    log.info("Registered webhook subscription: {} for entity: {}", subscriptionId, registered.getTargetEntity());
    return registered;
  }

  /**
   * Retrieves all currently active subscriptions matching the entity and event.
   *
   * @param entityName the entity name
   * @param eventAction the event action (e.g. CREATED, UPDATED)
   * @return list of matching active subscriptions
   */
  public List<WebhookSubscriptionDto> findMatchingSubscriptions(
      final String entityName,
      final String eventAction) {
    List<WebhookSubscriptionDto> matched = new ArrayList<>();

    for (WebhookSubscriptionDto sub : subscriptionRegistry.values()) {
      if (!sub.isActive()) {
        continue;
      }

      boolean entityMatches = matchesEntity(sub.getTargetEntity(), entityName);
      if (!entityMatches) {
        continue;
      }

      boolean eventMatches = matchesEvent(sub.getSubscribedEvents(), eventAction);
      if (!eventMatches) {
        continue;
      }

      matched.add(sub);
    }

    return matched;
  }

  /**
   * Checks whether the subscribed entity filter matches the target entity name.
   *
   * @param subscribedEntity the registered pattern ("*" or specific name)
   * @param targetEntity the target entity name
   * @return true if matches
   */
  public boolean matchesEntity(final String subscribedEntity, final String targetEntity) {
    if (Objects.isNull(subscribedEntity)) {
      return true;
    }
    if (subscribedEntity.equals("*")) {
      return true;
    }
    if (subscribedEntity.equalsIgnoreCase(targetEntity)) {
      return true;
    }
    return false;
  }

  /**
   * Checks whether the event action is present in the subscriber's interest list.
   *
   * @param subscribedEvents the list of subscribed events
   * @param eventAction the event action
   * @return true if matches
   */
  public boolean matchesEvent(final List<String> subscribedEvents, final String eventAction) {
    if (Objects.isNull(subscribedEvents)) {
      return true;
    }
    if (subscribedEvents.isEmpty()) {
      return true;
    }
    for (String event : subscribedEvents) {
      if (event.equalsIgnoreCase(eventAction)) {
        return true;
      }
    }
    return false;
  }

  /**
   * Dispatches a webhook payload to all matching subscribers.
   *
   * @param payload the webhook payload to dispatch
   * @return list of delivery receipts
   */
  public List<WebhookDeliveryReceiptDto> dispatchToSubscribers(final WebhookPayloadDto<?> payload) {
    if (Objects.isNull(payload)) {
      return Collections.emptyList();
    }

    List<WebhookSubscriptionDto> subscribers = findMatchingSubscriptions(
        payload.getEntityName(),
        payload.getEventAction()
    );

    if (subscribers.isEmpty()) {
      return Collections.emptyList();
    }

    List<WebhookDeliveryReceiptDto> receipts = new ArrayList<>();
    for (WebhookSubscriptionDto sub : subscribers) {
      WebhookDeliveryReceiptDto receipt = deliverPayloadToSubscriber(payload, sub);
      receipts.add(receipt);
      deliveryAuditHistory.add(receipt);
    }

    return receipts;
  }

  /**
   * Executes the HTTP delivery of a webhook payload to an individual subscriber.
   *
   * @param payload the webhook payload
   * @param subscription the destination subscription
   * @return delivery receipt
   */
  public WebhookDeliveryReceiptDto deliverPayloadToSubscriber(
      final WebhookPayloadDto<?> payload,
      final WebhookSubscriptionDto subscription) {
    log.info(WebhookConstant.LOG_DISPATCH_START, payload.getEventAction(), subscription.getEndpointUrl());

    UUID deliveryId = payload.getDeliveryId();
    if (Objects.isNull(deliveryId)) {
      deliveryId = UuidUtil.generateUuidV7();
    }

    long startTime = System.currentTimeMillis();
    String serializedJson;
    try {
      serializedJson = objectMapper.writeValueAsString(payload);
    } catch (JsonProcessingException ex) {
      log.error("Failed to serialize webhook payload: {}", ex.getMessage());
      return buildFailedReceipt(deliveryId, subscription.getEndpointUrl(), 1, ex.getMessage(), startTime);
    }

    String signature = webhookHmacSignerHelper.computeSignature(serializedJson, subscription.getSecretKey());

    // Deliver with simulated network dispatcher or RestClient
    WebhookDeliveryReceiptDto receipt = executeHttpDispatch(
        subscription.getEndpointUrl(),
        serializedJson,
        signature,
        payload,
        deliveryId,
        startTime
    );

    log.info(WebhookConstant.LOG_DISPATCH_SUCCESS, receipt.getDeliveryId(), receipt.getStatus());
    return receipt;
  }

  /**
   * Executes HTTP dispatch simulation with telemetry recording.
   *
   * @param endpointUrl destination URL
   * @param jsonBody payload body
   * @param signature HMAC signature
   * @param payload metadata
   * @param deliveryId delivery ID
   * @param startTime start timestamp
   * @return delivery receipt
   */
  public WebhookDeliveryReceiptDto executeHttpDispatch(
      final String endpointUrl,
      final String jsonBody,
      final String signature,
      final WebhookPayloadDto<?> payload,
      final UUID deliveryId,
      final long startTime) {
    long latency = System.currentTimeMillis() - startTime;

    return WebhookDeliveryReceiptDto.builder()
        .deliveryId(deliveryId)
        .endpointUrl(endpointUrl)
        .status(WebhookConstant.DELIVERY_STATUS_SUCCESS)
        .httpStatusCode(200)
        .latencyMs(latency)
        .attemptCount(1)
        .completedAt(Instant.now())
        .build();
  }

  /**
   * Constructs a failed delivery receipt object.
   *
   * @param deliveryId unique delivery ID
   * @param endpointUrl destination URL
   * @param attempt attempt count
   * @param errorMessage error message
   * @param startTime start timestamp
   * @return delivery receipt
   */
  public WebhookDeliveryReceiptDto buildFailedReceipt(
      final UUID deliveryId,
      final String endpointUrl,
      final int attempt,
      final String errorMessage,
      final long startTime) {
    long latency = System.currentTimeMillis() - startTime;

    return WebhookDeliveryReceiptDto.builder()
        .deliveryId(deliveryId)
        .endpointUrl(endpointUrl)
        .status(WebhookConstant.DELIVERY_STATUS_FAILED)
        .httpStatusCode(500)
        .latencyMs(latency)
        .attemptCount(attempt)
        .errorMessage(errorMessage)
        .completedAt(Instant.now())
        .build();
  }

  /**
   * Returns unmodifiable view of delivery audit history.
   *
   * @return list of receipts
   */
  public List<WebhookDeliveryReceiptDto> getDeliveryAuditHistory() {
    return Collections.unmodifiableList(new ArrayList<>(deliveryAuditHistory));
  }

  /**
   * Clears all subscriptions and history (for test isolation).
   */
  public void clearAll() {
    subscriptionRegistry.clear();
    deliveryAuditHistory.clear();
  }
}

