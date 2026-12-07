package io.github.natswarchuan.exception.util;

import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.common.constant.ReflectionBridgeConstant;
import io.github.natswarchuan.common.response.ValidationErrorDetail;
import io.github.natswarchuan.common.util.ReflectionMetadataCacheUtil;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import lombok.extern.slf4j.Slf4j;

/**
 * Pure stateless utility extracting field-level validation error details reflectively from host
 * Spring binding exceptions via L1 cached metadata lookups.
 *
 * @author NatswarChuan
 * @version 0.0.1
 * @since 2026-11-15
 */
@Slf4j
public final class ValidationErrorExtractorUtil {

  private ValidationErrorExtractorUtil() {
    throw new UnsupportedOperationException(CommonConstant.MSG_UTILITY_CLASS);
  }

  /**
   * Reflectively extracts all field validation errors using L1 cached metadata lookups.
   *
   * @param ex validation exception instance
   * @return populated list of {@link ValidationErrorDetail}
   */
  public static List<ValidationErrorDetail> extractAllFieldErrors(final Object ex) {
    final List<ValidationErrorDetail> details = new ArrayList<>();
    if (Objects.isNull(ex)) {
      return details;
    }
    if (collectBindingResultFieldErrors(ex, details)) {
      return details;
    }
    collectConstraintViolationErrors(ex, details);
    collectHandlerMethodValidationErrors(ex, details);
    return details;
  }

  /**
   * Reflectively extracts Spring {@code BindingResult} field errors when available.
   *
   * @param ex validation exception instance
   * @param details accumulator list of {@link ValidationErrorDetail}
   * @return {@code true} if binding result errors were inspected
   */
  public static boolean collectBindingResultFieldErrors(
      final Object ex, final List<ValidationErrorDetail> details) {
    final Method getBindingResult =
        ReflectionMetadataCacheUtil.resolveMethod(
            ex.getClass(), ReflectionBridgeConstant.METHOD_GET_BINDING_RESULT);
    if (Objects.isNull(getBindingResult)) {
      return false;
    }
    try {
      final Object bindingResult = getBindingResult.invoke(ex);
      if (Objects.isNull(bindingResult)) {
        return false;
      }
      final Method getFieldErrors =
          ReflectionMetadataCacheUtil.resolveMethod(
              bindingResult.getClass(), ReflectionBridgeConstant.METHOD_GET_FIELD_ERRORS);
      if (Objects.isNull(getFieldErrors)) {
        return false;
      }
      collectFieldErrorsFromBinding(getFieldErrors.invoke(bindingResult), details);
      return true;
    } catch (final Exception ignored) {
      log.debug(CommonConstant.STR_REFLECTIVE_BINDING_RESULT_INSPECTION);
      return false;
    }
  }

  /**
   * Reflectively extracts field errors from Jakarta {@code ConstraintViolationException}.
   *
   * @param ex candidate constraint violation exception
   * @param details accumulator list of {@link ValidationErrorDetail}
   */
  public static void collectConstraintViolationErrors(
      final Object ex, final List<ValidationErrorDetail> details) {
    final Method getViolations =
        ReflectionMetadataCacheUtil.resolveMethod(
            ex.getClass(), ReflectionBridgeConstant.METHOD_GET_CONSTRAINT_VIOLATIONS);
    if (Objects.isNull(getViolations)) {
      return;
    }
    try {
      final Object rawSet = getViolations.invoke(ex);
      if (!(rawSet instanceof Iterable<?> iterable)) {
        return;
      }
      for (final Object violation : iterable) {
        details.add(extractSingleConstraintViolation(violation));
      }
    } catch (final Exception ignored) {
      log.debug(CommonConstant.STR_REFLECTIVE_BINDING_RESULT_INSPECTION);
    }
  }

  /**
   * Builds a {@link ValidationErrorDetail} from a Jakarta {@code ConstraintViolation}.
   *
   * @param violation constraint violation instance
   * @return populated {@link ValidationErrorDetail}
   */
  public static ValidationErrorDetail extractSingleConstraintViolation(final Object violation) {
    final Method getPath =
        ReflectionMetadataCacheUtil.resolveMethod(
            violation.getClass(), ReflectionBridgeConstant.METHOD_GET_PROPERTY_PATH);
    final Method getInvalid =
        ReflectionMetadataCacheUtil.resolveMethod(
            violation.getClass(), ReflectionBridgeConstant.METHOD_GET_INVALID_VALUE);
    final Method getMsg =
        ReflectionMetadataCacheUtil.resolveMethod(
            violation.getClass(), ReflectionBridgeConstant.METHOD_GET_MESSAGE);
    return ValidationErrorDetail.builder()
        .field(invokeGetterAsString(getPath, violation))
        .rejectedValue(invokeGetterAsString(getInvalid, violation))
        .message(invokeGetterAsString(getMsg, violation))
        .build();
  }

  /**
   * Reflectively extracts parameter validation errors from Spring 6.1+ {@code
   * HandlerMethodValidationException}.
   *
   * @param ex candidate handler method validation exception
   * @param details accumulator list of {@link ValidationErrorDetail}
   */
  public static void collectHandlerMethodValidationErrors(
      final Object ex, final List<ValidationErrorDetail> details) {
    final Method getAllResults =
        ReflectionMetadataCacheUtil.resolveMethod(
            ex.getClass(), ReflectionBridgeConstant.METHOD_GET_ALL_VALIDATION_RESULTS);
    if (Objects.isNull(getAllResults)) {
      return;
    }
    try {
      final Object rawResults = getAllResults.invoke(ex);
      if (!(rawResults instanceof Iterable<?> parameterResults)) {
        return;
      }
      for (final Object paramResult : parameterResults) {
        appendParameterValidationResult(paramResult, details);
      }
    } catch (final Exception ignored) {
      log.debug(CommonConstant.STR_REFLECTIVE_BINDING_RESULT_INSPECTION);
    }
  }

  /**
   * Appends resolvable errors for one {@code ParameterValidationResult} element.
   *
   * @param paramResult host parameter validation result object
   * @param details target accumulator list
   */
  public static void appendParameterValidationResult(
      final Object paramResult, final List<ValidationErrorDetail> details) {
    final Method getParam =
        ReflectionMetadataCacheUtil.resolveMethod(
            paramResult.getClass(), ReflectionBridgeConstant.METHOD_GET_METHOD_PARAMETER);
    final Object methodParam = invokeRawMethod(getParam, paramResult);
    String paramName = CommonConstant.EMPTY_STRING;
    if (Objects.nonNull(methodParam)) {
      final Method getName =
          ReflectionMetadataCacheUtil.resolveMethod(
              methodParam.getClass(), ReflectionBridgeConstant.METHOD_GET_PARAMETER_NAME);
      paramName = invokeGetterAsString(getName, methodParam);
    }
    final Method getResolvable =
        ReflectionMetadataCacheUtil.resolveMethod(
            paramResult.getClass(), ReflectionBridgeConstant.METHOD_GET_RESOLVABLE_ERRORS);
    final Object errorsObj = invokeRawMethod(getResolvable, paramResult);
    if (!(errorsObj instanceof Iterable<?> resolvableList)) {
      return;
    }
    for (final Object err : resolvableList) {
      final Method getMsg =
          ReflectionMetadataCacheUtil.resolveMethod(
              err.getClass(), ReflectionBridgeConstant.METHOD_GET_DEFAULT_MESSAGE);
      details.add(
          ValidationErrorDetail.builder()
              .field(paramName)
              .message(invokeGetterAsString(getMsg, err))
              .build());
    }
  }

  /**
   * Invokes a reflective zero-arg method safely returning raw object or {@code null}.
   *
   * @param method target method
   * @param target receiver instance
   * @return invocation result or {@code null}
   */
  public static Object invokeRawMethod(final Method method, final Object target) {
    if (Objects.isNull(method)) {
      return null;
    }
    try {
      return method.invoke(target);
    } catch (final Exception ignored) {
      log.debug(CommonConstant.STR_REFLECTIVE_BINDING_RESULT_INSPECTION);
      return null;
    }
  }

  /**
   * Iterates raw field error objects from binding results into structured error details.
   *
   * @param rawErrors raw list returned from binding result
   * @param details accumulator list of {@link ValidationErrorDetail}
   */
  public static void collectFieldErrorsFromBinding(
      final Object rawErrors, final List<ValidationErrorDetail> details) {
    if (rawErrors instanceof List<?> fieldErrors) {
      for (final Object fieldError : fieldErrors) {
        details.add(extractSingleFieldError(fieldError));
      }
    }
  }

  /**
   * Builds a single {@link ValidationErrorDetail} from a host {@code FieldError} instance.
   *
   * @param fieldError host FieldError object
   * @return populated {@link ValidationErrorDetail}
   */
  public static ValidationErrorDetail extractSingleFieldError(final Object fieldError) {
    final Method getField =
        ReflectionMetadataCacheUtil.resolveMethod(
            fieldError.getClass(), ReflectionBridgeConstant.METHOD_GET_FIELD);
    final Method getRejected =
        ReflectionMetadataCacheUtil.resolveMethod(
            fieldError.getClass(), ReflectionBridgeConstant.METHOD_GET_REJECTED_VALUE);
    final Method getMsg =
        ReflectionMetadataCacheUtil.resolveMethod(
            fieldError.getClass(), ReflectionBridgeConstant.METHOD_GET_DEFAULT_MESSAGE);
    final String field = invokeGetterAsString(getField, fieldError);
    final String rejectedVal = invokeGetterAsString(getRejected, fieldError);
    final String defaultMsg = invokeGetterAsString(getMsg, fieldError);
    return ValidationErrorDetail.builder()
        .field(field)
        .rejectedValue(rejectedVal)
        .message(defaultMsg)
        .build();
  }

  /**
   * Invokes a zero-arg reflective getter safely and converts non-null results into strings.
   *
   * @param method cached getter method
   * @param target target host object instance
   * @return string representation or empty string
   */
  public static String invokeGetterAsString(final Method method, final Object target) {
    if (Objects.isNull(method)) {
      return CommonConstant.EMPTY_STRING;
    }
    try {
      final Object val = method.invoke(target);
      if (Objects.nonNull(val)) {
        return String.valueOf(val);
      }
    } catch (final Exception ignored) {
      log.debug(CommonConstant.STR_REFLECTIVE_BINDING_RESULT_INSPECTION);
    }
    return CommonConstant.EMPTY_STRING;
  }
}

