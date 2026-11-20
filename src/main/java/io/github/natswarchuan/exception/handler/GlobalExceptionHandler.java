package io.github.natswarchuan.exception.handler;

import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.common.constant.ErrorConstant;
import io.github.natswarchuan.common.constant.I18nContextConstant;
import io.github.natswarchuan.common.constant.LogConstant;
import io.github.natswarchuan.common.constant.SecurityConstant;
import io.github.natswarchuan.common.constant.StandardHttpStatus;
import io.github.natswarchuan.common.helper.MessageHelper;
import io.github.natswarchuan.common.response.ApiResponse;
import io.github.natswarchuan.common.response.ValidationErrorDetail;
import io.github.natswarchuan.core.annotation.AutoComponent;
import io.github.natswarchuan.core.bridge.SpringRuntimeBridge;
import io.github.natswarchuan.exception.BaseBusinessException;
import io.github.natswarchuan.exception.util.ExceptionClassificationUtil;
import io.github.natswarchuan.exception.util.ExceptionResponseFactoryUtil;
import io.github.natswarchuan.exception.util.ValidationErrorExtractorUtil;
import io.github.resilience4j.circuitbreaker.CallNotPermittedException;
import java.util.List;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

/**
 * Pure Java centralized exception handler standardizing all application error responses into {@link
 * ApiResponse}.
 *
 * <p>Operates with zero compile-time Spring imports, dynamically adapting to any host Spring or
 * servlet runtime.
 *
 * @author NatswarChuan
 * @version 0.0.1
 * @since 2026-11-02
 */
@Slf4j
@AutoComponent
@RequiredArgsConstructor
public class GlobalExceptionHandler {

  private final MessageHelper messageHelper;

  /**
   * Catches all business exceptions inheriting from {@link BaseBusinessException}.
   *
   * @param ex business exception
   * @return response entity with corresponding HTTP status and localized message
   */
  public Object handleBusinessException(final BaseBusinessException ex) {
    if (ex.getStatusCode() >= StandardHttpStatus.INTERNAL_SERVER_ERROR.value()) {
      log.error(LogConstant.LOG_UNEXPECTED_EXCEPTION, ex.getMessage(), ex);
    } else {
      log.warn(
          LogConstant.LOG_WARN_BUSINESS, ex.getStatusCode(), ex.getErrorCode(), ex.getMessage(), ex);
    }
    final String msg = ExceptionResponseFactoryUtil.resolveBusinessMessage(messageHelper, ex);
    return buildResponse(ex.getStatusCode(), ApiResponse.error(ex.getErrorCode(), msg));
  }

  /**
   * Catches input validation failures triggered by Jakarta {@code @Valid}.
   *
   * @param ex method argument validation exception
   * @return response entity with HTTP 400 Bad Request and validation error details
   */
  public Object handleValidationException(final Object ex) {
    log.warn(LogConstant.LOG_VALIDATION_ERROR, ex);
    final List<ValidationErrorDetail> details =
        ValidationErrorExtractorUtil.extractAllFieldErrors(ex);
    final String msg =
        messageHelper.getMessage(ErrorConstant.ERR_VALIDATION_FAILED, new String[CommonConstant.ZERO]);
    final ApiResponse<List<ValidationErrorDetail>> response =
        ApiResponse.errorWithData(ErrorConstant.ERR_VALIDATION_FAILED, msg, details);
    return buildResponse(StandardHttpStatus.BAD_REQUEST.value(), response);
  }

  /**
   * Catches missing mandatory servlet request query parameters.
   *
   * @param ex missing request parameter exception
   * @return response entity with HTTP 400 Bad Request
   */
  public Object handleMissingServletRequestParameter(final Exception ex) {
    log.warn(LogConstant.LOG_VALIDATION_ERROR, ex.getMessage(), ex);
    final int status = StandardHttpStatus.BAD_REQUEST.value();
    return buildResponse(
        status,
        ExceptionResponseFactoryUtil.buildLocalizedErrorPayload(
            messageHelper, ErrorConstant.ERR_INVALID_PARAMETER, ErrorConstant.MSG_INVALID_PARAMETER));
  }

  /**
   * Catches method argument type mismatches such as invalid UUID or integer formats.
   *
   * @param ex argument type mismatch exception
   * @return response entity with HTTP 400 Bad Request
   */
  public Object handleMethodArgumentTypeMismatch(final Exception ex) {
    log.warn(LogConstant.LOG_VALIDATION_ERROR, ex.getMessage(), ex);
    final int status = StandardHttpStatus.BAD_REQUEST.value();
    return buildResponse(
        status,
        ExceptionResponseFactoryUtil.buildLocalizedErrorPayload(
            messageHelper, ErrorConstant.ERR_INVALID_PARAMETER, ErrorConstant.MSG_INVALID_PARAMETER));
  }

  /**
   * Catches authorization failures when an authenticated user lacks required roles (HTTP 403).
   *
   * @param ex access denied exception
   * @return response entity with HTTP 403 Forbidden
   */
  public Object handleAccessDeniedException(final Exception ex) {
    final int status = StandardHttpStatus.FORBIDDEN.value();
    log.warn(LogConstant.LOG_WARN_BUSINESS, status, SecurityConstant.ERR_FORBIDDEN, ex.getMessage(), ex);
    return buildResponse(status, ExceptionResponseFactoryUtil.buildLocalizedErrorPayload(
        messageHelper, SecurityConstant.ERR_FORBIDDEN, SecurityConstant.MSG_FORBIDDEN));
  }

  /**
   * Catches authentication failures when credentials are missing or invalid (HTTP 401).
   *
   * @param ex authentication exception
   * @return response entity with HTTP 401 Unauthorized
   */
  public Object handleAuthenticationException(final Exception ex) {
    final int status = StandardHttpStatus.UNAUTHORIZED.value();
    log.warn(LogConstant.LOG_WARN_BUSINESS, status, SecurityConstant.ERR_UNAUTHORIZED, ex.getMessage(), ex);
    return buildResponse(status, ExceptionResponseFactoryUtil.buildLocalizedErrorPayload(
        messageHelper, SecurityConstant.ERR_UNAUTHORIZED, SecurityConstant.MSG_UNAUTHORIZED));
  }

  /**
   * Catches HTTP method not supported exceptions (HTTP 405 Method Not Allowed).
   *
   * @param ex HTTP request method not supported exception
   * @return response entity with status 405 Method Not Allowed
   */
  public Object handleHttpRequestMethodNotSupported(final Exception ex) {
    final int status = StandardHttpStatus.METHOD_NOT_ALLOWED.value();
    log.warn(LogConstant.LOG_WARN_BUSINESS, status, ErrorConstant.ERR_METHOD_NOT_ALLOWED, ex.getMessage(), ex);
    return buildResponse(status, ExceptionResponseFactoryUtil.buildLocalizedErrorPayload(
        messageHelper, ErrorConstant.ERR_METHOD_NOT_ALLOWED, ErrorConstant.MSG_METHOD_NOT_ALLOWED));
  }

  /**
   * Catches unsupported HTTP media type exceptions (HTTP 415 Unsupported Media Type).
   *
   * @param ex unsupported media type exception
   * @return response entity with status 415 Unsupported Media Type
   */
  public Object handleHttpMediaTypeNotSupported(final Exception ex) {
    final int status = StandardHttpStatus.UNSUPPORTED_MEDIA_TYPE.value();
    log.warn(LogConstant.LOG_WARN_BUSINESS, status, ErrorConstant.ERR_UNSUPPORTED_MEDIA_TYPE, ex.getMessage(), ex);
    return buildResponse(status, ExceptionResponseFactoryUtil.buildLocalizedErrorPayload(
        messageHelper, ErrorConstant.ERR_UNSUPPORTED_MEDIA_TYPE, ErrorConstant.MSG_UNSUPPORTED_MEDIA_TYPE));
  }

  /**
   * Catches malformed or unreadable JSON request body exceptions (HTTP 400 Bad Request).
   *
   * @param ex message not readable exception
   * @return response entity with status 400 Bad Request
   */
  public Object handleHttpMessageNotReadable(final Exception ex) {
    log.warn(LogConstant.LOG_VALIDATION_ERROR, ex.getMessage(), ex);
    return ExceptionResponseFactoryUtil.buildErrorEntity(
        StandardHttpStatus.BAD_REQUEST.value(),
        ErrorConstant.ERR_MALFORMED_JSON,
        ErrorConstant.MSG_MALFORMED_JSON);
  }

  /**
   * Catches concurrency failures including locking conflicts (HTTP 409 Conflict with Retry-After).
   *
   * @param ex concurrency failure exception
   * @return response entity with status 409 Conflict and retry headers
   */
  public Object handleConcurrencyFailure(final Exception ex) {
    final int status = StandardHttpStatus.CONFLICT.value();
    log.warn(LogConstant.LOG_CONCURRENCY_CONFLICT, status, ex.getMessage(), ex);
    return ExceptionResponseFactoryUtil.buildRetryableErrorEntity(
        status, ErrorConstant.ERR_CONCURRENCY_CONFLICT, ErrorConstant.MSG_CONCURRENCY_CONFLICT);
  }

  /**
   * Catches database data integrity violations (HTTP 409 Conflict).
   *
   * @param ex data integrity violation exception
   * @return response entity with status 409 Conflict
   */
  public Object handleDataIntegrityViolation(final Exception ex) {
    final int status = StandardHttpStatus.CONFLICT.value();
    log.warn(LogConstant.LOG_DATA_INTEGRITY_VIOLATION, status, ex.getMessage(), ex);
    return ExceptionResponseFactoryUtil.buildErrorEntity(
        status, ErrorConstant.ERR_DATA_INTEGRITY_VIOLATION, ErrorConstant.MSG_DATA_INTEGRITY_VIOLATION);
  }

  /**
   * Catches request payload size exceeded exceptions (HTTP 413 Payload Too Large).
   *
   * @param ex max upload size exceeded exception
   * @return response entity with status 413 Payload Too Large
   */
  public Object handleMaxUploadSizeExceeded(final Exception ex) {
    final int status = StandardHttpStatus.PAYLOAD_TOO_LARGE.value();
    log.warn(LogConstant.LOG_PAYLOAD_TOO_LARGE, status, ex.getMessage(), ex);
    return buildResponse(
        status,
        ExceptionResponseFactoryUtil.buildLocalizedErrorPayload(
            messageHelper, ErrorConstant.ERR_PAYLOAD_TOO_LARGE, ErrorConstant.MSG_PAYLOAD_TOO_LARGE));
  }

  /**
   * Catches Resilience4j circuit breaker trip rejections (HTTP 503 Service Unavailable).
   *
   * @param ex call not permitted exception
   * @return response entity with status 503 Service Unavailable
   */
  public Object handleCallNotPermitted(final CallNotPermittedException ex) {
    final int status = StandardHttpStatus.SERVICE_UNAVAILABLE.value();
    log.warn(LogConstant.LOG_CIRCUIT_BREAKER_OPEN, status, ex.getMessage(), ex);
    return ExceptionResponseFactoryUtil.buildRetryableErrorEntity(
        status, ErrorConstant.ERR_CIRCUIT_BREAKER_OPEN, ErrorConstant.MSG_CIRCUIT_BREAKER_OPEN);
  }

  /**
   * Catches Spring handler method validation exceptions (HTTP 400 Bad Request).
   *
   * @param ex handler method validation exception
   * @return response entity with status 400 Bad Request
   */
  public Object handleHandlerMethodValidation(final Exception ex) {
    log.warn(LogConstant.LOG_VALIDATION_ERROR, ex.getMessage(), ex);
    return ExceptionResponseFactoryUtil.buildErrorEntity(
        StandardHttpStatus.BAD_REQUEST.value(),
        ErrorConstant.ERR_VALIDATION_FAILED,
        ErrorConstant.MSG_VALIDATION_FAILED);
  }

  /**
   * Catches Spring resource not found exceptions (HTTP 404 Not Found).
   *
   * @param ex no resource found exception
   * @return response entity with status 404 Not Found
   */
  public Object handleNoResourceFound(final Exception ex) {
    final int status = StandardHttpStatus.NOT_FOUND.value();
    log.warn(LogConstant.LOG_WARN_BUSINESS, status, ErrorConstant.ERR_RESOURCE_NOT_FOUND, ex.getMessage(), ex);
    final ApiResponse<Void> payload =
        ExceptionResponseFactoryUtil.buildLocalizedErrorPayload(
                messageHelper,
                I18nContextConstant.KEY_ERR_CONTAINER_404,
                ErrorConstant.MSG_RESOURCE_NOT_FOUND)
            .toBuilder()
            .code(ErrorConstant.ERR_RESOURCE_NOT_FOUND)
            .build();
    return buildResponse(status, payload);
  }

  /**
   * Catches unhandled system exceptions and maps them to HTTP 500 Internal Server Error.
   *
   * @param ex unexpected system exception
   * @return response entity with HTTP 500 Internal Server Error
   */
  public Object handleUnexpectedException(final Exception ex) {
    log.error(LogConstant.LOG_UNEXPECTED_EXCEPTION, ex.getMessage(), ex);
    final String msg =
        messageHelper.getMessage(ErrorConstant.ERR_INTERNAL_SERVER, new String[CommonConstant.ZERO]);
    return ExceptionResponseFactoryUtil.buildErrorEntity(
        StandardHttpStatus.INTERNAL_SERVER_ERROR.value(), ErrorConstant.ERR_INTERNAL_SERVER, msg);
  }

  /**
   * Universally catches and dispatches any Throwable to the appropriate handler method.
   *
   * @param ex throwable instance
   * @return bridged HTTP response entity
   */
  public Object handleAnyException(final Throwable ex) {
    return ExceptionClassificationUtil.dispatchThrowable(this, ex);
  }

  /**
   * Standardizes response entity packaging with integer status code and trace ID header.
   *
   * @param <T> data type
   * @param statusCode HTTP status code integer
   * @param response ApiResponse instance
   * @return response entity with trace ID header
   */
  public <T> Object buildResponse(final int statusCode, final ApiResponse<T> response) {
    return SpringRuntimeBridge.createResponseEntity(statusCode, response.getTraceId(), response);
  }
}
