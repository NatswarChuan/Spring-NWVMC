package io.github.natswarchuan.module.security.util;

import com.fasterxml.jackson.databind.ObjectMapper;
import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.common.constant.HttpHeaderConstant;
import io.github.natswarchuan.common.constant.ReflectionBridgeConstant;
import io.github.natswarchuan.common.constant.SecurityConstant;
import io.github.natswarchuan.common.constant.StandardMediaTypeConstant;
import io.github.natswarchuan.common.helper.MessageHelper;
import io.github.natswarchuan.common.response.ApiResponse;
import io.github.natswarchuan.common.util.ObjectMapperFactoryUtil;
import io.github.natswarchuan.common.util.UuidUtil;
import io.github.natswarchuan.core.bridge.ReflectiveServletHttpResponse;
import java.io.IOException;
import java.io.PrintWriter;
import java.util.Objects;
import org.slf4j.MDC;

/**
 * Pure Java utility serializing standardized HTTP security error envelopes ({@code 401},
 * {@code 403}) with trace correlation and localized message resolution.
 *
 * <p>Eliminates duplicate response serialization logic across security entry points and access
 * denied handlers while honoring configured UTC/ISO-8601 {@link ObjectMapper} settings.
 *
 * @author NatswarChuan
 * @version 0.0.1
 * @since 2026-11-14
 */
public final class SecurityErrorResponseUtil {

  private SecurityErrorResponseUtil() {
    throw new UnsupportedOperationException(CommonConstant.MSG_UTILITY_CLASS);
  }

  /**
   * Builds and serializes a localized {@link ApiResponse} error envelope as JSON.
   *
   * @param objectMapper host ObjectMapper (falls back to cached ISO-8601 UTC mapper when null)
   * @param messageHelper optional localized message resolver
   * @param seedEnvelope pre-built error envelope holding errorCode and fallback message
   * @return serialized JSON string
   * @throws IOException if JSON serialization fails
   */
  public static String serializeLocalizedError(
      final ObjectMapper objectMapper,
      final MessageHelper messageHelper,
      final ApiResponse<Void> seedEnvelope)
      throws IOException {
    final String resolvedMessage =
        resolveLocalizedMessage(messageHelper, seedEnvelope.getCode(), seedEnvelope.getMessage());
    final ApiResponse<Void> finalEnvelope =
        seedEnvelope.toBuilder().message(resolvedMessage).traceId(resolveTraceId()).build();
    final ObjectMapper safeMapper = ObjectMapperFactoryUtil.resolveOrDefault(objectMapper);
    return safeMapper.writeValueAsString(finalEnvelope);
  }

  /**
   * Writes HTTP status code, trace headers, and JSON body to the native servlet response.
   *
   * @param response native servlet response
   * @param statusCode HTTP status code (e.g., 401 or 403)
   * @param payloadJson serialized JSON response payload
   * @throws IOException if writing to response stream fails
   */
  public static void writeSerializedErrorResponse(
      final Object response, final int statusCode, final String payloadJson) throws IOException {
    if (Objects.isNull(response)) {
      return;
    }
    final ReflectiveServletHttpResponse wrappedResponse =
        new ReflectiveServletHttpResponse(response);
    wrappedResponse.setStatus(statusCode);
    wrappedResponse.setHeader(HttpHeaderConstant.HEADER_TRACE_ID, resolveTraceId());
    wrappedResponse.setContentType(StandardMediaTypeConstant.APPLICATION_JSON_VALUE);
    wrappedResponse.setCharacterEncoding(ReflectionBridgeConstant.CHARSET_UTF8);
    wrappedResponse.setHeader(
        SecurityConstant.HEADER_CACHE_CONTROL, SecurityConstant.HEADER_VALUE_NO_STORE);
    try {
      final PrintWriter writer = wrappedResponse.getWriter();
      if (Objects.nonNull(writer)) {
        writer.write(payloadJson);
        writer.flush();
      }
    } catch (final IOException ioEx) {
      throw ioEx;
    } catch (final Exception ex) {
      throw new IOException(ex.getMessage(), ex);
    }
  }

  /**
   * Resolves a localized security message via {@link MessageHelper}, falling back to default text
   * when absent or unresolved.
   *
   * @param messageHelper optional MessageHelper bean
   * @param messageKey i18n property key
   * @param defaultMessage fallback English text
   * @return localized or default error message
   */
  public static String resolveLocalizedMessage(
      final MessageHelper messageHelper, final String messageKey, final String defaultMessage) {
    if (Objects.isNull(messageHelper)) {
      return defaultMessage;
    }
    final String resolved = messageHelper.getMessage(messageKey, new String[CommonConstant.ZERO]);
    if (Objects.isNull(resolved)) {
      return defaultMessage;
    }
    if (resolved.isBlank()) {
      return defaultMessage;
    }
    if (Objects.equals(resolved, messageKey)) {
      return defaultMessage;
    }
    return resolved;
  }

  /**
   * Retrieves the active correlation traceId from SLF4J MDC or generates a new UUIDv7.
   *
   * @return active UUIDv7 trace identifier
   */
  public static String resolveTraceId() {
    final String traceId = MDC.get(CommonConstant.KEY_TRACE_ID);
    if (Objects.nonNull(traceId)) {
      return traceId;
    }
    return UuidUtil.generateUuidV7String();
  }
}
