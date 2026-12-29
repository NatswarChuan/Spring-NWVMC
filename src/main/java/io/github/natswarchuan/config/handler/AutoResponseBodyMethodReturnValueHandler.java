package io.github.natswarchuan.config.handler;


import com.fasterxml.jackson.databind.ObjectMapper;
import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.common.constant.LogConstant;
import io.github.natswarchuan.common.constant.ResolverConstant;
import io.github.natswarchuan.common.response.ApiResponse;
import io.github.natswarchuan.common.util.DynamicResponseUtil;
import io.github.natswarchuan.common.util.MethodParameterReflectionUtil;
import io.github.natswarchuan.common.util.ReflectionMetadataCacheUtil;
import io.github.natswarchuan.common.util.ResponsePayloadWriterUtil;
import io.github.natswarchuan.common.util.WebRequestReflectionUtil;
import io.github.natswarchuan.core.annotation.AutoGet;
import io.github.natswarchuan.core.annotation.AutoRestController;
import io.github.natswarchuan.core.handler.DynamicMethodReturnValueHandler;
import io.github.natswarchuan.core.controller.AutoApiController;
import io.github.natswarchuan.module.storage.dto.FileDownloadDto;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.io.OutputStream;
import java.lang.annotation.Annotation;
import java.lang.reflect.Method;
import java.nio.charset.StandardCharsets;
import java.util.Objects;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

/**
 * Method return value handler serializing dynamic controller responses to JSON.
 *
 * <p>Intercepts return values from methods declaring {@link ApiResponse}, {@link AutoApiController},
 * or enclosing classes annotated with {@link AutoRestController}, streaming serialized JSON to HTTP clients.
 *
 * <p>Pure Java component declaring zero compile-time Spring WebMVC imports.
 *
 * @author NatswarChuan
 * @version 0.0.1
 * @since 2026-11-08
 */
@Slf4j
@RequiredArgsConstructor
public class AutoResponseBodyMethodReturnValueHandler implements DynamicMethodReturnValueHandler {

  private final ObjectMapper objectMapper;

  /** {@inheritDoc} */
  @Override
  public void handleReturnValue(
      final Object returnValue, final Object returnType, final Object webRequest) throws Exception {
    handleReturnValue(returnValue, returnType, null, webRequest);
  }

  /**
   * Checks whether return type is supported for JSON streaming serialization.
   *
   * @param returnType method return type descriptor
   * @return true if supported
   */
  public boolean supportsReturnType(final Object returnType) {
    if (Objects.isNull(returnType)) {
      return false;
    }
    final Class<?> paramType = extractParameterType(returnType);
    final String returnTypeName = paramType.getName();
    if (returnTypeName.contains(ResolverConstant.SSE_EMITTER_KEYWORD)) {
      return false;
    }
    if (DynamicResponseUtil.isStreamingResponseBodyClass(paramType)) {
      return false;
    }
    if (ApiResponse.class.isAssignableFrom(paramType)) {
      return true;
    }
    final Class<?> containingClass = extractContainingClass(returnType);
    if (AutoApiController.class.isAssignableFrom(containingClass)) {
      return true;
    }
    if (containingClass.isAnnotationPresent(AutoRestController.class)) {
      return true;
    }
    if (hasMethodAnnotation(returnType, AutoRestController.class)) {
      return true;
    }
    if (hasMethodAnnotation(returnType, AutoGet.class)) {
      return true;
    }
    return false;
  }

  /**
   * Serializes the return value payload directly into the HTTP response output stream.
   *
   * @param returnValue method execution outcome
   * @param returnType return type metadata
   * @param mavContainer model and view container
   * @param webRequest native web request
   * @throws IOException on I/O serialization failure
   */
  public void handleReturnValue(
      final Object returnValue,
      final Object returnType,
      final Object mavContainer,
      final Object webRequest) throws IOException {
    final Class<?> paramType = extractParameterType(returnType);
    log.info(LogConstant.START_METHOD_WITH_PARAM, ResolverConstant.METHOD_HANDLE_RETURN_VALUE, paramType.getSimpleName());
    if (Objects.nonNull(mavContainer)) {
      setRequestHandled(mavContainer, true);
    }
    final HttpServletResponse response = extractNativeResponse(webRequest);
    if (Objects.isNull(response)) {
      log.info(LogConstant.FINISH_METHOD, ResolverConstant.METHOD_HANDLE_RETURN_VALUE);
      return;
    }
    if (response.isCommitted()) {
      log.info(LogConstant.FINISH_METHOD, ResolverConstant.METHOD_HANDLE_RETURN_VALUE);
      return;
    }
    writeJsonResponsePayload(response, returnValue);
    log.info(LogConstant.FINISH_METHOD, ResolverConstant.METHOD_HANDLE_RETURN_VALUE);
  }

  /**
   * Serializes the return value payload directly into the HTTP response output stream.
   *
   * @param response servlet HTTP response
   * @param returnValue method return value object
   * @throws IOException when I/O error occurs writing bytes
   */
  public void writeJsonResponsePayload(
      final HttpServletResponse response,
      final Object returnValue) throws IOException {
    final Object effectiveValue = unwrapResponseEntityAndApplyStatus(response, returnValue);
    if (Objects.isNull(effectiveValue)) {
      response.setContentType(ResolverConstant.MEDIA_TYPE_APPLICATION_JSON_UTF8);
      response.setCharacterEncoding(ResolverConstant.CHARACTER_ENCODING_UTF8);
      return;
    }
    if (effectiveValue instanceof FileDownloadDto downloadDto) {
      writeFileDownloadResponse(response, downloadDto);
      return;
    }
    if (effectiveValue instanceof String strVal) {
      writeStringResponsePayload(response, strVal);
      return;
    }
    response.setContentType(ResolverConstant.MEDIA_TYPE_APPLICATION_JSON_UTF8);
    response.setCharacterEncoding(ResolverConstant.CHARACTER_ENCODING_UTF8);
    final OutputStream out = response.getOutputStream();
    objectMapper.writeValue(out, effectiveValue);
    out.flush();
  }

  /**
   * Writes raw string payload with resolved UTF-8 content type when unset.
   *
   * @param response servlet HTTP response
   * @param strVal string body content
   * @throws IOException when I/O error occurs writing bytes
   */
  public void writeStringResponsePayload(
      final HttpServletResponse response,
      final String strVal) throws IOException {
    if (Objects.isNull(response.getContentType())) {
      response.setContentType(resolveStringMediaType(strVal));
    }
    response.setCharacterEncoding(ResolverConstant.CHARACTER_ENCODING_UTF8);
    final byte[] bytes = strVal.getBytes(StandardCharsets.UTF_8);
    response.setContentLength(bytes.length);
    final OutputStream out = response.getOutputStream();
    out.write(bytes);
    out.flush();
  }

  /**
   * Unwraps host ResponseEntity if present, applying its HTTP status code to the servlet response
   * and returning its inner body payload.
   *
   * @param response servlet HTTP response
   * @param returnValue raw return value
   * @return unwrapped body payload or original returnValue
   */
  public Object unwrapResponseEntityAndApplyStatus(
      final HttpServletResponse response,
      final Object returnValue) {
    if (Objects.isNull(returnValue)) {
      return null;
    }
    if (!Objects.equals(returnValue.getClass().getSimpleName(), CommonConstant.STR_RESPONSE_ENTITY)) {
      return returnValue;
    }
    try {
      final Method statusMethod = ReflectionMetadataCacheUtil.resolveMethod(
          returnValue.getClass(), CommonConstant.STR_GET_STATUS_CODE);
      final Object statusObj = statusMethod.invoke(returnValue);
      if (Objects.nonNull(statusObj)) {
        final Method valueMethod = ReflectionMetadataCacheUtil.resolveMethod(
            statusObj.getClass(), CommonConstant.STR_VALUE);
        final int statusCode = (int) valueMethod.invoke(statusObj);
        response.setStatus(statusCode);
      }
      ResponsePayloadWriterUtil.copyResponseEntityHeaders(response, returnValue);
      final Method bodyMethod = ReflectionMetadataCacheUtil.resolveMethod(
          returnValue.getClass(), CommonConstant.STR_GET_BODY);
      return bodyMethod.invoke(returnValue);
    } catch (final Exception ex) {
      return returnValue;
    }
  }

  /**
   * Streams binary file download payload and headers into the HTTP servlet response.
   *
   * @param response servlet HTTP response
   * @param downloadDto binary download payload descriptor
   * @throws IOException when I/O error occurs writing bytes
   */
  public void writeFileDownloadResponse(
      final HttpServletResponse response,
      final FileDownloadDto downloadDto) throws IOException {
    ResponsePayloadWriterUtil.writeFileDownloadResponse(response, downloadDto);
  }

  /**
   * Reflectively extracts return type Class from MethodParameter descriptor.
   *
   * @param returnType parameter descriptor
   * @return resolved class
   */
  public Class<?> extractParameterType(final Object returnType) {
    return Objects.requireNonNullElse(
        MethodParameterReflectionUtil.resolveParameterType(returnType), Object.class);
  }

  /**
   * Reflectively extracts containing controller class.
   *
   * @param returnType parameter descriptor
   * @return containing class
   */
  public Class<?> extractContainingClass(final Object returnType) {
    return MethodParameterReflectionUtil.resolveContainingClass(returnType);
  }

  /**
   * Reflectively checks if method has the target annotation.
   *
   * @param returnType parameter descriptor
   * @param annotationClass target annotation class
   * @return true if present
   */
  public boolean hasMethodAnnotation(
      final Object returnType, final Class<? extends Annotation> annotationClass) {
    return MethodParameterReflectionUtil.hasMethodAnnotation(returnType, annotationClass);
  }

  /**
   * Reflectively marks request handled on ModelAndViewContainer.
   *
   * @param mavContainer container instance
   * @param handled flag
   */
  public void setRequestHandled(final Object mavContainer, final boolean handled) {
    MethodParameterReflectionUtil.setRequestHandled(mavContainer, handled);
  }

  /**
   * Extracts HttpServletResponse from NativeWebRequest.
   *
   * @param webRequest native request
   * @return HttpServletResponse instance
   */
  public HttpServletResponse extractNativeResponse(final Object webRequest) {
    final Object nativeResp =
        WebRequestReflectionUtil.resolveNativeHttpServletResponse(webRequest);
    if (nativeResp instanceof HttpServletResponse servletResponse) {
      return servletResponse;
    }
    return null;
  }

  /**
   * Resolves the appropriate MIME Content-Type for a raw String response payload.
   *
   * @param strVal raw string response
   * @return MIME content type with UTF-8 charset
   */
  public String resolveStringMediaType(final String strVal) {
    return ResponsePayloadWriterUtil.resolveStringMediaType(strVal);
  }
}
