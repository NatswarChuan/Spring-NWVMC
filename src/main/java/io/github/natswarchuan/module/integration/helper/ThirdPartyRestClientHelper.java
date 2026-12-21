package io.github.natswarchuan.module.integration.helper;

import com.fasterxml.jackson.databind.ObjectMapper;
import io.github.natswarchuan.common.constant.BridgeConstant;
import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.common.constant.HttpHeaderConstant;
import io.github.natswarchuan.common.constant.StandardMediaTypeConstant;
import io.github.natswarchuan.common.util.ReflectionMetadataCacheUtil;
import io.github.natswarchuan.common.util.W3cTraceContextUtil;
import io.github.natswarchuan.core.annotation.AutoComponent;
import io.github.natswarchuan.module.integration.constant.ThirdPartyIntegrationConstant;
import io.github.natswarchuan.module.integration.dto.ThirdPartyCallRequestDto;
import io.github.natswarchuan.module.integration.dto.ThirdPartyCallResponseDto;
import io.github.natswarchuan.module.integration.exception.ThirdPartyIntegrationException;
import io.github.natswarchuan.module.integration.handler.RestClientExchangeInvocationHandler;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.HashMap;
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
  @SuppressWarnings(CommonConstant.SUPPRESS_UNCHECKED)
  public ThirdPartyCallResponseDto executeViaRestClient(final ThirdPartyCallRequestDto request, final long startMs) {
    final String serviceName = request.getServiceName();
    final String url = request.getTargetUrl();
    try {
      final Class<?> httpMethodClass =
          ReflectionMetadataCacheUtil.resolveClass(BridgeConstant.CLASS_HTTP_METHOD);
      final Method valueOfMethod = ReflectionMetadataCacheUtil.resolveMethod(
          httpMethodClass, CommonConstant.STR_VALUE_OF, String.class);
      final Object httpMethod = valueOfMethod.invoke(null, request.getHttpMethod().toUpperCase());
      final Method methodFn = ReflectionMetadataCacheUtil.resolveMethod(
          restClient.getClass(), CommonConstant.FIELD_METHOD, httpMethodClass);
      methodFn.trySetAccessible();
      Object requestSpec = methodFn.invoke(restClient, httpMethod);

      final Method uriFn = ReflectionMetadataCacheUtil.resolveMethod(
          requestSpec.getClass(), CommonConstant.STR_URI, String.class, Object[].class);
      uriFn.trySetAccessible();
      requestSpec = uriFn.invoke(requestSpec, url, new Object[CommonConstant.ZERO]);

      final Class<?> mediaTypeClass =
          ReflectionMetadataCacheUtil.resolveClass(BridgeConstant.CLASS_MEDIA_TYPE);
      final Method parseMediaType = ReflectionMetadataCacheUtil.resolveMethod(
          mediaTypeClass, CommonConstant.STR_PARSE_MEDIA_TYPE, String.class);
      final Object jsonMediaType = parseMediaType.invoke(null, StandardMediaTypeConstant.APPLICATION_JSON);

      final Method contentTypeFn = ReflectionMetadataCacheUtil.resolveMethod(
          requestSpec.getClass(), CommonConstant.STR_CONTENT_TYPE_2, mediaTypeClass);
      contentTypeFn.trySetAccessible();
      requestSpec = contentTypeFn.invoke(requestSpec, jsonMediaType);

      final Method headerFn = ReflectionMetadataCacheUtil.resolveMethod(
          requestSpec.getClass(), CommonConstant.STR_HEADER, String.class, String[].class);
      headerFn.trySetAccessible();
      final Map<String, String> mergedHeaders = buildOutboundHeaders(request);
      for (final Map.Entry<String, String> entry : mergedHeaders.entrySet()) {
        headerFn.invoke(requestSpec, entry.getKey(), (Object) new String[] {entry.getValue()});
      }

      if (Objects.nonNull(request.getPayload())) {
        final Method bodyFn = ReflectionMetadataCacheUtil.resolveMethod(
            requestSpec.getClass(), CommonConstant.STR_BODY, Object.class);
        bodyFn.trySetAccessible();
        requestSpec = bodyFn.invoke(requestSpec, request.getPayload());
      }

      final Class<?> exchangeFnClass =
          ReflectionMetadataCacheUtil.resolveClass(BridgeConstant.CLASS_REST_CLIENT_EXCHANGE_FUNCTION);
      final Object exchangeProxy = Proxy.newProxyInstance(
          exchangeFnClass.getClassLoader(),
          new Class<?>[]{exchangeFnClass},
          new RestClientExchangeInvocationHandler(serviceName, startMs)
      );

      final Method exchangeMethod = ReflectionMetadataCacheUtil.resolveMethod(
          requestSpec.getClass(), CommonConstant.STR_EXCHANGE, exchangeFnClass);
      exchangeMethod.trySetAccessible();
      return (ThirdPartyCallResponseDto) exchangeMethod.invoke(requestSpec, exchangeProxy);
    } catch (final Exception ex) {
      if (ex instanceof InterruptedException) {
        Thread.currentThread().interrupt();
      }
      log.error(
          ThirdPartyIntegrationConstant.LOG_OUTBOUND_CALL_FAILURE,
          serviceName,
          ex.getMessage(),
          ex);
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
          .header(HttpHeaderConstant.HEADER_CONTENT_TYPE, StandardMediaTypeConstant.APPLICATION_JSON);

      final Map<String, String> mergedHeaders = buildOutboundHeaders(request);
      for (final Map.Entry<String, String> entry : mergedHeaders.entrySet()) {
        builder.header(entry.getKey(), entry.getValue());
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
          headerMap.put(name, values.get(CommonConstant.ZERO));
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
      if (ex instanceof InterruptedException) {
        Thread.currentThread().interrupt();
      }
      log.error(
          ThirdPartyIntegrationConstant.LOG_OUTBOUND_CALL_FAILURE,
          serviceName,
          ex.getMessage(),
          ex);
      throw new ThirdPartyIntegrationException(serviceName, ex);
    }
  }

  /**
   * Builds outbound HTTP headers merging trace correlation ({@code X-Request-ID}, W3C {@code
   * traceparent}, and {@code tracestate}) with caller-supplied headers.
   *
   * @param request outbound request descriptor
   * @return merged HTTP header map
   */
  public Map<String, String> buildOutboundHeaders(final ThirdPartyCallRequestDto request) {
    final Map<String, String> headers = new HashMap<>();
    final String traceId = MDC.get(CommonConstant.KEY_TRACE_ID);
    if (Objects.nonNull(traceId)) {
      headers.put(HttpHeaderConstant.HEADER_TRACE_ID, traceId);
    }
    final String traceparent = W3cTraceContextUtil.buildTraceparentFromMdc();
    if (Objects.nonNull(traceparent)) {
      headers.put(HttpHeaderConstant.HEADER_W3C_TRACEPARENT, traceparent);
    }
    final String tracestate = MDC.get(HttpHeaderConstant.HEADER_W3C_TRACESTATE);
    if (Objects.nonNull(tracestate)) {
      headers.put(HttpHeaderConstant.HEADER_W3C_TRACESTATE, tracestate);
    }
    if (Objects.nonNull(request.getHeaders())) {
      headers.putAll(request.getHeaders());
    }
    return headers;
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
    if (payload instanceof String textPayload) {
      return HttpRequest.BodyPublishers.ofString(textPayload);
    }
    try {
      final ObjectMapper mapper = new ObjectMapper().findAndRegisterModules();
      return HttpRequest.BodyPublishers.ofString(mapper.writeValueAsString(payload));
    } catch (final Exception ex) {
      return HttpRequest.BodyPublishers.ofString(payload.toString());
    }
  }
}
