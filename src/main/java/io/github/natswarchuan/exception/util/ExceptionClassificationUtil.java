package io.github.natswarchuan.exception.util;

import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.common.constant.ReflectionBridgeConstant;
import io.github.natswarchuan.exception.BaseBusinessException;
import io.github.natswarchuan.exception.ProxyInvocationException;
import io.github.natswarchuan.exception.handler.GlobalExceptionHandler;
import io.github.resilience4j.circuitbreaker.CallNotPermittedException;
import java.util.Objects;

/**
 * Pure stateless exception dispatcher classifying runtime throwable types by class name into
 * {@link GlobalExceptionHandler} handler invocations with low cognitive complexity.
 *
 * @author NatswarChuan
 * @version 0.0.1
 * @since 2026-11-15
 */
public final class ExceptionClassificationUtil {

  private ExceptionClassificationUtil() {
    throw new UnsupportedOperationException(CommonConstant.MSG_UTILITY_CLASS);
  }

  /**
   * Routes any throwable instance to the appropriate handler method on {@link GlobalExceptionHandler}.
   *
   * @param handler active global exception handler instance
   * @param ex caught throwable
   * @return bridged HTTP response entity
   */
  public static Object dispatchThrowable(
      final GlobalExceptionHandler handler, final Throwable ex) {
    final Throwable unwrapped = ExceptionCauseUnwrapperUtil.unwrapReflectiveWrapper(ex);
    if (Objects.isNull(unwrapped)) {
      return dispatchFallback(handler, ex);
    }
    if (unwrapped instanceof BaseBusinessException businessEx) {
      return handler.handleBusinessException(businessEx);
    }
    if (unwrapped instanceof CallNotPermittedException circuitEx) {
      return handler.handleCallNotPermitted(circuitEx);
    }
    final String exName = unwrapped.getClass().getName();
    final Object securityOrValidation = dispatchSecurityOrValidation(handler, unwrapped, exName);
    if (Objects.nonNull(securityOrValidation)) {
      return securityOrValidation;
    }
    final Object httpOrPersistence = dispatchHttpOrPersistence(handler, unwrapped, exName);
    if (Objects.nonNull(httpOrPersistence)) {
      return httpOrPersistence;
    }
    return dispatchFallback(handler, unwrapped);
  }

  /**
   * Dispatches security and validation exceptions when matched by exception class name.
   *
   * @param handler active global exception handler
   * @param ex caught throwable
   * @param exName fully qualified exception class name
   * @return bridged response entity or {@code null} when unmatched
   */
  public static Object dispatchSecurityOrValidation(
      final GlobalExceptionHandler handler, final Throwable ex, final String exName) {
    if (exName.contains(CommonConstant.STR_ACCESS_DENIED_EXCEPTION)) {
      return handler.handleAccessDeniedException((Exception) ex);
    }
    if (exName.contains(CommonConstant.STR_AUTHENTICATION_EXCEPTION)) {
      return handler.handleAuthenticationException((Exception) ex);
    }
    if (exName.contains(CommonConstant.STR_BAD_CREDENTIALS_EXCEPTION)) {
      return handler.handleAuthenticationException((Exception) ex);
    }
    if (exName.contains(CommonConstant.STR_METHOD_ARGUMENT_NOT_VALID_EXCEPTION)) {
      return handler.handleValidationException(ex);
    }
    if (Objects.equals(exName, CommonConstant.STR_JAKARTA_CONSTRAINT_VIOLATION_EX)) {
      return handler.handleValidationException(ex);
    }
    if (exName.contains(CommonConstant.STR_HANDLER_METHOD_VALIDATION_EX)) {
      return handler.handleHandlerMethodValidation((Exception) ex);
    }
    if (exName.contains(CommonConstant.STR_MISSING_SERVLET_REQUEST_PARAM_EX)) {
      return handler.handleMissingServletRequestParameter((Exception) ex);
    }
    if (exName.contains(CommonConstant.STR_METHOD_ARGUMENT_TYPE_MISMATCH_EX)) {
      return handler.handleMethodArgumentTypeMismatch((Exception) ex);
    }
    return null;
  }

  /**
   * Dispatches HTTP protocol, payload, concurrency, and persistence exceptions by class name.
   *
   * @param handler active global exception handler
   * @param ex caught throwable
   * @param exName fully qualified exception class name
   * @return bridged response entity or {@code null} when unmatched
   */
  public static Object dispatchHttpOrPersistence(
      final GlobalExceptionHandler handler, final Throwable ex, final String exName) {
    if (exName.contains(CommonConstant.STR_HTTP_REQUEST_METHOD_NOT_SUPPORTED_EX)) {
      return handler.handleHttpRequestMethodNotSupported((Exception) ex);
    }
    if (exName.contains(CommonConstant.STR_HTTP_MEDIA_TYPE_NOT_SUPPORTED_EXCEPT)) {
      return handler.handleHttpMediaTypeNotSupported((Exception) ex);
    }
    if (exName.contains(CommonConstant.STR_HTTP_MESSAGE_NOT_READABLE_EXCEPTION)) {
      return handler.handleHttpMessageNotReadable((Exception) ex);
    }
    if (exName.contains(CommonConstant.STR_MAX_UPLOAD_SIZE_EXCEEDED_EXCEPTION)) {
      return handler.handleMaxUploadSizeExceeded((Exception) ex);
    }
    if (exName.contains(CommonConstant.STR_SIZE_LIMIT_EXCEEDED_EX)) {
      return handler.handleMaxUploadSizeExceeded((Exception) ex);
    }
    if (exName.contains(CommonConstant.STR_NO_RESOURCE_FOUND_EXCEPTION)) {
      return handler.handleNoResourceFound((Exception) ex);
    }
    if (exName.contains(io.github.natswarchuan.common.constant.ErrorConstant.STR_RESPONSE_STATUS_EXCEPTION)) {
      return ResponseStatusExceptionDispatchUtil.dispatchResponseStatusException(handler, ex);
    }
    return dispatchPersistenceOrLocking(handler, ex, exName);
  }

  /** Dispatches JPA locking, integrity violation, and entity-not-found exceptions. */
  public static Object dispatchPersistenceOrLocking(
      final GlobalExceptionHandler handler, final Throwable ex, final String exName) {
    if (exName.contains(CommonConstant.STR_CONCURRENCY_FAILURE_EXCEPTION)) {
      return handler.handleConcurrencyFailure((Exception) ex);
    }
    if (exName.contains(CommonConstant.STR_OPTIMISTIC_LOCKING_FAILURE_EXCEPTION)) {
      return handler.handleConcurrencyFailure((Exception) ex);
    }
    if (exName.contains(CommonConstant.STR_OPTIMISTIC_LOCK_EXCEPTION)) {
      return handler.handleConcurrencyFailure((Exception) ex);
    }
    if (exName.contains(CommonConstant.STR_DATA_INTEGRITY_VIOLATION_EXCEPTION)) {
      return handler.handleDataIntegrityViolation((Exception) ex);
    }
    if (Objects.equals(exName, CommonConstant.STR_HIBERNATE_CONSTRAINT_VIOLATION_EX)) {
      return handler.handleDataIntegrityViolation((Exception) ex);
    }
    if (exName.contains(CommonConstant.STR_ENTITY_NOT_FOUND_EXCEPTION)) {
      return handler.handleNoResourceFound((Exception) ex);
    }
    return null;
  }

  /**
   * Handles unmatched runtime exceptions or non-Exception throwables as HTTP 500 errors.
   *
   * @param handler active global exception handler
   * @param ex caught throwable
   * @return bridged HTTP 500 response entity
   */
  public static Object dispatchFallback(
      final GlobalExceptionHandler handler, final Throwable ex) {
    if (ex instanceof Exception checkedOrRuntimeEx) {
      return handler.handleUnexpectedException(checkedOrRuntimeEx);
    }
    return handler.handleUnexpectedException(
        new ProxyInvocationException(ReflectionBridgeConstant.OP_THROWABLE_DISPATCH, ex));
  }
}
