package io.github.natswarchuan.module.webhook.provider;

import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.common.constant.StandardHttpStatus;
import io.github.natswarchuan.core.annotation.AutoComponent;
import io.github.natswarchuan.module.webhook.constant.WebhookConstant;
import io.github.natswarchuan.module.webhook.dto.WebhookDeliveryReceiptDto;
import io.github.natswarchuan.module.webhook.dto.WebhookDispatchRequestDto;
import io.github.natswarchuan.module.webhook.util.PinnedWebhookHttpUtil;
import io.github.natswarchuan.module.webhook.util.WebhookSsrfGuardUtil;
import java.net.InetAddress;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.time.Instant;
import java.util.Objects;
import lombok.extern.slf4j.Slf4j;

/**
 * Default JDK {@link HttpClient} implementation of {@link WebhookHttpTransportProvider} enforcing
 * dispatch-time SSRF protection, disabled redirects, and bounded timeouts.
 *
 * @author NatswarChuan
 * @version 0.1.1
 * @since 2026-12-03
 */
@Slf4j
@AutoComponent
public final class JavaHttpClientWebhookTransportProvider implements WebhookHttpTransportProvider {

  private final HttpClient httpClient;

  /**
   * Production constructor enforcing strict SSRF protection against loopback/private/metadata IPs.
   */
  public JavaHttpClientWebhookTransportProvider() {
    this.httpClient =
        HttpClient.newBuilder()
            .connectTimeout(Duration.ofMillis(WebhookConstant.DEFAULT_WEBHOOK_TIMEOUT_MS))
            .followRedirects(HttpClient.Redirect.NEVER)
            .build();
  }

  @Override
  public WebhookDeliveryReceiptDto dispatchPost(final WebhookDispatchRequestDto request) {
    return dispatchPostWithLoopbackPolicy(request, false);
  }

  /**
   * Executes signed outbound HTTP POST dispatch honoring an explicit loopback policy flag.
   *
   * @param request encapsulated webhook dispatch descriptor
   * @param allowLoopback {@code true} only for controlled local loopback integration tests
   * @return delivery receipt capturing HTTP status, latency, and outcome
   */
  public WebhookDeliveryReceiptDto dispatchPostWithLoopbackPolicy(
      final WebhookDispatchRequestDto request, final boolean allowLoopback) {
    Objects.requireNonNull(request);
    final long startTime = request.getStartTimeMs();
    try {
      final InetAddress pinnedAddress =
          WebhookSsrfGuardUtil.resolveAndValidatePinnedAddress(
              request.getEndpointUrl(), allowLoopback);
      final URI targetUri = URI.create(request.getEndpointUrl().trim());
      final int statusCode =
          PinnedWebhookHttpUtil.executePinnedPost(targetUri, pinnedAddress, request);
      return mapHttpResponseToReceipt(request, statusCode, startTime);
    } catch (final Exception ex) {
      if (ex instanceof InterruptedException) {
        Thread.currentThread().interrupt();
      }
      log.warn(
          WebhookConstant.LOG_WEBHOOK_DISPATCH_ERROR,
          request.getEndpointUrl(),
          ex.getMessage(),
          ex);
      return buildErrorReceipt(request, ex.getMessage(), startTime);
    }
  }

  /**
   * Constructs signed HTTP POST request carrying standard webhook authentication headers.
   *
   * @param request dispatch descriptor
   * @return configured {@link HttpRequest}
   */
  public HttpRequest buildSignedPostRequest(final WebhookDispatchRequestDto request) {
    final String timestampHeader = resolveTimestampHeader(request.getTimestamp());
    final String sigHeader = resolveSignatureHeaderName(request.getSecretHeader());
    return HttpRequest.newBuilder()
        .uri(URI.create(request.getEndpointUrl()))
        .timeout(Duration.ofMillis(WebhookConstant.DEFAULT_WEBHOOK_TIMEOUT_MS))
        .header(CommonConstant.STR_CONTENT_TYPE, WebhookConstant.MEDIA_TYPE_JSON_UTF8)
        .header(sigHeader, request.getSignature())
        .header(WebhookConstant.HEADER_WEBHOOK_EVENT, request.getEventAction())
        .header(WebhookConstant.HEADER_WEBHOOK_DELIVERY_ID, String.valueOf(request.getDeliveryId()))
        .header(WebhookConstant.HEADER_WEBHOOK_TIMESTAMP, timestampHeader)
        .POST(HttpRequest.BodyPublishers.ofString(request.getSerializedJson()))
        .build();
  }

  /** Resolves explicit custom signature header name or default {@code X-Webhook-Signature}. */
  public String resolveSignatureHeaderName(final String customHeader) {
    if (Objects.isNull(customHeader)) {
      return WebhookConstant.HEADER_WEBHOOK_SIGNATURE;
    }
    final String trimmed = customHeader.trim();
    if (trimmed.isEmpty()) {
      return WebhookConstant.HEADER_WEBHOOK_SIGNATURE;
    }
    return trimmed;
  }

  /**
   * Formats dispatch timestamp header safely.
   *
   * @param timestamp event instant (nullable)
   * @return ISO-8601 instant string
   */
  public String resolveTimestampHeader(final Instant timestamp) {
    if (Objects.nonNull(timestamp)) {
      return timestamp.toString();
    }
    return Instant.now().toString();
  }

  /**
   * Converts HTTP response status code into a structured {@link WebhookDeliveryReceiptDto}.
   *
   * @param request dispatch descriptor
   * @param statusCode HTTP status returned by remote callback endpoint
   * @param startTime dispatch start timestamp millis
   * @return structured receipt
   */
  public WebhookDeliveryReceiptDto mapHttpResponseToReceipt(
      final WebhookDispatchRequestDto request, final int statusCode, final long startTime) {
    final long latency = Math.max(CommonConstant.ZERO_LONG, System.currentTimeMillis() - startTime);
    if (isSuccessHttpStatus(statusCode)) {
      return WebhookDeliveryReceiptDto.builder()
          .deliveryId(request.getDeliveryId())
          .endpointUrl(request.getEndpointUrl())
          .status(WebhookConstant.DELIVERY_STATUS_SUCCESS)
          .httpStatusCode(statusCode)
          .latencyMs(latency)
          .attemptCount(CommonConstant.ONE)
          .completedAt(Instant.now())
          .build();
    }
    return WebhookDeliveryReceiptDto.builder()
        .deliveryId(request.getDeliveryId())
        .endpointUrl(request.getEndpointUrl())
        .status(WebhookConstant.DELIVERY_STATUS_FAILED)
        .httpStatusCode(statusCode)
        .latencyMs(latency)
        .attemptCount(CommonConstant.ONE)
        .errorMessage(CommonConstant.HTTP_METHOD_POST + WebhookConstant.SPACE_DELIMITER + statusCode)
        .completedAt(Instant.now())
        .build();
  }

  /**
   * Checks whether HTTP status code lies within 2xx success range.
   *
   * @param statusCode HTTP status code
   * @return {@code true} if between 200 and 299
   */
  public boolean isSuccessHttpStatus(final int statusCode) {
    if (statusCode < WebhookConstant.HTTP_STATUS_SUCCESS_MIN) {
      return false;
    }
    return statusCode <= WebhookConstant.HTTP_STATUS_SUCCESS_MAX;
  }

  /**
   * Builds failure receipt when network connection, timeout, or SSRF guard blocks dispatch.
   *
   * @param request dispatch descriptor
   * @param errorMessage failure diagnostic reason
   * @param startTime dispatch start timestamp millis
   * @return failed delivery receipt
   */
  public WebhookDeliveryReceiptDto buildErrorReceipt(
      final WebhookDispatchRequestDto request, final String errorMessage, final long startTime) {
    final long latency = Math.max(CommonConstant.ZERO_LONG, System.currentTimeMillis() - startTime);
    return WebhookDeliveryReceiptDto.builder()
        .deliveryId(request.getDeliveryId())
        .endpointUrl(request.getEndpointUrl())
        .status(WebhookConstant.DELIVERY_STATUS_FAILED)
        .httpStatusCode(StandardHttpStatus.INTERNAL_SERVER_ERROR.value())
        .latencyMs(latency)
        .attemptCount(CommonConstant.ONE)
        .errorMessage(errorMessage)
        .completedAt(Instant.now())
        .build();
  }
}
