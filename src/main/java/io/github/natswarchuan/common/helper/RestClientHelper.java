package io.github.natswarchuan.common.helper;

import com.fasterxml.jackson.databind.ObjectMapper;
import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.common.constant.ReflectionBridgeConstant;
import io.github.natswarchuan.common.constant.StandardHttpStatus;
import io.github.natswarchuan.common.util.ObjectMapperFactoryUtil;
import io.github.natswarchuan.core.annotation.AutoComponent;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Objects;
import lombok.extern.slf4j.Slf4j;

/**
 * Pure Java HTTP client helper using standard {@link HttpClient} (Java 11+) with per-request
 * timeouts, interrupt-flag restoration, bounded response reading, and configurable redirect policy.
 *
 * @author NatswarChuan
 * @version 0.1.6
 * @since 2026-11-06
 */
@Slf4j
@AutoComponent
public final class RestClientHelper {

  private final HttpClient httpClient;
  private final ObjectMapper objectMapper;
  private final Duration requestTimeout;
  private final int maxResponseBytes;

  /** Initializes client with default timeouts, 5 MiB body cap, and {@code Redirect.NORMAL}. */
  public RestClientHelper(final ObjectMapper objectMapper) {
    this(
        objectMapper,
        HttpClient.Redirect.NORMAL,
        ReflectionBridgeConstant.DEFAULT_MAX_RESPONSE_BODY_BYTES);
  }

  /** Initializes client with explicit redirect policy and maximum retained response bytes. */
  public RestClientHelper(
      final ObjectMapper objectMapper,
      final HttpClient.Redirect redirectPolicy,
      final int maxResponseBytes) {
    this.httpClient =
        HttpClient.newBuilder()
            .connectTimeout(
                Duration.ofSeconds(ReflectionBridgeConstant.DEFAULT_CONNECT_TIMEOUT_SECONDS))
            .followRedirects(Objects.requireNonNullElse(redirectPolicy, HttpClient.Redirect.NORMAL))
            .build();
    this.objectMapper = ObjectMapperFactoryUtil.resolveOrDefault(objectMapper);
    this.requestTimeout =
        Duration.ofSeconds(ReflectionBridgeConstant.DEFAULT_REQUEST_TIMEOUT_SECONDS);
    this.maxResponseBytes = Math.max(CommonConstant.ONE, maxResponseBytes);
  }

  /** Executes a bounded synchronous HTTP GET request. */
  public <T> T get(final String uri, final Class<T> responseType) {
    if (Objects.isNull(uri)) {
      return null;
    }
    try {
      final HttpRequest request =
          HttpRequest.newBuilder()
              .uri(URI.create(uri))
              .timeout(this.requestTimeout)
              .header(CommonConstant.STR_ACCEPT, CommonConstant.STR_APPLICATION_JSON)
              .GET()
              .build();
      return executeBoundedJsonRequest(uri, request, responseType);
    } catch (final InterruptedException ex) {
      Thread.currentThread().interrupt();
      log.warn(ReflectionBridgeConstant.LOG_HTTP_INTERRUPTED, uri, ex.getMessage());
    } catch (final Exception ex) {
      log.warn(CommonConstant.STR_HTTP_GET_FAILED_FOR, uri, ex.getMessage(), ex);
    }
    return null;
  }

  /** Executes a bounded synchronous HTTP POST request with JSON payload. */
  public <B, T> T post(final String uri, final B body, final Class<T> responseType) {
    if (Objects.isNull(uri)) {
      return null;
    }
    try {
      final String jsonBody = objectMapper.writeValueAsString(body);
      final HttpRequest request =
          HttpRequest.newBuilder()
              .uri(URI.create(uri))
              .timeout(this.requestTimeout)
              .header(CommonConstant.STR_CONTENT_TYPE, CommonConstant.STR_APPLICATION_JSON)
              .header(CommonConstant.STR_ACCEPT, CommonConstant.STR_APPLICATION_JSON)
              .POST(HttpRequest.BodyPublishers.ofString(jsonBody))
              .build();
      return executeBoundedJsonRequest(uri, request, responseType);
    } catch (final InterruptedException ex) {
      Thread.currentThread().interrupt();
      log.warn(ReflectionBridgeConstant.LOG_HTTP_INTERRUPTED, uri, ex.getMessage());
    } catch (final Exception ex) {
      log.warn(CommonConstant.STR_HTTP_POST_FAILED_FOR, uri, ex.getMessage(), ex);
    }
    return null;
  }

  /** Sends request using a streaming handler bounded to {@code maxResponseBytes}. */
  public <T> T executeBoundedJsonRequest(
      final String uri, final HttpRequest request, final Class<T> responseType) throws Exception {
    final HttpResponse<InputStream> response =
        httpClient.send(request, HttpResponse.BodyHandlers.ofInputStream());
    try (final InputStream bodyStream = response.body()) {
      if (!isSuccessStatusCode(response.statusCode())) {
        return null;
      }
      final String boundedBody = readBoundedUtf8Body(uri, bodyStream);
      if (Objects.isNull(boundedBody)) {
        return null;
      }
      return deserializeResponseBody(boundedBody, responseType);
    }
  }

  /** Reads at most {@code maxResponseBytes} from {@code bodyStream}, returning {@code null} on overflow. */
  public String readBoundedUtf8Body(final String uri, final InputStream bodyStream)
      throws IOException {
    final ByteArrayOutputStream out = new ByteArrayOutputStream();
    final byte[] buffer = new byte[ReflectionBridgeConstant.RESPONSE_STREAM_BUFFER_BYTES];
    int total = CommonConstant.ZERO;
    int read = bodyStream.read(buffer);
    while (read != -1) {
      total = total + read;
      if (total > this.maxResponseBytes) {
        log.warn(ReflectionBridgeConstant.LOG_HTTP_BODY_TOO_LARGE, this.maxResponseBytes, uri);
        return null;
      }
      out.write(buffer, CommonConstant.ZERO, read);
      read = bodyStream.read(buffer);
    }
    return out.toString(StandardCharsets.UTF_8);
  }

  /** Checks whether an HTTP status code is in the 2xx success range. */
  public boolean isSuccessStatusCode(final int statusCode) {
    if (statusCode < StandardHttpStatus.OK.value()) {
      return false;
    }
    return statusCode < ReflectionBridgeConstant.HTTP_STATUS_REDIRECT_START;
  }

  /** Deserializes a raw HTTP response body into the requested target class. */
  public <T> T deserializeResponseBody(final String rawBody, final Class<T> responseType)
      throws Exception {
    if (responseType.equals(String.class)) {
      return responseType.cast(rawBody);
    }
    return objectMapper.readValue(rawBody, responseType);
  }

  /** Executes a synchronous HTTP DELETE request with timeout and interrupt restoration. */
  public int delete(final String uri) {
    if (Objects.isNull(uri)) {
      return StandardHttpStatus.BAD_REQUEST.value();
    }
    try {
      final HttpRequest request =
          HttpRequest.newBuilder().uri(URI.create(uri)).timeout(this.requestTimeout).DELETE().build();
      final HttpResponse<Void> response =
          httpClient.send(request, HttpResponse.BodyHandlers.discarding());
      return response.statusCode();
    } catch (final InterruptedException ex) {
      Thread.currentThread().interrupt();
      log.warn(ReflectionBridgeConstant.LOG_HTTP_INTERRUPTED, uri, ex.getMessage());
      return StandardHttpStatus.INTERNAL_SERVER_ERROR.value();
    } catch (final Exception ex) {
      log.warn(CommonConstant.STR_HTTP_DELETE_FAILED_FOR, uri, ex.getMessage(), ex);
      return StandardHttpStatus.INTERNAL_SERVER_ERROR.value();
    }
  }
}
