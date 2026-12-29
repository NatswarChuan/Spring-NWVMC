package io.github.natswarchuan.module.integration.helper;

import com.fasterxml.jackson.databind.ObjectMapper;
import io.github.natswarchuan.common.constant.BridgeConstant;
import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.common.constant.HttpHeaderConstant;
import io.github.natswarchuan.common.constant.StandardMediaTypeConstant;
import io.github.natswarchuan.common.util.ReflectionMetadataCacheUtil;
import io.github.natswarchuan.common.util.W3cTraceContextUtil;
import io.github.natswarchuan.core.annotation.AutoComponent;
import io.github.natswarchuan.core.bridge.RuntimeContext;
import io.github.natswarchuan.module.integration.constant.ThirdPartyIntegrationConstant;
import io.github.natswarchuan.module.integration.dto.ThirdPartyCallRequestDto;
import io.github.natswarchuan.module.integration.dto.ThirdPartyCallResponseDto;
import io.github.natswarchuan.module.integration.exception.ThirdPartyIntegrationException;
import io.github.natswarchuan.module.integration.handler.RestClientExchangeInvocationHandler;
import io.github.natswarchuan.module.integration.util.ThirdPartyRestClientBridgeUtil;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import lombok.extern.slf4j.Slf4j;
import org.slf4j.MDC;

/**
 * Pure Java enterprise helper managing outbound third-party API integrations with shared {@link
 * ObjectMapper}, lazy host {@code RestClient} delegation, explicit timeouts, and no redirects.
 *
 * @author NatswarChuan
 * @version 0.1.5
 * @since 2026-11-07
 */
@Slf4j
@AutoComponent
public final class ThirdPartyRestClientHelper {

  private final Object restClient;
  private final RuntimeContext runtimeContext;
  private final ObjectMapper objectMapper;
  private volatile Object lazyResolvedRestClient;
  private volatile ObjectMapper lazyResolvedMapper;
  private final HttpClient httpClient;

  /** Constructs helper with default Java SE {@link HttpClient} and no redirects. */
  public ThirdPartyRestClientHelper() {
    this(null, null, null);
  }

  /** Constructs helper with an injected custom {@code RestClient} instance. */
  public ThirdPartyRestClientHelper(final Object restClient) {
    this(
        Objects.requireNonNull(restClient, ThirdPartyIntegrationConstant.MSG_REQUEST_REQUIRED),
        null,
        null);
  }

  /** Primary DI constructor lazily resolving host {@code RestClient} and {@link ObjectMapper}. */
  public ThirdPartyRestClientHelper(
      final RuntimeContext runtimeContext, final ObjectMapper objectMapper) {
    this(null, runtimeContext, objectMapper);
  }

  /** Shared internal constructor initializing Java SE HTTP transport without blind redirects. */
  public ThirdPartyRestClientHelper(
      final Object restClient,
      final RuntimeContext runtimeContext,
      final ObjectMapper objectMapper) {
    this.restClient = restClient;
    this.runtimeContext = runtimeContext;
    this.objectMapper = objectMapper;
    this.httpClient =
        HttpClient.newBuilder()
            .followRedirects(HttpClient.Redirect.NEVER)
            .connectTimeout(
                Duration.ofSeconds(ThirdPartyIntegrationConstant.DEFAULT_CONNECT_TIMEOUT_SECONDS))
            .build();
  }

  /** Resolves explicit or lazily discovered host {@code RestClient} bean, or {@code null}. */
  public Object resolveHostRestClient() {
    if (Objects.nonNull(this.restClient)) {
      return this.restClient;
    }
    final Object cached = this.lazyResolvedRestClient;
    if (Objects.nonNull(cached)) {
      return cached;
    }
    if (Objects.isNull(this.runtimeContext)) {
      return null;
    }
    final Class<?> restClientClass =
        ReflectionMetadataCacheUtil.resolveClass(BridgeConstant.CLASS_REST_CLIENT);
    if (Objects.isNull(restClientClass)) {
      return null;
    }
    try {
      final Object found = this.runtimeContext.getBean(restClientClass);
      if (Objects.nonNull(found)) {
        this.lazyResolvedRestClient = found;
      }
      return found;
    } catch (final Exception ex) {
      return null;
    }
  }

  /** Returns injected or shared {@link ObjectMapper} without per-request module scanning. */
  public ObjectMapper resolveSharedObjectMapper() {
    if (Objects.nonNull(this.objectMapper)) {
      return this.objectMapper;
    }
    final ObjectMapper cached = this.lazyResolvedMapper;
    if (Objects.nonNull(cached)) {
      return cached;
    }
    final ObjectMapper created = new ObjectMapper().findAndRegisterModules();
    this.lazyResolvedMapper = created;
    return created;
  }

  /** Dispatches an outbound HTTP call after fail-closed SSRF verification and query redaction. */
  public ThirdPartyCallResponseDto executeOutboundCall(final ThirdPartyCallRequestDto request) {
    Objects.requireNonNull(request, ThirdPartyIntegrationConstant.MSG_REQUEST_REQUIRED);
    io.github.natswarchuan.module.integration.util.ThirdPartySsrfGuardUtil.assertTargetAllowed(
        this.runtimeContext, request.getServiceName(), request.getTargetUrl());
    log.info(
        ThirdPartyIntegrationConstant.LOG_OUTBOUND_CALL_START,
        request.getServiceName(),
        io.github.natswarchuan.module.integration.util.ThirdPartySsrfGuardUtil
            .stripUrlQueryForLog(request.getTargetUrl()));
    final long startMs = System.currentTimeMillis();
    final Object activeRestClient = resolveHostRestClient();
    if (Objects.nonNull(activeRestClient)) {
      return executeViaRestClient(activeRestClient, request, startMs);
    }
    return executeViaStandardHttpClient(request, startMs);
  }

  /** Backward-compatible overload executing via the configured {@code RestClient}. */
  public ThirdPartyCallResponseDto executeViaRestClient(
      final ThirdPartyCallRequestDto request, final long startMs) {
    return executeViaRestClient(resolveHostRestClient(), request, startMs);
  }

  /** Executes outbound call via host {@code RestClient} reflectively. */
  public ThirdPartyCallResponseDto executeViaRestClient(
      final Object activeRestClient, final ThirdPartyCallRequestDto request, final long startMs) {
    final String serviceName = request.getServiceName();
    try {
      final Object spec = buildRestClientRequestSpec(activeRestClient, request);
      final Class<?> exchangeFnClass =
          ReflectionMetadataCacheUtil.resolveClass(
              BridgeConstant.CLASS_REST_CLIENT_EXCHANGE_FUNCTION);
      final Object exchangeProxy =
          Proxy.newProxyInstance(
              exchangeFnClass.getClassLoader(),
              new Class<?>[] {exchangeFnClass},
              new RestClientExchangeInvocationHandler(serviceName, startMs));
      final Method exchangeMethod =
          ReflectionMetadataCacheUtil.resolveMethod(
              spec.getClass(), CommonConstant.STR_EXCHANGE, exchangeFnClass);
      exchangeMethod.trySetAccessible();
      return (ThirdPartyCallResponseDto) exchangeMethod.invoke(spec, exchangeProxy);
    } catch (final Exception ex) {
      return handleOutboundFailure(serviceName, ex);
    }
  }

  /** Builds a configured reflective {@code RestClient} request specification. */
  public Object buildRestClientRequestSpec(
      final Object activeRestClient, final ThirdPartyCallRequestDto request) throws Exception {
    return ThirdPartyRestClientBridgeUtil.buildRequestSpec(
        activeRestClient, request, buildOutboundHeaders(request));
  }

  /** Executes outbound call via standard Java SE {@link HttpClient} with UTF-8 decoding. */
  public ThirdPartyCallResponseDto executeViaStandardHttpClient(
      final ThirdPartyCallRequestDto request, final long startMs) {
    final String serviceName = request.getServiceName();
    try {
      final HttpRequest.Builder builder =
          HttpRequest.newBuilder()
              .uri(URI.create(request.getTargetUrl()))
              .timeout(
                  Duration.ofSeconds(ThirdPartyIntegrationConstant.DEFAULT_READ_TIMEOUT_SECONDS))
              .header(
                  HttpHeaderConstant.HEADER_CONTENT_TYPE,
                  StandardMediaTypeConstant.APPLICATION_JSON);
      buildOutboundHeaders(request).forEach(builder::header);
      builder.method(
          request.getHttpMethod().toUpperCase(Locale.ROOT),
          resolveBodyPublisher(request.getPayload()));
      final HttpResponse<java.io.InputStream> response =
          httpClient.send(builder.build(), HttpResponse.BodyHandlers.ofInputStream());
      final String bodyText;
      try (final java.io.InputStream bodyStream = response.body()) {
        bodyText =
            new RestClientExchangeInvocationHandler(serviceName, startMs)
                .readStreamBoundedUtf8(bodyStream);
      }
      final Map<String, String> headerMap = flattenResponseHeaders(response);
      final long durationMs = System.currentTimeMillis() - startMs;
      log.info(ThirdPartyIntegrationConstant.LOG_OUTBOUND_CALL_SUCCESS, serviceName, durationMs);
      return ThirdPartyCallResponseDto.builder()
          .serviceName(serviceName)
          .statusCode(response.statusCode())
          .responseBody(bodyText)
          .responseHeaders(headerMap)
          .executionTimeMs(durationMs)
          .build();
    } catch (final ThirdPartyIntegrationException directEx) {
      throw directEx;
    } catch (final Exception ex) {
      return handleOutboundFailure(serviceName, ex);
    }
  }

  /** Flattens multi-valued response headers into a single-value map. */
  public Map<String, String> flattenResponseHeaders(final HttpResponse<?> response) {
    final Map<String, String> headerMap = new HashMap<>();
    response.headers().map().forEach((name, values) -> {
      if (!values.isEmpty()) {
        headerMap.put(name, values.get(CommonConstant.ZERO));
      }
    });
    return headerMap;
  }

  /** Handles outbound transport interruption, logs failure, and throws domain exception. */
  public ThirdPartyCallResponseDto handleOutboundFailure(
      final String serviceName, final Exception ex) {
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

  /** Builds outbound HTTP headers merging trace correlation with caller-supplied headers. */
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

  /** Resolves UTF-8 {@link HttpRequest.BodyPublisher} using shared {@link ObjectMapper}. */
  public HttpRequest.BodyPublisher resolveBodyPublisher(final Object payload) {
    if (Objects.isNull(payload)) {
      return HttpRequest.BodyPublishers.noBody();
    }
    if (payload instanceof String textPayload) {
      return HttpRequest.BodyPublishers.ofString(textPayload, StandardCharsets.UTF_8);
    }
    try {
      final String json = resolveSharedObjectMapper().writeValueAsString(payload);
      return HttpRequest.BodyPublishers.ofString(json, StandardCharsets.UTF_8);
    } catch (final Exception ex) {
      throw new ThirdPartyIntegrationException(
          ThirdPartyIntegrationConstant.MSG_THIRD_PARTY_CALL_FAILED, ex);
    }
  }
}
