package io.github.natswarchuan.exception;

import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.common.constant.StandardHttpStatus;
import io.github.natswarchuan.common.util.ReflectionMetadataCacheUtil;
import java.lang.reflect.Method;
import java.util.Collections;
import java.util.List;
import java.util.Objects;
import lombok.Getter;

/**
 * Universal Pure Java base business exception class.
 *
 * <p>Encloses a {@link StandardHttpStatus}, an {@code errorCode} for i18n resolution,
 * and optional interpolation arguments without any compile-time Spring imports.
 *
 * @author NatswarChuan
 * @version 0.0.1
 * @since 2026-11-06
 */
@Getter
public class BaseBusinessException extends RuntimeException {

  private final StandardHttpStatus httpStatus;
  private final String errorCode;
  private final List<String> messageArgs;

  /**
   * Initializes base business exception with HTTP status, error code, and default message.
   *
   * @param httpStatus pure Java HTTP status representation
   * @param errorCode error code identifier for i18n
   * @param message default error message
   */
  public BaseBusinessException(
      final StandardHttpStatus httpStatus,
      final String errorCode,
      final String message) {
    super(message);
    this.httpStatus = Objects.requireNonNull(httpStatus, CommonConstant.STR_HTTP_STATUS_CANNOT_BE_NULL);
    this.errorCode = Objects.requireNonNull(errorCode, CommonConstant.STR_ERROR_CODE_CANNOT_BE_NULL);
    this.messageArgs = Collections.emptyList();
  }

  /**
   * Initializes base business exception with numeric HTTP status code, error code, and default message.
   *
   * @param statusCode numeric HTTP status code
   * @param errorCode error code identifier for i18n
   * @param message default error message
   */
  public BaseBusinessException(
      final int statusCode,
      final String errorCode,
      final String message) {
    this(StandardHttpStatus.valueOf(statusCode), errorCode, message);
  }

  /**
   * Initializes base business exception with arbitrary status representation (e.g. Spring HttpStatus).
   *
   * @param status arbitrary HTTP status object or integer
   * @param errorCode error code identifier for i18n
   * @param message default error message
   */
  public BaseBusinessException(
      final Object status,
      final String errorCode,
      final String message) {
    this(resolveHttpStatus(status), errorCode, message);
  }

  /**
   * Initializes base business exception with interpolation arguments for i18n.
   *
   * @param httpStatus pure Java HTTP status representation
   * @param errorCode error code identifier for i18n
   * @param messageArgs list of string arguments for message formatting
   */
  public BaseBusinessException(
      final StandardHttpStatus httpStatus,
      final String errorCode,
      final List<String> messageArgs) {
    super(resolveMessageFromArgs(errorCode, messageArgs));
    this.httpStatus = Objects.requireNonNull(httpStatus, CommonConstant.STR_HTTP_STATUS_CANNOT_BE_NULL);
    this.errorCode = Objects.requireNonNull(errorCode, CommonConstant.STR_ERROR_CODE_CANNOT_BE_NULL);
    if (Objects.isNull(messageArgs)) {
      this.messageArgs = Collections.emptyList();
    } else {
      this.messageArgs = List.copyOf(messageArgs);
    }
  }

  /**
   * Initializes base business exception with numeric status code and i18n arguments.
   *
   * @param statusCode numeric HTTP status code
   * @param errorCode error code identifier for i18n
   * @param messageArgs list of string arguments for message formatting
   */
  public BaseBusinessException(
      final int statusCode,
      final String errorCode,
      final List<String> messageArgs) {
    this(StandardHttpStatus.valueOf(statusCode), errorCode, messageArgs);
  }

  /**
   * Initializes base business exception with arbitrary status representation and i18n arguments.
   *
   * @param status arbitrary HTTP status object or integer
   * @param errorCode error code identifier for i18n
   * @param messageArgs list of string arguments for message formatting
   */
  public BaseBusinessException(
      final Object status,
      final String errorCode,
      final List<String> messageArgs) {
    this(resolveHttpStatus(status), errorCode, messageArgs);
  }

  /**
   * Dynamically resolves an arbitrary status object (StandardHttpStatus, Spring HttpStatus, or Number) into StandardHttpStatus.
   *
   * @param status status object or number
   * @return resolved StandardHttpStatus instance
   */
  public static StandardHttpStatus resolveHttpStatus(final Object status) {
    if (Objects.isNull(status)) {
      return StandardHttpStatus.INTERNAL_SERVER_ERROR;
    }
    if (status instanceof StandardHttpStatus standardHttpStatus) {
      return standardHttpStatus;
    }
    if (status instanceof Number number) {
      return StandardHttpStatus.valueOf(number.intValue());
    }
    try {
      final Method valueMethod =
          ReflectionMetadataCacheUtil.resolveMethod(status.getClass(), CommonConstant.STR_VALUE);
      if (Objects.isNull(valueMethod)) {
        return StandardHttpStatus.INTERNAL_SERVER_ERROR;
      }
      final Object val = valueMethod.invoke(status);
      if (val instanceof Number num) {
        return StandardHttpStatus.valueOf(num.intValue());
      }
    } catch (final Exception ignored) {
      // Fallback
    }
    return StandardHttpStatus.INTERNAL_SERVER_ERROR;
  }

  /**
   * Gets the numeric HTTP status code value.
   *
   * @return integer HTTP status
   */
  public int getStatusCode() {
    return this.httpStatus.value();
  }

  /**
   * Resolves default message from message arguments or error code.
   *
   * @param errorCode error code
   * @param messageArgs list of arguments
   * @return resolved message string
   */
  public static String resolveMessageFromArgs(
      final String errorCode,
      final List<String> messageArgs) {
    if (Objects.isNull(messageArgs)) {
      return errorCode;
    }
    if (messageArgs.isEmpty()) {
      return errorCode;
    }
    return messageArgs.get(messageArgs.size() - CommonConstant.ONE);
  }
}
