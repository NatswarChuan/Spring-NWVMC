package io.github.natswarchuan.common.helper;


import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.common.constant.ReflectionBridgeConstant;
import io.github.natswarchuan.common.constant.StandardHttpStatus;
import io.github.natswarchuan.common.util.ObjectMapperFactoryUtil;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.github.natswarchuan.core.annotation.AutoComponent;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.Objects;
import lombok.extern.slf4j.Slf4j;

/**
 * Pure Java HTTP client helper using standard {@link HttpClient} (Java 11+).
 *
 * <p>Replaces Spring 6 {@code RestClient} with zero compile-time Spring dependencies,
 * supporting HTTP/1.1 and HTTP/2 natively across all Java runtimes.
 *
 * @author NatswarChuan
 * @version 0.0.1
 * @since 2026-11-06
 */
@Slf4j
@AutoComponent
public final class RestClientHelper {

  private final HttpClient httpClient;
  private final ObjectMapper objectMapper;

  /**
   * Initializes pure Java HTTP client with injected ObjectMapper or cached ISO-8601 fallback.
   *
   * @param objectMapper Jackson serializer
   */
  public RestClientHelper(final ObjectMapper objectMapper) {
    this.httpClient = HttpClient.newBuilder()
        .connectTimeout(Duration.ofSeconds(ReflectionBridgeConstant.DEFAULT_CONNECT_TIMEOUT_SECONDS))
        .followRedirects(HttpClient.Redirect.NORMAL)
        .build();
    this.objectMapper = ObjectMapperFactoryUtil.resolveOrDefault(objectMapper);
  }

  /**
   * Executes a synchronous HTTP GET request.
   *
   * @param <T> return data type
   * @param uri target URI address
   * @param responseType target class of result payload
   * @return deserialized payload or null
   */
  public <T> T get(final String uri, final Class<T> responseType) {
    if (Objects.isNull(uri)) {
      return null;
    }
    try {
      final HttpRequest request = HttpRequest.newBuilder()
          .uri(URI.create(uri))
          .header(CommonConstant.STR_ACCEPT, CommonConstant.STR_APPLICATION_JSON)
          .GET()
          .build();
      final HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
      if (isSuccessStatusCode(response.statusCode())) {
        return deserializeResponseBody(response.body(), responseType);
      }
    } catch (final Exception ex) {
      log.warn(CommonConstant.STR_HTTP_GET_FAILED_FOR, uri, ex.getMessage(), ex);
    }
    return null;
  }

  /**
   * Executes a synchronous HTTP POST request with JSON payload.
   *
   * @param <B> request body data type
   * @param <T> response payload type
   * @param uri target URI address
   * @param body request body payload
   * @param responseType target class of result payload
   * @return deserialized payload or null
   */
  public <B, T> T post(final String uri, final B body, final Class<T> responseType) {
    if (Objects.isNull(uri)) {
      return null;
    }
    try {
      final String jsonBody = objectMapper.writeValueAsString(body);
      final HttpRequest request = HttpRequest.newBuilder()
          .uri(URI.create(uri))
          .header(CommonConstant.STR_CONTENT_TYPE, CommonConstant.STR_APPLICATION_JSON)
          .header(CommonConstant.STR_ACCEPT, CommonConstant.STR_APPLICATION_JSON)
          .POST(HttpRequest.BodyPublishers.ofString(jsonBody))
          .build();
      final HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
      if (isSuccessStatusCode(response.statusCode())) {
        return deserializeResponseBody(response.body(), responseType);
      }
    } catch (final Exception ex) {
      log.warn(CommonConstant.STR_HTTP_POST_FAILED_FOR, uri, ex.getMessage(), ex);
    }
    return null;
  }

  /**
   * Checks whether an HTTP status code is in the 2xx success range.
   *
   * @param statusCode HTTP status code
   * @return true if {@code 200 <= statusCode < 300}
   */
  public boolean isSuccessStatusCode(final int statusCode) {
    if (statusCode < StandardHttpStatus.OK.value()) {
      return false;
    }
    return statusCode < ReflectionBridgeConstant.HTTP_STATUS_REDIRECT_START;
  }

  /**
   * Deserializes a raw HTTP response body into the requested target class.
   *
   * @param <T> target response type
   * @param rawBody raw string body
   * @param responseType target class
   * @return deserialized instance
   * @throws Exception if JSON deserialization fails
   */
  public <T> T deserializeResponseBody(final String rawBody, final Class<T> responseType)
      throws Exception {
    if (responseType.equals(String.class)) {
      return responseType.cast(rawBody);
    }
    return objectMapper.readValue(rawBody, responseType);
  }

  /**
   * Executes an HTTP DELETE request.
   *
   * @param uri target URI address
   * @return HTTP status code
   */
  public int delete(final String uri) {
    if (Objects.isNull(uri)) {
      return StandardHttpStatus.BAD_REQUEST.value();
    }
    try {
      final HttpRequest request = HttpRequest.newBuilder()
          .uri(URI.create(uri))
          .DELETE()
          .build();
      final HttpResponse<Void> response = httpClient.send(request, HttpResponse.BodyHandlers.discarding());
      return response.statusCode();
    } catch (final Exception ex) {
      log.warn(CommonConstant.STR_HTTP_DELETE_FAILED_FOR, uri, ex.getMessage(), ex);
      return StandardHttpStatus.INTERNAL_SERVER_ERROR.value();
    }
  }
}
