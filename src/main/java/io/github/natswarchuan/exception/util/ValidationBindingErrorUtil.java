package io.github.natswarchuan.exception.util;

import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.common.constant.ReflectionBridgeConstant;
import io.github.natswarchuan.common.response.ValidationErrorDetail;
import io.github.natswarchuan.common.util.ReflectionMetadataCacheUtil;
import java.lang.reflect.Method;
import java.util.List;
import java.util.Objects;

/**
 * Pure stateless utility extracting Spring {@code BindingResult} global object errors and nested
 * {@code FieldError} metadata from Spring 6.1+ {@code HandlerMethodValidationException} items.
 *
 * @author NatswarChuan
 * @version 0.1.6
 * @since 2026-12-28
 */
public final class ValidationBindingErrorUtil {

  private ValidationBindingErrorUtil() {
    throw new UnsupportedOperationException(CommonConstant.MSG_UTILITY_CLASS);
  }

  /**
   * Appends class-level global errors from a Spring {@code BindingResult} when present.
   *
   * @param bindingResult reflective Spring {@code BindingResult} instance
   * @param details target accumulator list of {@link ValidationErrorDetail}
   */
  public static void collectGlobalErrorsFromBinding(
      final Object bindingResult, final List<ValidationErrorDetail> details) {
    final Method getGlobalErrors =
        ReflectionMetadataCacheUtil.resolveMethod(
            bindingResult.getClass(), ReflectionBridgeConstant.METHOD_GET_GLOBAL_ERRORS);
    if (Objects.isNull(getGlobalErrors)) {
      return;
    }
    final Object rawGlobals = ValidationErrorExtractorUtil.invokeRawMethod(getGlobalErrors, bindingResult);
    if (!(rawGlobals instanceof List<?> globalErrors)) {
      return;
    }
    for (final Object globalError : globalErrors) {
      details.add(extractSingleGlobalError(globalError));
    }
  }

  /**
   * Builds a {@link ValidationErrorDetail} from a Spring class-level {@code ObjectError}.
   *
   * @param globalError reflective Spring {@code ObjectError} instance
   * @return populated {@link ValidationErrorDetail}
   */
  public static ValidationErrorDetail extractSingleGlobalError(final Object globalError) {
    final Method getObjectName =
        ReflectionMetadataCacheUtil.resolveMethod(
            globalError.getClass(), ReflectionBridgeConstant.METHOD_GET_OBJECT_NAME);
    final Method getMsg =
        ReflectionMetadataCacheUtil.resolveMethod(
            globalError.getClass(), ReflectionBridgeConstant.METHOD_GET_DEFAULT_MESSAGE);
    return ValidationErrorDetail.builder()
        .field(ValidationErrorExtractorUtil.invokeGetterAsString(getObjectName, globalError))
        .message(ValidationErrorExtractorUtil.invokeGetterAsString(getMsg, globalError))
        .build();
  }

  /**
   * Builds a {@link ValidationErrorDetail} for one {@code MessageSourceResolvable} entry,
   * preserving nested {@code FieldError} field name and rejected value when available.
   *
   * @param err reflective resolvable error or {@code FieldError}
   * @param fallbackParamName enclosing method parameter name
   * @return populated {@link ValidationErrorDetail}
   */
  public static ValidationErrorDetail buildResolvableValidationDetail(
      final Object err, final String fallbackParamName) {
    final Method getField =
        ReflectionMetadataCacheUtil.resolveMethod(
            err.getClass(), ReflectionBridgeConstant.METHOD_GET_FIELD);
    final String nestedField = ValidationErrorExtractorUtil.invokeGetterAsString(getField, err);
    if (!nestedField.isEmpty()) {
      final Method getRejected =
          ReflectionMetadataCacheUtil.resolveMethod(
              err.getClass(), ReflectionBridgeConstant.METHOD_GET_REJECTED_VALUE);
      final Method getMsg =
          ReflectionMetadataCacheUtil.resolveMethod(
              err.getClass(), ReflectionBridgeConstant.METHOD_GET_DEFAULT_MESSAGE);
      return ValidationErrorDetail.builder()
          .field(nestedField)
          .rejectedValue(ValidationErrorExtractorUtil.invokeGetterAsString(getRejected, err))
          .message(ValidationErrorExtractorUtil.invokeGetterAsString(getMsg, err))
          .build();
    }
    final Method getMsg =
        ReflectionMetadataCacheUtil.resolveMethod(
            err.getClass(), ReflectionBridgeConstant.METHOD_GET_DEFAULT_MESSAGE);
    return ValidationErrorDetail.builder()
        .field(fallbackParamName)
        .message(ValidationErrorExtractorUtil.invokeGetterAsString(getMsg, err))
        .build();
  }
}
