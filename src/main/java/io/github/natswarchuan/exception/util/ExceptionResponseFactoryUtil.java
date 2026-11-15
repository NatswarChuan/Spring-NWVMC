package io.github.natswarchuan.exception.util;

import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.common.constant.HttpHeaderConstant;
import io.github.natswarchuan.common.constant.SecurityConstant;
import io.github.natswarchuan.common.helper.MessageHelper;
import io.github.natswarchuan.common.response.ApiResponse;
import io.github.natswarchuan.core.bridge.SpringRuntimeBridge;
import io.github.natswarchuan.exception.BaseBusinessException;
import io.github.natswarchuan.module.security.util.SecurityErrorResponseUtil;
import java.util.HashMap;
import java.util.Map;
import java.util.Objects;

/**
 * Pure stateless utility assembling standardized {@link ApiResponse} error payloads, localized
 * exception messages, and HTTP response entities with trace and retry headers.
 *
 * @author NatswarChuan
 * @version 0.0.1
 * @since 2026-11-15
 */
public final class ExceptionResponseFactoryUtil {

  private ExceptionResponseFactoryUtil() {
    throw new UnsupportedOperationException(CommonConstant.MSG_UTILITY_CLASS);
  }

  /**
   * Resolves localized business exception text with safe fallback to raw exception message.
   *
   * @param messageHelper i18n message helper
   * @param ex business exception instance
   * @return localized or default exception message
   */
  public static String resolveBusinessMessage(
      final MessageHelper messageHelper, final BaseBusinessException ex) {
    final String[] argsArray = ex.getMessageArgs().toArray(new String[CommonConstant.ZERO]);
    final String localized = messageHelper.getMessage(ex.getErrorCode(), argsArray);
    if (Objects.isNull(localized)) {
      return ex.getMessage();
    }
    if (localized.isEmpty()) {
      return ex.getMessage();
    }
    return localized;
  }

  /**
   * Builds a localized {@link ApiResponse} payload resolving via {@link SecurityErrorResponseUtil}.
   *
   * @param messageHelper i18n message helper
   * @param errorCode i18n error code key
   * @param fallbackMessage default message if translation is unavailable
   * @return standardized error {@link ApiResponse}
   */
  public static ApiResponse<Void> buildLocalizedErrorPayload(
      final MessageHelper messageHelper, final String errorCode, final String fallbackMessage) {
    final String localized =
        SecurityErrorResponseUtil.resolveLocalizedMessage(messageHelper, errorCode, fallbackMessage);
    return ApiResponse.error(errorCode, localized);
  }

  /**
   * Builds a host response entity containing trace ID and {@code Retry-After} headers.
   *
   * @param statusCode HTTP status code
   * @param errorCode standardized error code
   * @param errorMessage error description message
   * @return bridged HTTP response entity with retry headers
   */
  public static Object buildRetryableErrorEntity(
      final int statusCode, final String errorCode, final String errorMessage) {
    final ApiResponse<Void> response = ApiResponse.error(errorCode, errorMessage);
    final Map<String, String> headers = new HashMap<>();
    headers.put(HttpHeaderConstant.HEADER_TRACE_ID, response.getTraceId());
    headers.put(SecurityConstant.HEADER_RETRY_AFTER, SecurityConstant.DEFAULT_RETRY_AFTER_SECONDS);
    return SpringRuntimeBridge.createResponseEntityWithHeaders(statusCode, headers, response);
  }

  /**
   * Builds a standard trace-aware bridged HTTP error entity without retry headers.
   *
   * @param statusCode HTTP status code
   * @param errorCode standardized error code
   * @param errorMessage error description message
   * @return bridged HTTP response entity
   */
  public static Object buildErrorEntity(
      final int statusCode, final String errorCode, final String errorMessage) {
    final ApiResponse<Void> response = ApiResponse.error(errorCode, errorMessage);
    return SpringRuntimeBridge.createResponseEntity(statusCode, response.getTraceId(), response);
  }
}
