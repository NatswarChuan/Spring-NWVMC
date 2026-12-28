package io.github.natswarchuan.config.resolver;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JavaType;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.common.constant.ResolverConstant;
import io.github.natswarchuan.common.util.AutoBodyTypeAndValidationUtil;
import io.github.natswarchuan.common.util.AutoBodyValidationUtil;
import io.github.natswarchuan.common.util.AutoResolverTargetGuardUtil;
import io.github.natswarchuan.common.util.MethodParameterReflectionUtil;
import io.github.natswarchuan.common.util.WebRequestReflectionUtil;
import io.github.natswarchuan.core.annotation.AutoBody;
import io.github.natswarchuan.core.resolver.DynamicMethodArgumentResolver;
import jakarta.servlet.http.HttpServletRequest;
import java.io.InputStream;
import java.lang.annotation.Annotation;
import java.nio.charset.StandardCharsets;
import java.util.Objects;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

/**
 * Method argument resolver resolving method parameters annotated with {@link AutoBody}.
 *
 * <p>Reads incoming HTTP request body payload as JSON, deserializes into target parameter type
 * via {@link ObjectMapper}, and triggers Bean Validation reflectively.
 *
 * <p>Pure Java component declaring zero compile-time Spring WebMVC imports.
 *
 * @author NatswarChuan
 * @version 0.0.1
 * @since 2026-11-08
 */
@Slf4j
@RequiredArgsConstructor
public class AutoBodyMethodArgumentResolver implements DynamicMethodArgumentResolver {

  private final ObjectMapper objectMapper;
  private final Object validator;

  /** {@inheritDoc} */
  @Override
  public Object resolveArgument(final Object parameter, final Object webRequest) throws Exception {
    return resolveArgument(parameter, null, webRequest, null);
  }

  /**
   * Checks whether parameter is annotated with @AutoBody.
   *
   * @param parameter parameter metadata descriptor
   * @return true if supported
   */
  public boolean supportsParameter(final Object parameter) {
    if (Objects.isNull(parameter)) {
      return false;
    }
    final Annotation[] annotations = extractParameterAnnotations(parameter);
    for (final Annotation annotation : annotations) {
      final String simpleName = annotation.annotationType().getSimpleName();
      if (Objects.equals(simpleName, ResolverConstant.ANNOTATION_AUTO_BODY)) {
        return true;
      }
      if (Objects.equals(simpleName, ResolverConstant.ANNOTATION_FRAMEWORK_BODY)) {
        return true;
      }
      if (Objects.equals(simpleName, ResolverConstant.ANNOTATION_REQUEST_BODY)) {
        return AutoResolverTargetGuardUtil.isNwvmcManagedControllerParameter(parameter);
      }
    }
    return false;
  }

  /**
   * Resolves JSON request body into typed model object.
   *
   * @param parameter method parameter metadata
   * @param mavContainer model container
   * @param webRequest native request
   * @param binderFactory binder factory
   * @return deserialized typed object
   * @throws Exception on parsing or validation error
   */
  public Object resolveArgument(
      final Object parameter,
      final Object mavContainer,
      final Object webRequest,
      final Object binderFactory) throws Exception {
    final HttpServletRequest servletRequest = extractNativeRequest(webRequest);
    if (Objects.isNull(servletRequest)) {
      return null;
    }

    final String bodyString = readRequestBody(servletRequest);
    if (Objects.isNull(bodyString)) {
      return null;
    }
    if (bodyString.trim().isEmpty()) {
      return null;
    }

    final Class<?> paramType = extractParameterType(parameter);
    if (String.class.isAssignableFrom(paramType)) {
      return bodyString;
    }

    final String contentType = servletRequest.getContentType();
    if (isUnsupportedContentType(contentType)) {
      throwMediaTypeNotSupported(contentType);
    }

    final JavaType javaType = resolveTargetJavaType(parameter, webRequest);
    final Object targetObject;
    try {
      targetObject = objectMapper.readValue(bodyString, javaType);
    } catch (final JsonProcessingException ex) {
      throwHttpMessageNotReadable(ex, servletRequest);
      return null;
    }

    validateIfAnnotated(parameter, targetObject);
    return targetObject;
  }

  /**
   * Checks whether the supplied Content-Type header is present and not a JSON media type
   * ({@code application/json} or {@code application/*+json}).
   *
   * @param contentType HTTP Content-Type header value
   * @return true if media type is unsupported
   */
  public boolean isUnsupportedContentType(final String contentType) {
    if (Objects.isNull(contentType)) {
      return false;
    }
    final String cleanType = extractNormalizedBaseMediaType(contentType);
    if (cleanType.isEmpty()) {
      return false;
    }
    if (Objects.equals(cleanType, ResolverConstant.MEDIA_TYPE_APPLICATION_JSON)) {
      return false;
    }
    if (cleanType.startsWith(ResolverConstant.PREFIX_APPLICATION_SLASH)) {
      return !cleanType.endsWith(ResolverConstant.SUFFIX_PLUS_JSON);
    }
    return true;
  }

  /** Extracts lower-cased base media type without charset/boundary parameters. */
  public String extractNormalizedBaseMediaType(final String contentType) {
    final int semicolonIdx = contentType.indexOf(ResolverConstant.SEMICOLON_SEPARATOR);
    if (semicolonIdx >= CommonConstant.ZERO) {
      return contentType
          .substring(CommonConstant.ZERO, semicolonIdx)
          .trim()
          .toLowerCase(java.util.Locale.ROOT);
    }
    return contentType.trim().toLowerCase(java.util.Locale.ROOT);
  }

  /**
   * Resolves target JavaType for deserialization.
   *
   * @param parameter method parameter descriptor
   * @param webRequest native web request
   * @return Jackson JavaType
   */
  public JavaType resolveTargetJavaType(final Object parameter, final Object webRequest) {
    return AutoBodyTypeAndValidationUtil.resolveTargetJavaType(
        objectMapper, parameter, webRequest);
  }

  /** Reads request body stream safely into a UTF-8 string bounded to {@code 10 MiB}. */
  public String readRequestBody(final HttpServletRequest servletRequest) {
    try {
      final InputStream inputStream = servletRequest.getInputStream();
      final byte[] payload =
          inputStream.readNBytes(
              io.github.natswarchuan.common.constant.BatchCopyConstant.MAX_AUTO_BODY_BYTES
                  + CommonConstant.ONE);
      if (payload.length
          > io.github.natswarchuan.common.constant.BatchCopyConstant.MAX_AUTO_BODY_BYTES) {
        throw new io.github.natswarchuan.exception.BaseBusinessException(
            io.github.natswarchuan.common.constant.StandardHttpStatus.PAYLOAD_TOO_LARGE,
            io.github.natswarchuan.common.constant.ErrorConstant.ERR_PAYLOAD_TOO_LARGE,
            io.github.natswarchuan.common.constant.ContainerErrorConstant.MSG_413);
      }
      return new String(payload, StandardCharsets.UTF_8);
    } catch (final io.github.natswarchuan.exception.BaseBusinessException businessEx) {
      throw businessEx;
    } catch (final Exception ex) {
      log.debug(CommonConstant.STR_FAILED_TO_READ_HTTP_REQUEST_BODY, ex.getMessage(), ex);
      return null;
    }
  }

  /**
   * Executes validation if parameter is marked with Valid or Validated.
   *
   * @param parameter target method parameter
   * @param targetObject deserialized object
   * @throws Exception if validation errors occur
   */
  public void validateIfAnnotated(final Object parameter, final Object targetObject) throws Exception {
    if (Objects.isNull(targetObject)) {
      return;
    }
    if (Objects.isNull(this.validator)) {
      return;
    }
    if (!isValidationRequested(parameter)) {
      return;
    }
    AutoBodyValidationUtil.validateObject(this.validator, parameter, targetObject);
  }

  /**
   * Checks if parameter is annotated with Valid or Validated.
   *
   * @param parameter method parameter descriptor
   * @return true if validation annotation is present
   */
  public boolean isValidationRequested(final Object parameter) {
    for (final Annotation annotation : extractParameterAnnotations(parameter)) {
      final String simpleName = annotation.annotationType().getSimpleName();
      if (Objects.equals(simpleName, CommonConstant.STR_VALID)) {
        return true;
      }
      if (Objects.equals(simpleName, CommonConstant.STR_VALIDATED)) {
        return true;
      }
    }
    return false;
  }

  /**
   * Reflectively throws HttpMediaTypeNotSupportedException.
   *
   * @param contentType rejected content type
   * @throws Exception constructed exception
   */
  public void throwMediaTypeNotSupported(final String contentType) throws Exception {
    AutoBodyValidationUtil.throwMediaTypeNotSupported(contentType);
  }

  /**
   * Reflectively throws HttpMessageNotReadableException.
   *
   * @param ex JSON processing exception
   * @param servletRequest servlet request
   * @throws Exception constructed exception
   */
  public void throwHttpMessageNotReadable(
      final JsonProcessingException ex, final HttpServletRequest servletRequest) throws Exception {
    AutoBodyValidationUtil.throwHttpMessageNotReadable(ex, servletRequest);
  }

  /**
   * Extracts native HttpServletRequest from NativeWebRequest.
   *
   * @param webRequest native request
   * @return HttpServletRequest or null
   */
  public HttpServletRequest extractNativeRequest(final Object webRequest) {
    final Object nativeReq =
        WebRequestReflectionUtil.resolveNativeHttpServletRequest(webRequest);
    if (nativeReq instanceof HttpServletRequest servletRequest) {
      return servletRequest;
    }
    return null;
  }

  /**
   * Extracts parameter annotations.
   *
   * @param parameter parameter metadata
   * @return array of annotations
   */
  public Annotation[] extractParameterAnnotations(final Object parameter) {
    return MethodParameterReflectionUtil.resolveParameterAnnotations(parameter);
  }

  /**
   * Extracts parameter type class.
   *
   * @param parameter parameter metadata
   * @return parameter type
   */
  public Class<?> extractParameterType(final Object parameter) {
    return Objects.requireNonNullElse(
        MethodParameterReflectionUtil.resolveParameterType(parameter), Object.class);
  }
}
