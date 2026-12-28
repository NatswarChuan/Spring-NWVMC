package io.github.natswarchuan.common.util;

import com.fasterxml.jackson.core.JsonProcessingException;
import io.github.natswarchuan.common.constant.BridgeConstant;
import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.common.constant.ResolverConstant;
import io.github.natswarchuan.common.constant.StandardMediaTypeConstant;
import io.github.natswarchuan.exception.InvalidParameterException;
import jakarta.servlet.http.HttpServletRequest;
import java.lang.reflect.Constructor;
import java.lang.reflect.Method;
import java.util.List;
import java.util.Objects;

/**
 * Pure Java reflection utility executing Bean Validation and constructing Spring WebMVC
 * media-type or message-readability exceptions for {@code AutoBodyMethodArgumentResolver}.
 *
 * @author NatswarChuan
 * @version 0.0.1
 * @since 2026-11-15
 */
public final class AutoBodyValidationUtil {

  private AutoBodyValidationUtil() {
    throw new UnsupportedOperationException(CommonConstant.MSG_UTILITY_CLASS);
  }

  /**
   * Executes Spring Validator reflectively and throws {@code MethodArgumentNotValidException}.
   *
   * <p><strong>Note:</strong> Direct collection payloads (e.g., {@code List<T>}) are not validated
   * element-by-element by {@code BeanPropertyBindingResult}; wrap batch items inside a request DTO
   * annotated with {@code @Valid List<T>} for automatic Jakarta element validation.
   *
   * @param validator host Spring validator instance
   * @param parameter target method parameter
   * @param targetObject deserialized payload object
   * @throws Exception when validation errors are detected
   */
  public static void validateObject(
      final Object validator, final Object parameter, final Object targetObject)
      throws Exception {
    final String targetName = resolveBindingTargetName(parameter);
    final Class<?> bindingResultClass = ReflectionMetadataCacheUtil.resolveClass(
        BridgeConstant.CLASS_BEAN_PROPERTY_BINDING_RESULT);
    final Object bindingResult = ReflectionMetadataCacheUtil
        .resolveConstructor(bindingResultClass, Object.class, String.class)
        .newInstance(targetObject, targetName);
    final Class<?> springErrorsClass =
        ReflectionMetadataCacheUtil.resolveClass(BridgeConstant.CLASS_SPRING_ERRORS);
    final Method validateMethod = ReflectionMetadataCacheUtil.resolveMethod(
        validator.getClass(), CommonConstant.STR_VALIDATE, Object.class, springErrorsClass);
    validateMethod.invoke(validator, targetObject, bindingResult);

    final Method hasErrors = ReflectionMetadataCacheUtil.resolveMethod(
        bindingResult.getClass(), CommonConstant.STR_HAS_ERRORS);
    if (Boolean.TRUE.equals(hasErrors.invoke(bindingResult))) {
      throwValidationBindingException(parameter, bindingResult);
    }
  }

  /**
   * Resolves a non-blank binding object name for validation reporting.
   *
   * @param parameter method parameter descriptor
   * @return resolved target name or framework default
   */
  public static String resolveBindingTargetName(final Object parameter) {
    final String targetName = MethodParameterReflectionUtil.resolveParameterName(parameter);
    if (Objects.isNull(targetName)) {
      return ResolverConstant.DEFAULT_BINDING_TARGET_NAME;
    }
    if (targetName.isEmpty()) {
      return ResolverConstant.DEFAULT_BINDING_TARGET_NAME;
    }
    return targetName;
  }

  /**
   * Instantiates and throws Spring {@code MethodArgumentNotValidException} via cached metadata.
   *
   * @param parameter method parameter descriptor
   * @param bindingResult populated Spring BindingResult instance
   * @throws Exception constructed validation exception
   */
  public static void throwValidationBindingException(
      final Object parameter, final Object bindingResult) throws Exception {
    final Class<?> exClass =
        ReflectionMetadataCacheUtil.resolveClass(BridgeConstant.CLASS_METHOD_ARGUMENT_NOT_VALID_EX);
    final Class<?> methodParamClass =
        ReflectionMetadataCacheUtil.resolveClass(BridgeConstant.CLASS_METHOD_PARAMETER);
    final Class<?> bindingResultInterface =
        ReflectionMetadataCacheUtil.resolveClass(BridgeConstant.CLASS_BINDING_RESULT);
    throw (Exception) ReflectionMetadataCacheUtil
        .resolveConstructor(exClass, methodParamClass, bindingResultInterface)
        .newInstance(parameter, bindingResult);
  }

  /**
   * Reflectively throws {@code HttpMediaTypeNotSupportedException}.
   *
   * @param contentType rejected content type
   * @throws Exception constructed exception
   */
  public static void throwMediaTypeNotSupported(final String contentType) throws Exception {
    final Class<?> exClass =
        ReflectionMetadataCacheUtil.resolveClass(BridgeConstant.CLASS_MEDIA_TYPE_NOT_SUPPORTED_EX);
    final Class<?> mediaTypeClass =
        ReflectionMetadataCacheUtil.resolveClass(BridgeConstant.CLASS_MEDIA_TYPE);
    final Method parse = ReflectionMetadataCacheUtil.resolveMethod(
        mediaTypeClass, CommonConstant.STR_PARSE_MEDIA_TYPE, String.class);
    final Constructor<?> ctor =
        ReflectionMetadataCacheUtil.resolveConstructor(exClass, mediaTypeClass, List.class);
    if (Objects.isNull(parse)) {
      throw new InvalidParameterException(
          CommonConstant.STR_UNSUPPORTED_MEDIA_TYPE, String.valueOf(contentType));
    }
    if (Objects.isNull(ctor)) {
      throw new InvalidParameterException(
          CommonConstant.STR_UNSUPPORTED_MEDIA_TYPE, String.valueOf(contentType));
    }
    final Object parsed = parse.invoke(null, contentType);
    final Object json = parse.invoke(null, StandardMediaTypeConstant.APPLICATION_JSON_VALUE);
    throw (Exception) ctor.newInstance(parsed, List.of(json));
  }

  /**
   * Reflectively throws {@code HttpMessageNotReadableException}.
   *
   * @param ex JSON processing exception
   * @param servletRequest servlet request
   * @throws Exception constructed exception
   */
  public static void throwHttpMessageNotReadable(
      final JsonProcessingException ex, final HttpServletRequest servletRequest) throws Exception {
    final Class<?> exClass =
        ReflectionMetadataCacheUtil.resolveClass(BridgeConstant.CLASS_MESSAGE_NOT_READABLE_EX);
    final Class<?> reqClass =
        ReflectionMetadataCacheUtil.resolveClass(BridgeConstant.CLASS_HTTP_INPUT_MESSAGE);
    final Class<?> servletReqClass =
        ReflectionMetadataCacheUtil.resolveClass(BridgeConstant.CLASS_SERVLET_SERVER_HTTP_REQUEST);
    final Constructor<?> servletCtor =
        ReflectionMetadataCacheUtil.resolveConstructor(servletReqClass, HttpServletRequest.class);
    final Constructor<?> exCtor = ReflectionMetadataCacheUtil.resolveConstructor(
        exClass, String.class, Throwable.class, reqClass);
    if (Objects.isNull(servletCtor)) {
      throw new InvalidParameterException(
          CommonConstant.METHOD_CREATE, String.valueOf(ex.getMessage()));
    }
    if (Objects.isNull(exCtor)) {
      throw new InvalidParameterException(
          CommonConstant.METHOD_CREATE, String.valueOf(ex.getMessage()));
    }
    final Object reqObj = servletCtor.newInstance(servletRequest);
    throw (Exception) exCtor.newInstance(ex.getMessage(), ex, reqObj);
  }
}

