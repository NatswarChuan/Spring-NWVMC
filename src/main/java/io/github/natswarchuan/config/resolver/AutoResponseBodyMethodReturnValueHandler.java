package io.github.natswarchuan.config.resolver;

import com.fasterxml.jackson.databind.ObjectMapper;
import io.github.natswarchuan.common.constant.ApiEndpointConstant;
import io.github.natswarchuan.common.constant.LogConstant;
import io.github.natswarchuan.common.constant.ResolverConstant;
import io.github.natswarchuan.common.response.ApiResponse;
import io.github.natswarchuan.core.annotation.AutoGet;
import io.github.natswarchuan.core.annotation.AutoRestController;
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
public class AutoResponseBodyMethodReturnValueHandler {

  private final ObjectMapper objectMapper;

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
      if (Objects.isNull(response.getContentType())) {
        response.setContentType(resolveStringMediaType(strVal));
      }
      response.setCharacterEncoding(ResolverConstant.CHARACTER_ENCODING_UTF8);
      final byte[] bytes = strVal.getBytes(StandardCharsets.UTF_8);
      response.setContentLength(bytes.length);
      final OutputStream out = response.getOutputStream();
      out.write(bytes);
      out.flush();
      return;
    }
    response.setContentType(ResolverConstant.MEDIA_TYPE_APPLICATION_JSON_UTF8);
    response.setCharacterEncoding(ResolverConstant.CHARACTER_ENCODING_UTF8);
    final OutputStream out = response.getOutputStream();
    objectMapper.writeValue(out, effectiveValue);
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
    if (!Objects.equals(returnValue.getClass().getSimpleName(), "ResponseEntity")) {
      return returnValue;
    }
    try {
      final Object statusObj = returnValue.getClass().getMethod("getStatusCode").invoke(returnValue);
      if (Objects.nonNull(statusObj)) {
        final int statusCode = (int) statusObj.getClass().getMethod("value").invoke(statusObj);
        response.setStatus(statusCode);
      }
      return returnValue.getClass().getMethod("getBody").invoke(returnValue);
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
    if (Objects.nonNull(downloadDto.getContentType())) {
      response.setContentType(downloadDto.getContentType());
    }
    if (Objects.nonNull(downloadDto.getFileName())) {
      response.setHeader("Content-Disposition", "attachment; filename=\"" + downloadDto.getFileName() + "\"");
    }
    if (Objects.nonNull(downloadDto.getEtag())) {
      response.setHeader("ETag", downloadDto.getEtag());
    }
    final byte[] contentBytes = downloadDto.getContentBytes();
    if (Objects.nonNull(contentBytes)) {
      response.setContentLength(contentBytes.length);
      final OutputStream out = response.getOutputStream();
      out.write(contentBytes);
      out.flush();
    }
  }

  /**
   * Reflectively extracts return type Class from MethodParameter descriptor.
   *
   * @param returnType parameter descriptor
   * @return resolved class
   */
  public Class<?> extractParameterType(final Object returnType) {
    if (Objects.isNull(returnType)) {
      return Object.class;
    }
    try {
      final Method method = returnType.getClass().getMethod("getParameterType");
      return (Class<?>) method.invoke(returnType);
    } catch (final Exception ex) {
      return Object.class;
    }
  }

  /**
   * Reflectively extracts containing controller class.
   *
   * @param returnType parameter descriptor
   * @return containing class
   */
  public Class<?> extractContainingClass(final Object returnType) {
    if (Objects.isNull(returnType)) {
      return Object.class;
    }
    try {
      final Method method = returnType.getClass().getMethod("getContainingClass");
      return (Class<?>) method.invoke(returnType);
    } catch (final Exception ex) {
      return Object.class;
    }
  }

  /**
   * Reflectively checks if method has the target annotation.
   *
   * @param returnType parameter descriptor
   * @param annotationClass target annotation class
   * @return true if present
   */
  public boolean hasMethodAnnotation(final Object returnType, final Class<? extends Annotation> annotationClass) {
    if (Objects.isNull(returnType)) {
      return false;
    }
    try {
      final Method method = returnType.getClass().getMethod("hasMethodAnnotation", Class.class);
      return (Boolean) method.invoke(returnType, annotationClass);
    } catch (final Exception ex) {
      return false;
    }
  }

  /**
   * Reflectively marks request handled on ModelAndViewContainer.
   *
   * @param mavContainer container instance
   * @param handled flag
   */
  public void setRequestHandled(final Object mavContainer, final boolean handled) {
    try {
      final Method method = mavContainer.getClass().getMethod("setRequestHandled", boolean.class);
      method.invoke(mavContainer, handled);
    } catch (final Exception ignored) {
      // Ignored
    }
  }

  /**
   * Reflectively extracts HttpServletResponse from NativeWebRequest.
   *
   * @param webRequest native request
   * @return HttpServletResponse instance
   */
  public HttpServletResponse extractNativeResponse(final Object webRequest) {
    if (Objects.isNull(webRequest)) {
      return null;
    }
    try {
      final Method method = webRequest.getClass().getMethod("getNativeResponse", Class.class);
      return (HttpServletResponse) method.invoke(webRequest, HttpServletResponse.class);
    } catch (final Exception ex) {
      return null;
    }
  }

  /**
   * Resolves the appropriate MIME Content-Type for a raw String response payload.
   *
   * @param strVal raw string response
   * @return MIME content type with UTF-8 charset
   */
  public String resolveStringMediaType(final String strVal) {
    if (Objects.isNull(strVal)) {
      return ApiEndpointConstant.MEDIA_TYPE_TEXT_CSV_UTF8;
    }
    final String trimmed = strVal.trim();
    if (trimmed.startsWith("<!DOCTYPE html")) {
      return "text/html;charset=UTF-8";
    }
    if (trimmed.startsWith("<html")) {
      return "text/html;charset=UTF-8";
    }
    if (trimmed.startsWith("//")) {
      return "text/plain;charset=UTF-8";
    }
    if (trimmed.startsWith("\"\"\"")) {
      return "text/plain;charset=UTF-8";
    }
    return ApiEndpointConstant.MEDIA_TYPE_TEXT_CSV_UTF8;
  }
}
