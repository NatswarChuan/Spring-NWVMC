package io.github.natswarchuan.module.webhook.helper;


import io.github.natswarchuan.common.constant.CommonConstant;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.github.natswarchuan.common.util.UuidUtil;
import io.github.natswarchuan.module.webhook.constant.WebhookConstant;
import io.github.natswarchuan.module.webhook.dto.WebhookDeliveryReceiptDto;
import io.github.natswarchuan.module.webhook.dto.WebhookDispatchRequestDto;
import io.github.natswarchuan.module.webhook.dto.WebhookFailureContextDto;
import io.github.natswarchuan.module.webhook.dto.WebhookPayloadDto;
import io.github.natswarchuan.module.webhook.dto.WebhookSubscriptionDto;
import io.github.natswarchuan.module.webhook.provider.JavaHttpClientWebhookTransportProvider;
import io.github.natswarchuan.module.webhook.provider.WebhookHttpTransportProvider;
import io.github.natswarchuan.module.webhook.util.WebhookAuditDequeUtil;
import io.github.natswarchuan.module.webhook.util.WebhookSsrfGuardUtil;
import io.github.natswarchuan.module.webhook.util.WebhookSubscriptionMatcherUtil;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Deque;
import java.util.List;
import java.util.Objects;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentLinkedDeque;
import java.util.concurrent.ConcurrentMap;
import lombok.extern.slf4j.Slf4j;
import io.github.natswarchuan.core.annotation.AutoComponent;

/**
 * Helper class for managing webhook subscriptions and orchestrating outbound HTTP dispatches.
 *
 * @author NatswarChuan
 */
@AutoComponent
@Slf4j
public final class WebhookDispatcherHelper {

  private final WebhookHmacSignerHelper webhookHmacSignerHelper;
  private final ObjectMapper objectMapper;
  private final WebhookHttpTransportProvider webhookHttpTransportProvider;

  private final ConcurrentMap<UUID, WebhookSubscriptionDto> subscriptionRegistry = new ConcurrentHashMap<>();
  private final Deque<WebhookDeliveryReceiptDto> deliveryAuditHistory = new ConcurrentLinkedDeque<>();
  private final java.util.concurrent.Semaphore dispatchPermits =
      new java.util.concurrent.Semaphore(WebhookConstant.MAX_CONCURRENT_WEBHOOK_DISPATCHES);

  /**
   * Backward-compatible two-argument constructor wiring the default JDK HTTP transport provider.
   *
   * @param webhookHmacSignerHelper HMAC signature signer helper
   * @param objectMapper JSON object mapper
   */
  public WebhookDispatcherHelper(
      final WebhookHmacSignerHelper webhookHmacSignerHelper, final ObjectMapper objectMapper) {
    this(webhookHmacSignerHelper, objectMapper, new JavaHttpClientWebhookTransportProvider());
  }

  /**
   * Primary dependency-injection constructor injecting the pluggable {@link
   * WebhookHttpTransportProvider} SPI.
   *
   * @param webhookHmacSignerHelper HMAC signature signer helper
   * @param objectMapper JSON object mapper
   * @param webhookHttpTransportProvider outbound HTTP transport provider
   */
  public WebhookDispatcherHelper(
      final WebhookHmacSignerHelper webhookHmacSignerHelper,
      final ObjectMapper objectMapper,
      final WebhookHttpTransportProvider webhookHttpTransportProvider) {
    this.webhookHmacSignerHelper = webhookHmacSignerHelper;
    this.objectMapper = objectMapper;
    if (Objects.isNull(webhookHttpTransportProvider)) {
      this.webhookHttpTransportProvider = new JavaHttpClientWebhookTransportProvider();
    } else {
      this.webhookHttpTransportProvider = webhookHttpTransportProvider;
    }
  }

  /** Registers a new webhook subscription in the thread-safe registry. */
  public WebhookSubscriptionDto registerSubscription(final WebhookSubscriptionDto subscription) {
    WebhookSubscriptionMatcherUtil.validateSubscriptionPayload(subscription);
    WebhookSsrfGuardUtil.validateRegistrationEndpoint(subscription.getEndpointUrl(), false);
    if (subscriptionRegistry.size() >= WebhookConstant.MAX_SUBSCRIPTIONS) {
      throw new io.github.natswarchuan.module.webhook.exception.WebhookDeliveryException(
          io.github.natswarchuan.common.constant.StandardHttpStatus.TOO_MANY_REQUESTS,
          WebhookConstant.ERR_WEBHOOK_DELIVERY_FAILED,
          WebhookConstant.ERR_WEBHOOK_REGISTRY_FULL);
    }
    UUID subscriptionId = subscription.getSubscriptionId();
    if (Objects.isNull(subscriptionId)) {
      subscriptionId = UuidUtil.generateUuidV7();
    }
    final WebhookSubscriptionDto registered = subscription.toBuilder()
        .subscriptionId(subscriptionId).createdAt(Instant.now()).active(true).build();
    subscriptionRegistry.put(subscriptionId, registered);
    log.info(CommonConstant.STR_REGISTERED_WEBHOOK_SUBSCRIPTION_FOR, subscriptionId, registered.getTargetEntity());
    return registered;
  }
  /** Retrieves all active subscriptions matching the entity and event. */
  public List<WebhookSubscriptionDto> findMatchingSubscriptions(
      final String entityName, final String eventAction) {
    final List<WebhookSubscriptionDto> matched = new ArrayList<>();
    for (final WebhookSubscriptionDto sub : subscriptionRegistry.values()) {
      if (!sub.isActive()) {
        continue;
      }
      if (!matchesEntity(sub.getTargetEntity(), entityName)) {
        continue;
      }
      if (!matchesEvent(sub.getSubscribedEvents(), eventAction)) {
        continue;
      }
      matched.add(sub);
    }
    return matched;
  }
  /** Checks whether the subscribed entity filter matches the target entity name. */
  public boolean matchesEntity(final String subscribedEntity, final String targetEntity) {
    return WebhookSubscriptionMatcherUtil.matchesEntity(subscribedEntity, targetEntity);
  }
  /** Checks whether the event action is present in the subscriber's interest list. */
  public boolean matchesEvent(final List<String> subscribedEvents, final String eventAction) {
    return WebhookSubscriptionMatcherUtil.matchesEvent(subscribedEvents, eventAction);
  }
  /** Dispatches a webhook payload to all matching subscribers. */
  public List<WebhookDeliveryReceiptDto> dispatchToSubscribers(final WebhookPayloadDto<?> payload) {
    if (Objects.isNull(payload)) {
      return Collections.emptyList();
    }
    final List<WebhookSubscriptionDto> subscribers =
        findMatchingSubscriptions(payload.getEntityName(), payload.getEventAction());
    if (subscribers.isEmpty()) {
      return Collections.emptyList();
    }
    final List<WebhookDeliveryReceiptDto> receipts = new ArrayList<>();
    for (final WebhookSubscriptionDto sub : subscribers) {
      receipts.add(dispatchWithConcurrencyCap(payload, sub));
    }
    return receipts;
  }

  /** Acquires a bounded dispatch permit before delivering outbound webhook traffic. */
  public WebhookDeliveryReceiptDto dispatchWithConcurrencyCap(
      final WebhookPayloadDto<?> payload, final WebhookSubscriptionDto sub) {
    final long startTime = System.currentTimeMillis();
    final UUID deliveryId = resolveDeliveryId(payload);
    boolean permitAcquired = false;
    try {
      permitAcquired =
          dispatchPermits.tryAcquire(
              WebhookConstant.PERMIT_TIMEOUT_SECONDS, java.util.concurrent.TimeUnit.SECONDS);
      if (!permitAcquired) {
        final WebhookDeliveryReceiptDto saturated =
            buildFailedReceipt(
                WebhookFailureContextDto.builder()
                    .deliveryId(deliveryId)
                    .endpointUrl(sub.getEndpointUrl())
                    .attempt(CommonConstant.ONE)
                    .errorMessage(WebhookConstant.ERR_WEBHOOK_PERMIT_TIMEOUT)
                    .startTime(startTime)
                    .build());
        WebhookAuditDequeUtil.offerBoundedReceipt(deliveryAuditHistory, saturated);
        return saturated;
      }
      final WebhookDeliveryReceiptDto receipt = deliverPayloadToSubscriber(payload, sub);
      WebhookAuditDequeUtil.offerBoundedReceipt(deliveryAuditHistory, receipt);
      return receipt;
    } catch (final InterruptedException ex) {
      Thread.currentThread().interrupt();
      final WebhookDeliveryReceiptDto failed =
          buildFailedReceipt(
              WebhookFailureContextDto.builder()
                  .deliveryId(deliveryId)
                  .endpointUrl(sub.getEndpointUrl())
                  .attempt(CommonConstant.ONE)
                  .errorMessage(ex.getMessage())
                  .startTime(startTime)
                  .build());
      WebhookAuditDequeUtil.offerBoundedReceipt(deliveryAuditHistory, failed);
      return failed;
    } finally {
      if (permitAcquired) {
        dispatchPermits.release();
      }
    }
  }

  /** Returns payload delivery ID or generates a fresh UUIDv7 correlation identifier. */
  public UUID resolveDeliveryId(final WebhookPayloadDto<?> payload) {
    if (Objects.nonNull(payload.getDeliveryId())) {
      return payload.getDeliveryId();
    }
    return UuidUtil.generateUuidV7();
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
    log.debug(WebhookConstant.LOG_DISPATCH_START, payload.getEventAction(), subscription.getEndpointUrl());
    UUID deliveryId = payload.getDeliveryId();
    if (Objects.isNull(deliveryId)) {
      deliveryId = UuidUtil.generateUuidV7();
    }
    final long startTime = System.currentTimeMillis();
    final String serializedJson;
    try {
      serializedJson = objectMapper.writeValueAsString(payload);
    } catch (JsonProcessingException ex) {
      log.error(CommonConstant.STR_FAILED_TO_SERIALIZE_WEBHOOK_PAYLOAD, ex.getMessage(), ex);
      return buildFailedReceipt(WebhookFailureContextDto.builder()
          .deliveryId(deliveryId).endpointUrl(subscription.getEndpointUrl())
          .attempt(CommonConstant.ONE).errorMessage(ex.getMessage()).startTime(startTime).build());
    }
    final WebhookDispatchRequestDto requestDto =
        buildWebhookDispatchRequest(payload, subscription, serializedJson).toBuilder()
            .deliveryId(deliveryId).startTimeMs(startTime).build();
    final WebhookDeliveryReceiptDto receipt = executeHttpDispatch(requestDto);
    log.debug(WebhookConstant.LOG_DISPATCH_SUCCESS, receipt.getDeliveryId(), receipt.getStatus());
    return receipt;
  }

  /** Builds a signed {@link WebhookDispatchRequestDto} ready for HTTP transport dispatch. */
  public WebhookDispatchRequestDto buildWebhookDispatchRequest(
      final WebhookPayloadDto<?> payload,
      final WebhookSubscriptionDto subscription,
      final String serializedJson) {
    final String signature =
        webhookHmacSignerHelper.computeSignature(serializedJson, subscription.getSecretKey());
    return WebhookDispatchRequestDto.builder()
        .endpointUrl(subscription.getEndpointUrl())
        .eventAction(payload.getEventAction())
        .timestamp(payload.getTimestamp())
        .serializedJson(serializedJson)
        .signature(signature)
        .secretHeader(payload.getSecretHeader())
        .build();
  }

  /**
   * Executes HTTP dispatch through the configured {@link WebhookHttpTransportProvider}.
   *
   * @param requestDto prepared webhook dispatch request DTO
   * @return delivery receipt
   */
  public WebhookDeliveryReceiptDto executeHttpDispatch(final WebhookDispatchRequestDto requestDto) {
    return webhookHttpTransportProvider.dispatchPost(requestDto);
  }

  /** Constructs a failed delivery receipt object. */
  public WebhookDeliveryReceiptDto buildFailedReceipt(final WebhookFailureContextDto context) {
    return WebhookSubscriptionMatcherUtil.buildFailedReceipt(context);
  }

  /** Returns unmodifiable view of delivery audit history. */
  public List<WebhookDeliveryReceiptDto> getDeliveryAuditHistory() {
    return Collections.unmodifiableList(new ArrayList<>(deliveryAuditHistory));
  }

  /** Clears all subscriptions and history (for test isolation). */
  public void clearAll() {
    subscriptionRegistry.clear();
    deliveryAuditHistory.clear();
  }
}

