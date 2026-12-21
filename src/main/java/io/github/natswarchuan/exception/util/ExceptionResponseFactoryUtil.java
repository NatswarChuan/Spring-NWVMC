package io.github.natswarchuan.exception.util;

import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.common.constant.ErrorConstant;
import io.github.natswarchuan.common.constant.HttpHeaderConstant;
import io.github.natswarchuan.common.constant.I18nContextConstant;
import io.github.natswarchuan.common.constant.SecurityConstant;
import io.github.natswarchuan.common.constant.StandardHttpStatus;
import io.github.natswarchuan.common.helper.MessageHelper;
import io.github.natswarchuan.common.response.ApiResponse;
import io.github.natswarchuan.common.response.ValidationErrorDetail;
import io.github.natswarchuan.core.bridge.SpringRuntimeBridge;
import io.github.natswarchuan.exception.BaseBusinessException;
import io.github.natswarchuan.module.security.util.SecurityErrorResponseUtil;
import java.util.HashMap;
import java.util.List;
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
    if (localized.equals(ex.getErrorCode())) {
      return Objects.requireNonNullElse(ex.getMessage(), ex.getErrorCode());
    }
    return localized;
  }

  /**
   * Resolves a localized error message delegating to {@link SecurityErrorResponseUtil}.
   *
   * @param messageHelper i18n message helper
   * @param errorCode i18n error code key
   * @param fallbackMessage default message if translation is unavailable
   * @return resolved non-null message string
   */
  public static String resolveLocalizedText(
      final MessageHelper messageHelper, final String errorCode, final String fallbackMessage) {
    return SecurityErrorResponseUtil.resolveLocalizedMessage(
        messageHelper, errorCode, fallbackMessage);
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
    final String localized = resolveLocalizedText(messageHelper, errorCode, fallbackMessage);
    return ApiResponse.error(errorCode, localized);
  }

  /**
   * Builds a localized HTTP error {@code ResponseEntity} with {@code X-Request-ID} trace header.
   *
   * @param messageHelper i18n message helper
   * @param statusCode HTTP status code
   * @param errorCode i18n error code key
   * @param fallbackMessage default message if translation is unavailable
   * @return bridged HTTP response entity
   */
  public static Object buildLocalizedErrorEntity(
      final MessageHelper messageHelper,
      final int statusCode,
      final String errorCode,
      final String fallbackMessage) {
    final ApiResponse<Void> payload =
        buildLocalizedErrorPayload(messageHelper, errorCode, fallbackMessage);
    return SpringRuntimeBridge.createResponseEntity(statusCode, payload.getTraceId(), payload);
  }

  /**
   * Builds a localized HTTP error {@code ResponseEntity} interpolating positional message arguments.
   *
   * @param messageHelper i18n message helper
   * @param statusCode HTTP status code
   * @param ex business exception supplying error code and message arguments
   * @return bridged HTTP response entity with {@code X-Request-ID} trace header
   */
  public static Object buildLocalizedBusinessErrorEntity(
      final MessageHelper messageHelper, final int statusCode, final BaseBusinessException ex) {
    final String localized = resolveBusinessMessage(messageHelper, ex);
    final ApiResponse<Void> payload = ApiResponse.error(ex.getErrorCode(), localized);
    return SpringRuntimeBridge.createResponseEntity(statusCode, payload.getTraceId(), payload);
  }

  /**
   * Builds a localized HTTP 400 validation error entity carrying extracted field details.
   *
   * @param messageHelper i18n message helper
   * @param details extracted validation field errors
   * @return bridged HTTP 400 response entity
   */
  public static Object buildLocalizedValidationEntity(
      final MessageHelper messageHelper, final List<ValidationErrorDetail> details) {
    final String msg =
        resolveLocalizedText(
            messageHelper, ErrorConstant.ERR_VALIDATION_FAILED, ErrorConstant.MSG_VALIDATION_FAILED);
    final ApiResponse<List<ValidationErrorDetail>> payload =
        ApiResponse.errorWithData(ErrorConstant.ERR_VALIDATION_FAILED, msg, details);
    return SpringRuntimeBridge.createResponseEntity(
        StandardHttpStatus.BAD_REQUEST.value(), payload.getTraceId(), payload);
  }

  /**
   * Builds a localized HTTP 404 resource-not-found entity preserving {@code ERR_RESOURCE_NOT_FOUND}.
   *
   * @param messageHelper i18n message helper
   * @return bridged HTTP 404 response entity
   */
  public static Object buildLocalizedNotFoundEntity(final MessageHelper messageHelper) {
    final ApiResponse<Void> payload =
        buildLocalizedErrorPayload(
                messageHelper,
                I18nContextConstant.KEY_ERR_CONTAINER_404,
                ErrorConstant.MSG_RESOURCE_NOT_FOUND)
            .toBuilder()
            .code(ErrorConstant.ERR_RESOURCE_NOT_FOUND)
            .build();
    return SpringRuntimeBridge.createResponseEntity(
        StandardHttpStatus.NOT_FOUND.value(), payload.getTraceId(), payload);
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
