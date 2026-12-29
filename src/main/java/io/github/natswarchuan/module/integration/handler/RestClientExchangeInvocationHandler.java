package io.github.natswarchuan.module.integration.handler;

import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.common.util.ReflectionMetadataCacheUtil;
import io.github.natswarchuan.core.proxy.util.ControllerProxyObjectUtil;
import io.github.natswarchuan.module.integration.constant.ThirdPartyIntegrationConstant;
import io.github.natswarchuan.module.integration.dto.ThirdPartyCallResponseDto;
import java.io.InputStream;
import java.lang.reflect.InvocationHandler;
import java.lang.reflect.Method;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

/**
 * Dynamic {@link InvocationHandler} bridging Spring {@code RestClient.ExchangeFunction} calls.
 *
 * <p>Uses cached reflection metadata to inspect response status, headers, and stream payload
 * without compile-time Spring Web dependencies.
 *
 * @author NatswarChuan
 * @version 0.0.1
 * @since 2026-11-14
 */
@Slf4j
@RequiredArgsConstructor
public final class RestClientExchangeInvocationHandler implements InvocationHandler {

  private final String serviceName;
  private final long startTimeMillis;

  /**
   * Intercepts the {@code exchange} method on Spring's {@code ExchangeFunction} proxy.
   *
   * @param proxy dynamic proxy instance
   * @param method invoked method descriptor
   * @param args invocation arguments containing client request and response
   * @return structured {@link ThirdPartyCallResponseDto} or {@code null} for unrelated methods
   * @throws Exception when reflective response extraction fails
   */
  @Override
  public Object invoke(
      final Object proxy,
      final Method method,
      final Object[] args) throws Exception {
    if (Objects.isNull(method)) {
      return null;
    }
    final String methodName = method.getName();
    if (Objects.equals(methodName, CommonConstant.METHOD_EQUALS)) {
      return ControllerProxyObjectUtil.invokeProxyEquals(proxy, args);
    }
    if (ControllerProxyObjectUtil.isObjectStandardMethod(methodName)) {
      return ControllerProxyObjectUtil.invokeStandardDescriptorMethod(
          proxy, CommonConstant.STR_EXCHANGE, methodName);
    }
    if (!Objects.equals(CommonConstant.STR_EXCHANGE, methodName)) {
      return null;
    }
    if (Objects.isNull(args)) {
      return null;
    }
    if (args.length < CommonConstant.TWO) {
      return null;
    }
    return buildCallResponse(args[CommonConstant.ONE]);
  }

  /** Extracts status, body, headers, and timing from a reflective {@code ClientHttpResponse}. */
  public ThirdPartyCallResponseDto buildCallResponse(final Object clientResponse)
      throws Exception {
    final int statusCode = extractStatusCode(clientResponse);
    final String body = extractResponseBody(clientResponse);
    final Map<String, String> headerMap = extractResponseHeaders(clientResponse);
    final long durationMs = System.currentTimeMillis() - startTimeMillis;
    log.info(ThirdPartyIntegrationConstant.LOG_OUTBOUND_CALL_SUCCESS, serviceName, durationMs);
    return ThirdPartyCallResponseDto.builder()
        .serviceName(serviceName)
        .statusCode(statusCode)
        .responseBody(body)
        .responseHeaders(headerMap)
        .executionTimeMs(durationMs)
        .build();
  }

  /**
   * Extracts HTTP status code from the reflective {@code ClientHttpResponse}.
   *
   * @param clientResponse client response object
   * @return integer HTTP status code
   * @throws Exception when status code inspection fails
   */
  public int extractStatusCode(final Object clientResponse) throws Exception {
    final Method getStatus = ReflectionMetadataCacheUtil.resolveMethod(
        clientResponse.getClass(), CommonConstant.STR_GET_STATUS_CODE);
    if (Objects.isNull(getStatus)) {
      return CommonConstant.ZERO;
    }
    getStatus.trySetAccessible();
    final Object statusObj = getStatus.invoke(clientResponse);
    if (Objects.isNull(statusObj)) {
      return CommonConstant.ZERO;
    }
    final Method getValue = ReflectionMetadataCacheUtil.resolveMethod(
        statusObj.getClass(), CommonConstant.STR_VALUE);
    if (Objects.isNull(getValue)) {
      return CommonConstant.ZERO;
    }
    getValue.trySetAccessible();
    return (Integer) getValue.invoke(statusObj);
  }

  /**
   * Extracts UTF-8 response body payload from the reflective {@code ClientHttpResponse}.
   *
   * @param clientResponse client response object
   * @return response body string
   * @throws Exception when stream reading fails
   */
  public String extractResponseBody(final Object clientResponse) throws Exception {
    final Method getBody = ReflectionMetadataCacheUtil.resolveMethod(
        clientResponse.getClass(), CommonConstant.STR_GET_BODY);
    if (Objects.isNull(getBody)) {
      return CommonConstant.EMPTY_STRING;
    }
    getBody.trySetAccessible();
    try (final InputStream bodyStream = (InputStream) getBody.invoke(clientResponse)) {
      if (Objects.isNull(bodyStream)) {
        return CommonConstant.EMPTY_STRING;
      }
      return readStreamBoundedUtf8(bodyStream);
    }
  }

  /** Reads stream bytes capped at {@code MAX_RESPONSE_BODY_BYTES} preventing OOM. */
  public String readStreamBoundedUtf8(final InputStream bodyStream) throws Exception {
    final java.io.ByteArrayOutputStream buffer = new java.io.ByteArrayOutputStream();
    final byte[] chunk =
        new byte[io.github.natswarchuan.module.integration.constant.ThirdPartyIntegrationConstant.RESPONSE_BUFFER_BYTES];
    int total = CommonConstant.ZERO;
    int read = bodyStream.read(chunk);
    while (read != CommonConstant.NEGATIVE_ONE) {
      total = total + read;
      if (total > io.github.natswarchuan.module.integration.constant.ThirdPartyIntegrationConstant.MAX_RESPONSE_BODY_BYTES) {
        throw new io.github.natswarchuan.module.integration.exception.ThirdPartyIntegrationException(
            serviceName,
            io.github.natswarchuan.module.integration.constant.ThirdPartyIntegrationConstant.MSG_RESPONSE_TOO_LARGE);
      }
      buffer.write(chunk, CommonConstant.ZERO, read);
      read = bodyStream.read(chunk);
    }
    return buffer.toString(StandardCharsets.UTF_8);
  }

  /**
   * Extracts single-value response headers from the reflective {@code ClientHttpResponse}.
   *
   * @param clientResponse client response object
   * @return flattened map of response headers
   * @throws Exception when header inspection fails
   */
  @SuppressWarnings(CommonConstant.SUPPRESS_UNCHECKED)
  public Map<String, String> extractResponseHeaders(final Object clientResponse) throws Exception {
    final Method getHeaders = ReflectionMetadataCacheUtil.resolveMethod(
        clientResponse.getClass(), CommonConstant.STR_GET_HEADERS);
    getHeaders.trySetAccessible();
    final Map<String, List<String>> headers =
        (Map<String, List<String>>) getHeaders.invoke(clientResponse);
    final Map<String, String> headerMap = new HashMap<>();
    if (Objects.isNull(headers)) {
      return headerMap;
    }
    headers.forEach((name, values) -> putFirstHeaderValue(headerMap, name, values));
    return headerMap;
  }

  /**
   * Adds the first header value to the target map when present.
   *
   * @param headerMap target header map
   * @param name header name
   * @param values header value list
   */
  public void putFirstHeaderValue(
      final Map<String, String> headerMap,
      final String name,
      final List<String> values) {
    if (Objects.isNull(values)) {
      return;
    }
    if (values.isEmpty()) {
      return;
    }
    headerMap.put(name, values.get(CommonConstant.ZERO));
  }
}

