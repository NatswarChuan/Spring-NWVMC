package io.github.natswarchuan.exception.handler;

import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.common.constant.ErrorConstant;
import io.github.natswarchuan.common.constant.LogConstant;
import io.github.natswarchuan.common.constant.SecurityConstant;
import io.github.natswarchuan.common.constant.StandardHttpStatus;
import io.github.natswarchuan.common.helper.MessageHelper;
import io.github.natswarchuan.common.response.ApiResponse;
import io.github.natswarchuan.common.response.ValidationErrorDetail;
import io.github.natswarchuan.core.annotation.AutoComponent;
import io.github.natswarchuan.core.bridge.SpringRuntimeBridge;
import io.github.natswarchuan.exception.BaseBusinessException;
import io.github.natswarchuan.exception.InvalidParameterException;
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
    final BaseBusinessException paramEx =
        new InvalidParameterException(
            CommonConstant.STR_REQUEST_PARAMETER, ErrorConstant.MSG_INVALID_PARAMETER);
    return ExceptionResponseFactoryUtil.buildLocalizedBusinessErrorEntity(
        messageHelper, StandardHttpStatus.BAD_REQUEST.value(), paramEx);
  }

  /**
   * Catches method argument type mismatches such as invalid UUID or integer formats.
   *
   * @param ex argument type mismatch exception
   * @return response entity with HTTP 400 Bad Request
   */
  public Object handleMethodArgumentTypeMismatch(final Exception ex) {
    log.warn(LogConstant.LOG_VALIDATION_ERROR, ex.getMessage(), ex);
    final BaseBusinessException paramEx =
        new InvalidParameterException(
            CommonConstant.STR_REQUEST_PARAMETER, ErrorConstant.MSG_INVALID_PARAMETER);
    return ExceptionResponseFactoryUtil.buildLocalizedBusinessErrorEntity(
        messageHelper, StandardHttpStatus.BAD_REQUEST.value(), paramEx);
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
    return ExceptionResponseFactoryUtil.buildLocalizedErrorEntity(
        io.github.natswarchuan.exception.dto.LocalizedErrorRequestDto.builder()
            .messageHelper(messageHelper).statusCode(status)
            .errorCode(SecurityConstant.ERR_FORBIDDEN).fallbackMessage(SecurityConstant.MSG_FORBIDDEN).build());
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
    return ExceptionResponseFactoryUtil.buildLocalizedErrorEntity(
        io.github.natswarchuan.exception.dto.LocalizedErrorRequestDto.builder()
            .messageHelper(messageHelper).statusCode(status)
            .errorCode(SecurityConstant.ERR_UNAUTHORIZED).fallbackMessage(SecurityConstant.MSG_UNAUTHORIZED).build());
  }

  /** Catches HTTP method not supported exceptions (405). */
  public Object handleHttpRequestMethodNotSupported(final Exception ex) {
    final int status = StandardHttpStatus.METHOD_NOT_ALLOWED.value();
    log.warn(LogConstant.LOG_WARN_BUSINESS, status, ErrorConstant.ERR_METHOD_NOT_ALLOWED, ex.getMessage(), ex);
    return ExceptionResponseFactoryUtil.buildLocalizedErrorEntity(
        io.github.natswarchuan.exception.dto.LocalizedErrorRequestDto.builder()
            .messageHelper(messageHelper).statusCode(status)
            .errorCode(ErrorConstant.ERR_METHOD_NOT_ALLOWED).fallbackMessage(ErrorConstant.MSG_METHOD_NOT_ALLOWED).build());
  }

  /** Catches unsupported HTTP media type exceptions (415). */
  public Object handleHttpMediaTypeNotSupported(final Exception ex) {
    final int status = StandardHttpStatus.UNSUPPORTED_MEDIA_TYPE.value();
    log.warn(LogConstant.LOG_WARN_BUSINESS, status, ErrorConstant.ERR_UNSUPPORTED_MEDIA_TYPE, ex.getMessage(), ex);
    return ExceptionResponseFactoryUtil.buildLocalizedErrorEntity(
        io.github.natswarchuan.exception.dto.LocalizedErrorRequestDto.builder()
            .messageHelper(messageHelper).statusCode(status)
            .errorCode(ErrorConstant.ERR_UNSUPPORTED_MEDIA_TYPE).fallbackMessage(ErrorConstant.MSG_UNSUPPORTED_MEDIA_TYPE).build());
  }

  /** Catches malformed or unreadable JSON request body exceptions (400). */
  public Object handleHttpMessageNotReadable(final Exception ex) {
    log.warn(LogConstant.LOG_VALIDATION_ERROR, ex.getMessage(), ex);
    return ExceptionResponseFactoryUtil.buildLocalizedErrorEntity(
        io.github.natswarchuan.exception.dto.LocalizedErrorRequestDto.builder()
            .messageHelper(messageHelper).statusCode(StandardHttpStatus.BAD_REQUEST.value())
            .errorCode(ErrorConstant.ERR_MALFORMED_JSON).fallbackMessage(ErrorConstant.MSG_MALFORMED_JSON).build());
  }

  /** Catches concurrency failures including locking conflicts (409 with Retry-After). */
  public Object handleConcurrencyFailure(final Exception ex) {
    final int status = StandardHttpStatus.CONFLICT.value();
    log.warn(LogConstant.LOG_CONCURRENCY_CONFLICT, status, ex.getMessage(), ex);
    final String msg =
        ExceptionResponseFactoryUtil.resolveLocalizedText(
            messageHelper,
            ErrorConstant.ERR_CONCURRENCY_CONFLICT,
            ErrorConstant.MSG_CONCURRENCY_CONFLICT);
    return ExceptionResponseFactoryUtil.buildRetryableErrorEntity(
        status, ErrorConstant.ERR_CONCURRENCY_CONFLICT, msg);
  }

  /** Catches database data integrity violations (409). */
  public Object handleDataIntegrityViolation(final Exception ex) {
    final int status = StandardHttpStatus.CONFLICT.value();
    log.warn(LogConstant.LOG_DATA_INTEGRITY_VIOLATION, status, ex.getMessage(), ex);
    return ExceptionResponseFactoryUtil.buildLocalizedErrorEntity(
        io.github.natswarchuan.exception.dto.LocalizedErrorRequestDto.builder()
            .messageHelper(messageHelper).statusCode(status)
            .errorCode(ErrorConstant.ERR_DATA_INTEGRITY_VIOLATION).fallbackMessage(ErrorConstant.MSG_DATA_INTEGRITY_VIOLATION).build());
  }

  /** Catches request payload size exceeded exceptions (413). */
  public Object handleMaxUploadSizeExceeded(final Exception ex) {
    final int status = StandardHttpStatus.PAYLOAD_TOO_LARGE.value();
    log.warn(LogConstant.LOG_PAYLOAD_TOO_LARGE, status, ex.getMessage(), ex);
    return ExceptionResponseFactoryUtil.buildLocalizedErrorEntity(
        io.github.natswarchuan.exception.dto.LocalizedErrorRequestDto.builder()
            .messageHelper(messageHelper).statusCode(status)
            .errorCode(ErrorConstant.ERR_PAYLOAD_TOO_LARGE).fallbackMessage(ErrorConstant.MSG_PAYLOAD_TOO_LARGE).build());
  }

  /** Catches Resilience4j circuit breaker trip rejections (503). */
  public Object handleCallNotPermitted(final CallNotPermittedException ex) {
    final int status = StandardHttpStatus.SERVICE_UNAVAILABLE.value();
    log.warn(LogConstant.LOG_CIRCUIT_BREAKER_OPEN, status, ex.getMessage(), ex);
    final String msg =
        ExceptionResponseFactoryUtil.resolveLocalizedText(
            messageHelper,
            ErrorConstant.ERR_CIRCUIT_BREAKER_OPEN,
            ErrorConstant.MSG_CIRCUIT_BREAKER_OPEN);
    return ExceptionResponseFactoryUtil.buildRetryableErrorEntity(
        status, ErrorConstant.ERR_CIRCUIT_BREAKER_OPEN, msg);
  }

  /** Catches Spring handler method validation exceptions (400). */
  public Object handleHandlerMethodValidation(final Exception ex) {
    log.warn(LogConstant.LOG_VALIDATION_ERROR, ex.getMessage(), ex);
    return ExceptionResponseFactoryUtil.buildLocalizedValidationEntity(
        messageHelper, ValidationErrorExtractorUtil.extractAllFieldErrors(ex));
  }

  /** Catches Spring resource not found exceptions (404). */
  public Object handleNoResourceFound(final Exception ex) {
    final int status = StandardHttpStatus.NOT_FOUND.value();
    log.warn(LogConstant.LOG_WARN_BUSINESS, status, ErrorConstant.ERR_RESOURCE_NOT_FOUND, ex.getMessage(), ex);
    return ExceptionResponseFactoryUtil.buildLocalizedNotFoundEntity(messageHelper);
  }

  /** Catches unhandled system exceptions (500). */
  public Object handleUnexpectedException(final Exception ex) {
    log.error(LogConstant.LOG_UNEXPECTED_EXCEPTION, ex.getMessage(), ex);
    return ExceptionResponseFactoryUtil.buildLocalizedErrorEntity(
        io.github.natswarchuan.exception.dto.LocalizedErrorRequestDto.builder()
            .messageHelper(messageHelper).statusCode(StandardHttpStatus.INTERNAL_SERVER_ERROR.value())
            .errorCode(ErrorConstant.ERR_INTERNAL_SERVER).fallbackMessage(ErrorConstant.MSG_INTERNAL_SERVER).build());
  }

  /** Universally dispatches any Throwable to the matching handler method. */
  public Object handleAnyException(final Throwable ex) {
    return ExceptionClassificationUtil.dispatchThrowable(this, ex);
  }

  /** Packages an {@link ApiResponse} with HTTP status code and trace ID header. */
  public <T> Object buildResponse(final int statusCode, final ApiResponse<T> response) {
    return SpringRuntimeBridge.createResponseEntity(statusCode, response.getTraceId(), response);
  }
}
