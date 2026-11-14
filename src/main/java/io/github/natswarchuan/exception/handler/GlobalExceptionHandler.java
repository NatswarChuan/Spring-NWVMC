package io.github.natswarchuan.exception.handler;

import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.common.constant.ErrorConstant;
import io.github.natswarchuan.common.constant.HttpHeaderConstant;
import io.github.natswarchuan.common.constant.LogConstant;
import io.github.natswarchuan.common.constant.SecurityConstant;
import io.github.natswarchuan.common.helper.MessageHelper;
import io.github.natswarchuan.common.response.ApiResponse;
import io.github.natswarchuan.common.response.ValidationErrorDetail;
import io.github.natswarchuan.core.annotation.AutoComponent;
import io.github.natswarchuan.core.bridge.SpringRuntimeBridge;
import io.github.natswarchuan.exception.base.BaseBusinessException;
import io.github.resilience4j.circuitbreaker.CallNotPermittedException;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

/**
 * Pure Java centralized exception handler standardizing all application error responses into {@link ApiResponse}.
 *
 * <p>Operates with zero compile-time Spring imports, dynamically adapting to any host Spring or servlet runtime.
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
    log.warn(LogConstant.LOG_WARN_BUSINESS, ex.getStatusCode(), ex.getErrorCode(), ex.getMessage());

    final String[] argsArray = ex.getMessageArgs().toArray(new String[CommonConstant.ZERO]);
    String localizedMessage = messageHelper.getMessage(ex.getErrorCode(), argsArray);
    if (Objects.isNull(localizedMessage)) {
      localizedMessage = ex.getMessage();
    }
    if (localizedMessage.isEmpty()) {
      localizedMessage = ex.getMessage();
    }

    final ApiResponse<Void> apiResponse = ApiResponse.error(ex.getErrorCode(), localizedMessage);
    return buildResponse(ex.getStatusCode(), apiResponse);
  }

  /**
   * Catches input validation failures triggered by Jakarta {@code @Valid}.
   *
   * @param ex method argument validation exception
   * @return response entity with HTTP 400 Bad Request and validation error details
   */
  public Object handleValidationException(final Object ex) {
    log.warn(LogConstant.LOG_VALIDATION_ERROR, ex);

    final List<ValidationErrorDetail> details = new ArrayList<>();
    try {
      final Method getBindingResultMethod = ex.getClass().getMethod("getBindingResult");
      final Object bindingResult = getBindingResultMethod.invoke(ex);
      final Method getFieldErrorsMethod = bindingResult.getClass().getMethod("getFieldErrors");
      final List<?> fieldErrors = (List<?>) getFieldErrorsMethod.invoke(bindingResult);
      if (Objects.nonNull(fieldErrors)) {
        for (final Object fieldError : fieldErrors) {
          final String field = (String) fieldError.getClass().getMethod("getField").invoke(fieldError);
          final Object rejVal = fieldError.getClass().getMethod("getRejectedValue").invoke(fieldError);
          final String defaultMsg = (String) fieldError.getClass().getMethod("getDefaultMessage").invoke(fieldError);
          String rejectedVal = CommonConstant.EMPTY_STRING;
          if (Objects.nonNull(rejVal)) {
            rejectedVal = String.valueOf(rejVal);
          }
          final ValidationErrorDetail detail = ValidationErrorDetail.builder()
              .field(field)
              .rejectedValue(rejectedVal)
              .message(defaultMsg)
              .build();
          details.add(detail);
        }
      }
    } catch (final Exception ignored) {
      log.debug("Reflective bindingResult inspection bypassed");
    }

    final String msg = messageHelper.getMessage(
        ErrorConstant.ERR_VALIDATION_FAILED,
        new String[CommonConstant.ZERO]
    );
    final ApiResponse<List<ValidationErrorDetail>> response = ApiResponse.errorWithData(
        ErrorConstant.ERR_VALIDATION_FAILED,
        msg,
        details
    );
    return buildResponse(400, response);
  }

  /**
   * Catches missing mandatory servlet request query parameters.
   *
   * @param ex missing request parameter exception
   * @return response entity with HTTP 400 Bad Request
   */
  public Object handleMissingServletRequestParameter(final Exception ex) {
    log.warn(LogConstant.LOG_VALIDATION_ERROR, ex.getMessage());
    final ApiResponse<Void> response = ApiResponse.error(
        ErrorConstant.ERR_INVALID_PARAMETER,
        ex.getMessage()
    );
    return buildResponse(400, response);
  }

  /**
   * Catches method argument type mismatches such as invalid UUID or integer formats.
   *
   * @param ex argument type mismatch exception
   * @return response entity with HTTP 400 Bad Request
   */
  public Object handleMethodArgumentTypeMismatch(final Exception ex) {
    log.warn(LogConstant.LOG_VALIDATION_ERROR, ex.getMessage());
    final ApiResponse<Void> response = ApiResponse.error(
        ErrorConstant.ERR_INVALID_PARAMETER,
        ex.getMessage()
    );
    return buildResponse(400, response);
  }

  /**
   * Catches authorization failures when an authenticated user lacks required roles (HTTP 403 Forbidden).
   *
   * @param ex access denied exception
   * @return response entity with HTTP 403 Forbidden
   */
  public Object handleAccessDeniedException(final Exception ex) {
    log.warn(LogConstant.LOG_WARN_BUSINESS, 403, SecurityConstant.ERR_FORBIDDEN, ex.getMessage());
    final ApiResponse<Void> response = ApiResponse.error(
        SecurityConstant.ERR_FORBIDDEN,
        SecurityConstant.MSG_FORBIDDEN
    );
    return buildResponse(403, response);
  }

  /**
   * Catches authentication failures when credentials are missing or invalid (HTTP 401 Unauthorized).
   *
   * @param ex authentication exception
   * @return response entity with HTTP 401 Unauthorized
   */
  public Object handleAuthenticationException(final Exception ex) {
    log.warn(LogConstant.LOG_WARN_BUSINESS, 401, SecurityConstant.ERR_UNAUTHORIZED, ex.getMessage());
    final ApiResponse<Void> response = ApiResponse.error(
        SecurityConstant.ERR_UNAUTHORIZED,
        SecurityConstant.MSG_UNAUTHORIZED
    );
    return buildResponse(401, response);
  }

  /**
   * Catches HTTP method not supported exceptions (HTTP 405 Method Not Allowed).
   *
   * @param ex the HTTP request method not supported exception
   * @return response entity with status 405 Method Not Allowed
   */
  public Object handleHttpRequestMethodNotSupported(final Exception ex) {
    log.warn(LogConstant.LOG_WARN_BUSINESS, 405, ErrorConstant.ERR_METHOD_NOT_ALLOWED, ex.getMessage());
    final ApiResponse<Void> response = ApiResponse.error(
        ErrorConstant.ERR_METHOD_NOT_ALLOWED,
        ErrorConstant.MSG_METHOD_NOT_ALLOWED
    );
    return buildResponse(405, response);
  }

  /**
   * Catches unsupported HTTP media type exceptions (HTTP 415 Unsupported Media Type).
   *
   * @param ex the unsupported media type exception
   * @return response entity with status 415 Unsupported Media Type
   */
  public Object handleHttpMediaTypeNotSupported(final Exception ex) {
    log.warn(LogConstant.LOG_WARN_BUSINESS, 415, ErrorConstant.ERR_UNSUPPORTED_MEDIA_TYPE, ex.getMessage());
    final ApiResponse<Void> response = ApiResponse.error(
        ErrorConstant.ERR_UNSUPPORTED_MEDIA_TYPE,
        ErrorConstant.MSG_UNSUPPORTED_MEDIA_TYPE
    );
    return buildResponse(415, response);
  }

  /**
   * Catches malformed or unreadable JSON request body exceptions (HTTP 400 Bad Request).
   *
   * @param ex the message not readable exception
   * @return response entity with status 400 Bad Request
   */
  public Object handleHttpMessageNotReadable(final Exception ex) {
    log.warn(LogConstant.LOG_VALIDATION_ERROR, ex.getMessage());
    final ApiResponse<Void> response = ApiResponse.error(
        ErrorConstant.ERR_MALFORMED_JSON,
        ErrorConstant.MSG_MALFORMED_JSON
    );
    return buildResponse(400, response);
  }

  /**
   * Catches concurrency failures including optimistic and pessimistic locking conflicts (HTTP 409 Conflict).
   *
   * @param ex the concurrency failure exception
   * @return response entity with status 409 Conflict and retry headers
   */
  public Object handleConcurrencyFailure(final Exception ex) {
    log.warn(LogConstant.LOG_CONCURRENCY_CONFLICT, 409, ex.getMessage());
    final ApiResponse<Void> response = ApiResponse.error(
        ErrorConstant.ERR_CONCURRENCY_CONFLICT,
        ErrorConstant.MSG_CONCURRENCY_CONFLICT
    );
    final Map<String, String> headers = new HashMap<>();
    headers.put(HttpHeaderConstant.HEADER_TRACE_ID, response.getTraceId());
    headers.put(SecurityConstant.HEADER_RETRY_AFTER, SecurityConstant.DEFAULT_RETRY_AFTER_SECONDS);
    return SpringRuntimeBridge.createResponseEntityWithHeaders(409, headers, response);
  }

  /**
   * Catches database data integrity violations such as duplicate keys or foreign key violations (HTTP 409 Conflict).
   *
   * @param ex the data integrity violation exception
   * @return response entity with status 409 Conflict
   */
  public Object handleDataIntegrityViolation(final Exception ex) {
    log.warn(LogConstant.LOG_DATA_INTEGRITY_VIOLATION, 409, ex.getMessage());
    final ApiResponse<Void> response = ApiResponse.error(
        ErrorConstant.ERR_DATA_INTEGRITY_VIOLATION,
        ErrorConstant.MSG_DATA_INTEGRITY_VIOLATION
    );
    return buildResponse(409, response);
  }

  /**
   * Catches request payload size exceeded exceptions (HTTP 413 Payload Too Large).
   *
   * @param ex the max upload size exceeded exception
   * @return response entity with status 413 Payload Too Large
   */
  public Object handleMaxUploadSizeExceeded(final Exception ex) {
    log.warn(LogConstant.LOG_PAYLOAD_TOO_LARGE, 413, ex.getMessage());
    final ApiResponse<Void> response = ApiResponse.error(
        ErrorConstant.ERR_PAYLOAD_TOO_LARGE,
        ex.getMessage()
    );
    return buildResponse(413, response);
  }

  /**
   * Catches Resilience4j circuit breaker trip rejections (HTTP 503 Service Unavailable).
   *
   * @param ex the call not permitted exception
   * @return response entity with status 503 Service Unavailable
   */
  public Object handleCallNotPermitted(final CallNotPermittedException ex) {
    log.warn(LogConstant.LOG_CIRCUIT_BREAKER_OPEN, 503, ex.getMessage());
    final ApiResponse<Void> response = ApiResponse.error(
        ErrorConstant.ERR_CIRCUIT_BREAKER_OPEN,
        ErrorConstant.MSG_CIRCUIT_BREAKER_OPEN
    );
    final Map<String, String> headers = new HashMap<>();
    headers.put(HttpHeaderConstant.HEADER_TRACE_ID, response.getTraceId());
    headers.put(SecurityConstant.HEADER_RETRY_AFTER, SecurityConstant.DEFAULT_RETRY_AFTER_SECONDS);
    return SpringRuntimeBridge.createResponseEntityWithHeaders(503, headers, response);
  }

  /**
   * Catches Spring handler method validation exceptions (HTTP 400 Bad Request).
   *
   * @param ex handler method validation exception
   * @return response entity with status 400 Bad Request
   */
  public Object handleHandlerMethodValidation(final Exception ex) {
    log.warn(LogConstant.LOG_VALIDATION_ERROR, ex.getMessage());
    final ApiResponse<Void> response = ApiResponse.error(
        ErrorConstant.ERR_VALIDATION_FAILED,
        ErrorConstant.MSG_VALIDATION_FAILED
    );
    return buildResponse(400, response);
  }

  /**
   * Catches Spring resource not found exceptions (HTTP 404 Not Found).
   *
   * @param ex the no resource found exception
   * @return response entity with status 404 Not Found
   */
  public Object handleNoResourceFound(final Exception ex) {
    log.warn(LogConstant.LOG_WARN_BUSINESS, 404, ErrorConstant.ERR_RESOURCE_NOT_FOUND, ex.getMessage());
    final ApiResponse<Void> response = ApiResponse.error(
        ErrorConstant.ERR_RESOURCE_NOT_FOUND,
        ex.getMessage()
    );
    return buildResponse(404, response);
  }

  /**
   * Catches unhandled system exceptions and maps them to standardized HTTP 500 Internal Server Error.
   *
   * @param ex unexpected system exception
   * @return response entity with HTTP 500 Internal Server Error
   */
  public Object handleUnexpectedException(final Exception ex) {
    log.error(LogConstant.LOG_UNEXPECTED_EXCEPTION, ex.getMessage(), ex);

    final String msg = messageHelper.getMessage(
        ErrorConstant.ERR_INTERNAL_SERVER,
        new String[CommonConstant.ZERO]
    );
    final ApiResponse<Void> response = ApiResponse.error(ErrorConstant.ERR_INTERNAL_SERVER, msg);
    return buildResponse(500, response);
  }

  /**
   * Universally catches and dispatches any Throwable to the appropriate status and response format.
   *
   * @param ex throwable instance
   * @return response entity
   */
  public Object handleAnyException(final Throwable ex) {
    if (ex instanceof BaseBusinessException) {
      return handleBusinessException((BaseBusinessException) ex);
    }
    if (ex instanceof CallNotPermittedException) {
      return handleCallNotPermitted((CallNotPermittedException) ex);
    }
    final String exName = ex.getClass().getName();
    if (exName.contains("AccessDeniedException")) {
      return handleAccessDeniedException((Exception) ex);
    }
    if (exName.contains("AuthenticationException")) {
      return handleAuthenticationException((Exception) ex);
    }
    if (exName.contains("BadCredentialsException")) {
      return handleAuthenticationException((Exception) ex);
    }
    if (exName.contains("MethodArgumentNotValidException")) {
      return handleValidationException(ex);
    }
    if (exName.contains("HttpRequestMethodNotSupportedException")) {
      return handleHttpRequestMethodNotSupported((Exception) ex);
    }
    if (exName.contains("HttpMediaTypeNotSupportedException")) {
      return handleHttpMediaTypeNotSupported((Exception) ex);
    }
    if (exName.contains("HttpMessageNotReadableException")) {
      return handleHttpMessageNotReadable((Exception) ex);
    }
    if (exName.contains("ConcurrencyFailureException")) {
      return handleConcurrencyFailure((Exception) ex);
    }
    if (exName.contains("OptimisticLockingFailureException")) {
      return handleConcurrencyFailure((Exception) ex);
    }
    if (exName.contains("DataIntegrityViolationException")) {
      return handleDataIntegrityViolation((Exception) ex);
    }
    if (exName.contains("MaxUploadSizeExceededException")) {
      return handleMaxUploadSizeExceeded((Exception) ex);
    }
    if (exName.contains("NoResourceFoundException")) {
      return handleNoResourceFound((Exception) ex);
    }
    if (ex instanceof Exception) {
      return handleUnexpectedException((Exception) ex);
    }
    return handleUnexpectedException(new RuntimeException(ex));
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
