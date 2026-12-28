package io.github.natswarchuan.exception.util;

import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.common.constant.ErrorConstant;
import io.github.natswarchuan.common.constant.StandardHttpStatus;
import io.github.natswarchuan.common.response.ApiResponse;
import io.github.natswarchuan.common.util.ReflectionMetadataCacheUtil;
import io.github.natswarchuan.exception.handler.GlobalExceptionHandler;
import java.lang.reflect.Method;
import java.util.Objects;

/**
 * Pure stateless utility translating Spring {@code ResponseStatusException} instances thrown by
 * zero-lock-in ejected controllers into standardized {@link ApiResponse} payloads preserving the
 * original HTTP status code and reason.
 *
 * @author NatswarChuan
 * @version 0.1.4
 * @since 2026-12-21
 */
public final class ResponseStatusExceptionDispatchUtil {

  private ResponseStatusExceptionDispatchUtil() {
    throw new UnsupportedOperationException(CommonConstant.MSG_UTILITY_CLASS);
  }

  /**
   * Extracts HTTP status code and reason from a {@code ResponseStatusException} reflectively and
   * returns a standardized response entity built through {@link GlobalExceptionHandler}.
   *
   * @param handler active global exception handler
   * @param ex {@code ResponseStatusException} throwable
   * @return bridged HTTP response entity preserving original status code
   */
  public static Object dispatchResponseStatusException(
      final GlobalExceptionHandler handler, final Throwable ex) {
    final int statusCode = extractStatusCode(ex);
    final String reason = extractReason(ex, statusCode);
    final String errorCode = ErrorConstant.ERR_HTTP_STATUS_PREFIX + statusCode;
    return handler.buildResponse(statusCode, ApiResponse.error(errorCode, reason));
  }

  /**
   * Reflectively extracts numeric HTTP status code from {@code getStatusCode().value()}.
   *
   * @param ex target exception instance
   * @return numeric HTTP status code, falling back to 500
   */
  public static int extractStatusCode(final Throwable ex) {
    if (Objects.isNull(ex)) {
      return StandardHttpStatus.INTERNAL_SERVER_ERROR.value();
    }
    try {
      final Method getStatus =
          ReflectionMetadataCacheUtil.resolveMethod(
              ex.getClass(), ErrorConstant.METHOD_GET_STATUS_CODE);
      if (Objects.isNull(getStatus)) {
        return StandardHttpStatus.INTERNAL_SERVER_ERROR.value();
      }
      final Object statusObj = getStatus.invoke(ex);
      if (Objects.isNull(statusObj)) {
        return StandardHttpStatus.INTERNAL_SERVER_ERROR.value();
      }
      final Method valueMethod =
          ReflectionMetadataCacheUtil.resolveMethod(
              statusObj.getClass(), ErrorConstant.METHOD_VALUE);
      if (Objects.isNull(valueMethod)) {
        return StandardHttpStatus.INTERNAL_SERVER_ERROR.value();
      }
      final Object code = valueMethod.invoke(statusObj);
      if (code instanceof Integer intCode) {
        return intCode;
      }
      return StandardHttpStatus.INTERNAL_SERVER_ERROR.value();
    } catch (final Exception ignored) {
      return StandardHttpStatus.INTERNAL_SERVER_ERROR.value();
    }
  }

  /**
   * Extracts user-facing reason message from {@code ResponseStatusException#getReason()}.
   *
   * @param ex target exception instance
   * @param statusCode resolved numeric HTTP status
   * @return non-blank reason text
   */
  public static String extractReason(final Throwable ex, final int statusCode) {
    final String reflectiveReason = extractReflectiveReason(ex);
    if (Objects.nonNull(reflectiveReason)) {
      return reflectiveReason;
    }
    final String throwableMessage = extractThrowableMessage(ex);
    if (Objects.nonNull(throwableMessage)) {
      return throwableMessage;
    }
    final StandardHttpStatus resolved = StandardHttpStatus.resolve(statusCode);
    if (Objects.nonNull(resolved)) {
      return resolved.getReasonPhrase();
    }
    return ErrorConstant.MSG_INTERNAL_SERVER;
  }

  /** Extracts {@link Throwable#getMessage()} safely when throwable is non-null. */
  public static String extractThrowableMessage(final Throwable ex) {
    if (Objects.isNull(ex)) {
      return null;
    }
    return ex.getMessage();
  }

  /** Reflectively extracts a non-blank {@code getReason()} text when available. */
  public static String extractReflectiveReason(final Throwable ex) {
    if (Objects.isNull(ex)) {
      return null;
    }
    try {
      final Method getReason =
          ReflectionMetadataCacheUtil.resolveMethod(
              ex.getClass(), ErrorConstant.METHOD_GET_REASON);
      if (Objects.isNull(getReason)) {
        return null;
      }
      final Object reason = getReason.invoke(ex);
      if (!(reason instanceof String text)) {
        return null;
      }
      if (text.isBlank()) {
        return null;
      }
      return text;
    } catch (final Exception ignored) {
      return null;
    }
  }
}
