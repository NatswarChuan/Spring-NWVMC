package io.github.natswarchuan.module.integration.helper;

import io.github.natswarchuan.common.constant.BridgeConstant;
import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.common.constant.HttpHeaderConstant;
import io.github.natswarchuan.common.constant.StandardMediaType;
import io.github.natswarchuan.core.annotation.AutoComponent;
import io.github.natswarchuan.module.integration.constant.ThirdPartyIntegrationConstant;
import io.github.natswarchuan.module.integration.dto.ThirdPartyCallRequestDto;
import io.github.natswarchuan.module.integration.dto.ThirdPartyCallResponseDto;
import io.github.natswarchuan.module.integration.exception.ThirdPartyIntegrationException;
import java.io.InputStream;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import lombok.extern.slf4j.Slf4j;
import org.slf4j.MDC;

/**
 * Pure Java enterprise helper managing outbound third-party API integrations.
 *
 * <p>Supports transparent runtime delegation to Spring 6 RestClient if configured,
 * or standard Java SE {@link HttpClient} with zero compile-time Spring imports.
 *
 * @author NatswarChuan
 * @version 0.0.1
 * @since 2026-11-07
 */
@Slf4j
@AutoComponent
public final class ThirdPartyRestClientHelper {

  private final Object restClient;
  private final HttpClient httpClient;

  /**
   * Constructs ThirdPartyRestClientHelper with default Java SE HttpClient.
   */
  public ThirdPartyRestClientHelper() {
    this.restClient = null;
    this.httpClient = HttpClient.newBuilder()
        .connectTimeout(Duration.ofSeconds(ThirdPartyIntegrationConstant.DEFAULT_CONNECT_TIMEOUT_SECONDS))
        .build();
  }

  /**
   * Constructs ThirdPartyRestClientHelper with injected custom RestClient instance.
   *
   * @param restClient pre-configured RestClient instance
   */
  public ThirdPartyRestClientHelper(final Object restClient) {
    this.restClient = Objects.requireNonNull(restClient, ThirdPartyIntegrationConstant.MSG_REQUEST_REQUIRED);
    this.httpClient = HttpClient.newBuilder()
        .connectTimeout(Duration.ofSeconds(ThirdPartyIntegrationConstant.DEFAULT_CONNECT_TIMEOUT_SECONDS))
        .build();
  }

  /**
   * Dispatches an outbound HTTP call to an external partner service.
   *
   * @param request call specifications
   * @return response carrier containing status code, body, and latency
   * @throws ThirdPartyIntegrationException when network or connection fails
   */
  public ThirdPartyCallResponseDto executeOutboundCall(final ThirdPartyCallRequestDto request) {
    Objects.requireNonNull(request, ThirdPartyIntegrationConstant.MSG_REQUEST_REQUIRED);
    final String serviceName = request.getServiceName();
    final String url = request.getTargetUrl();

    log.info(ThirdPartyIntegrationConstant.LOG_OUTBOUND_CALL_START, serviceName, url);
    final long startMs = System.currentTimeMillis();

    if (Objects.nonNull(this.restClient)) {
      return executeViaRestClient(request, startMs);
    }
    return executeViaStandardHttpClient(request, startMs);
  }

  /**
   * Executes outbound call via host RestClient instance reflectively.
   *
   * @param request call specifications
   * @param startMs start timestamp
   * @return response DTO
   */
  @SuppressWarnings("unchecked")
  public ThirdPartyCallResponseDto executeViaRestClient(final ThirdPartyCallRequestDto request, final long startMs) {
    final String serviceName = request.getServiceName();
    final String url = request.getTargetUrl();
    try {
      final Class<?> httpMethodClass = Class.forName(BridgeConstant.CLASS_HTTP_METHOD);
      final Method valueOfMethod = httpMethodClass.getMethod("valueOf", String.class);
      final Object httpMethod = valueOfMethod.invoke(null, request.getHttpMethod().toUpperCase());
      final Method methodFn = restClient.getClass().getMethod("method", httpMethodClass);
      methodFn.setAccessible(true);
      Object requestSpec = methodFn.invoke(restClient, httpMethod);

      final Method uriFn = requestSpec.getClass().getMethod("uri", String.class, Object[].class);
      uriFn.setAccessible(true);
      requestSpec = uriFn.invoke(requestSpec, url, new Object[0]);

      final Class<?> mediaTypeClass = Class.forName(BridgeConstant.CLASS_MEDIA_TYPE);
      final Method parseMediaType = mediaTypeClass.getMethod("parseMediaType", String.class);
      final Object jsonMediaType = parseMediaType.invoke(null, StandardMediaType.APPLICATION_JSON);

      final Method contentTypeFn = requestSpec.getClass().getMethod("contentType", mediaTypeClass);
      contentTypeFn.setAccessible(true);
      requestSpec = contentTypeFn.invoke(requestSpec, jsonMediaType);

      final Method headerFn = requestSpec.getClass().getMethod("header", String.class, String[].class);
      headerFn.setAccessible(true);
      final String traceId = MDC.get(CommonConstant.KEY_TRACE_ID);
      if (Objects.nonNull(traceId)) {
        headerFn.invoke(requestSpec, HttpHeaderConstant.HEADER_TRACE_ID, (Object) new String[]{traceId});
      }

      if (Objects.nonNull(request.getHeaders())) {
        for (final Map.Entry<String, String> entry : request.getHeaders().entrySet()) {
          headerFn.invoke(requestSpec, entry.getKey(), (Object) new String[]{entry.getValue()});
        }
      }

      if (Objects.nonNull(request.getPayload())) {
        final Method bodyFn = requestSpec.getClass().getMethod("body", Object.class);
        bodyFn.setAccessible(true);
        requestSpec = bodyFn.invoke(requestSpec, request.getPayload());
      }

      final Class<?> exchangeFnClass = Class.forName(BridgeConstant.CLASS_REST_CLIENT_EXCHANGE_FUNCTION);
      final Object exchangeProxy = Proxy.newProxyInstance(
          exchangeFnClass.getClassLoader(),
          new Class<?>[]{exchangeFnClass},
          (proxy, method, args) -> {
            if ("exchange".equals(method.getName())) {
              final Object clientResponse = args[1];
              final Method getStatus = clientResponse.getClass().getMethod("getStatusCode");
              getStatus.setAccessible(true);
              final Object statusObj = getStatus.invoke(clientResponse);
              final Method getValue = statusObj.getClass().getMethod("value");
              getValue.setAccessible(true);
              final int statusCode = (Integer) getValue.invoke(statusObj);

              final Method getBody = clientResponse.getClass().getMethod("getBody");
              getBody.setAccessible(true);
              final InputStream bodyStream = (InputStream) getBody.invoke(clientResponse);
              final String body = new String(bodyStream.readAllBytes());

              final Method getHeaders = clientResponse.getClass().getMethod("getHeaders");
              getHeaders.setAccessible(true);
              final Map<String, List<String>> headers = (Map<String, List<String>>) getHeaders.invoke(clientResponse);
              final Map<String, String> headerMap = new HashMap<>();
              if (Objects.nonNull(headers)) {
                headers.forEach((name, values) -> {
                  if (!values.isEmpty()) {
                    headerMap.put(name, values.get(0));
                  }
                });
              }

              final long durationMs = System.currentTimeMillis() - startMs;
              log.info(ThirdPartyIntegrationConstant.LOG_OUTBOUND_CALL_SUCCESS, serviceName, durationMs);

              return ThirdPartyCallResponseDto.builder()
                  .serviceName(serviceName)
                  .statusCode(statusCode)
                  .responseBody(body)
                  .responseHeaders(headerMap)
                  .executionTimeMs(durationMs)
                  .build();
            }
            return null;
          }
      );

      final Method exchangeMethod = requestSpec.getClass().getMethod("exchange", exchangeFnClass);
      exchangeMethod.setAccessible(true);
      return (ThirdPartyCallResponseDto) exchangeMethod.invoke(requestSpec, exchangeProxy);
    } catch (final Exception ex) {
      log.error(ThirdPartyIntegrationConstant.LOG_OUTBOUND_CALL_FAILURE, serviceName, ex.getMessage());
      throw new ThirdPartyIntegrationException(serviceName, ex);
    }
  }

  /**
   * Executes outbound call via standard Java SE HttpClient.
   *
   * @param request call specifications
   * @param startMs start timestamp
   * @return response DTO
   */
  public ThirdPartyCallResponseDto executeViaStandardHttpClient(final ThirdPartyCallRequestDto request, final long startMs) {
    final String serviceName = request.getServiceName();
    final String url = request.getTargetUrl();
    try {
      final HttpRequest.Builder builder = HttpRequest.newBuilder()
          .uri(URI.create(url))
          .timeout(Duration.ofSeconds(ThirdPartyIntegrationConstant.DEFAULT_READ_TIMEOUT_SECONDS))
          .header(HttpHeaderConstant.HEADER_CONTENT_TYPE, StandardMediaType.APPLICATION_JSON);

      final String traceId = MDC.get(CommonConstant.KEY_TRACE_ID);
      if (Objects.nonNull(traceId)) {
        builder.header(HttpHeaderConstant.HEADER_TRACE_ID, traceId);
      }

      if (Objects.nonNull(request.getHeaders())) {
        for (final Map.Entry<String, String> entry : request.getHeaders().entrySet()) {
          builder.header(entry.getKey(), entry.getValue());
        }
      }

      final HttpRequest.BodyPublisher publisher = resolveBodyPublisher(request.getPayload());
      final String httpMethod = request.getHttpMethod().toUpperCase();
      builder.method(httpMethod, publisher);

      final HttpResponse<String> response = httpClient.send(builder.build(), HttpResponse.BodyHandlers.ofString());
      final int statusCode = response.statusCode();
      final String body = response.body();

      final Map<String, String> headerMap = new HashMap<>();
      response.headers().map().forEach((name, values) -> {
        if (!values.isEmpty()) {
          headerMap.put(name, values.get(0));
        }
      });

      final long durationMs = System.currentTimeMillis() - startMs;
      log.info(ThirdPartyIntegrationConstant.LOG_OUTBOUND_CALL_SUCCESS, serviceName, durationMs);

      return ThirdPartyCallResponseDto.builder()
          .serviceName(serviceName)
          .statusCode(statusCode)
          .responseBody(body)
          .responseHeaders(headerMap)
          .executionTimeMs(durationMs)
          .build();
    } catch (final Exception ex) {
      log.error(ThirdPartyIntegrationConstant.LOG_OUTBOUND_CALL_FAILURE, serviceName, ex.getMessage());
      throw new ThirdPartyIntegrationException(serviceName, ex);
    }
  }

  /**
   * Resolves BodyPublisher based on payload content.
   *
   * @param payload request body object
   * @return body publisher
   */
  public HttpRequest.BodyPublisher resolveBodyPublisher(final Object payload) {
    if (Objects.isNull(payload)) {
      return HttpRequest.BodyPublishers.noBody();
    }
    return HttpRequest.BodyPublishers.ofString(payload.toString());
  }
}
