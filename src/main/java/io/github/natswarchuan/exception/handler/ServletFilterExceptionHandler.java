package io.github.natswarchuan.exception.handler;

import com.fasterxml.jackson.databind.ObjectMapper;
import io.github.natswarchuan.common.constant.BridgeConstant;
import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.common.constant.ErrorConstant;
import io.github.natswarchuan.common.constant.HttpHeaderConstant;
import io.github.natswarchuan.common.constant.LogConstant;
import io.github.natswarchuan.common.constant.StandardHttpStatus;
import io.github.natswarchuan.common.constant.StandardMediaTypeConstant;
import io.github.natswarchuan.common.context.DynamicFilterChain;
import io.github.natswarchuan.common.context.DynamicHttpRequest;
import io.github.natswarchuan.common.context.DynamicHttpResponse;
import io.github.natswarchuan.common.helper.MessageHelper;
import io.github.natswarchuan.common.response.ApiResponse;
import io.github.natswarchuan.common.util.LocaleResolutionUtil;
import io.github.natswarchuan.common.util.ReflectionMetadataCacheUtil;
import io.github.natswarchuan.common.util.UuidUtil;
import io.github.natswarchuan.core.annotation.AutoComponent;
import io.github.natswarchuan.core.annotation.OrderPriority;
import io.github.natswarchuan.core.bridge.DynamicServletFilterBridge;
import io.github.natswarchuan.core.bridge.handler.HttpFilterHandler;
import io.github.natswarchuan.exception.BaseBusinessException;
import java.lang.reflect.Method;
import java.nio.charset.StandardCharsets;
import java.util.Locale;
import java.util.Objects;
import lombok.extern.slf4j.Slf4j;
import org.slf4j.MDC;

/**
 * Pure Java filter handling unhandled servlet filter exceptions and formatting into standard {@link
 * ApiResponse}, preserving {@link BaseBusinessException} HTTP status and localized UTF-8 messages.
 *
 * <p>Implements {@link HttpFilterHandler} with zero compile-time Spring imports.
 *
 * @author NatswarChuan
 * @version 0.1.5
 * @since 2026-11-02
 */
@Slf4j
@AutoComponent
@OrderPriority(CommonConstant.ZERO)
public class ServletFilterExceptionHandler implements HttpFilterHandler {

  private final ObjectMapper objectMapper;
  private final MessageHelper messageHelper;

  /**
   * Backward-compatible constructor without explicit {@link MessageHelper}.
   *
   * @param objectMapper Jackson object mapper
   */
  public ServletFilterExceptionHandler(final ObjectMapper objectMapper) {
    this(objectMapper, new MessageHelper());
  }

  /**
   * Primary DI constructor enabling localized servlet filter error responses.
   *
   * @param objectMapper Jackson object mapper
   * @param messageHelper localization helper
   */
  public ServletFilterExceptionHandler(
      final ObjectMapper objectMapper, final MessageHelper messageHelper) {
    this.objectMapper = objectMapper;
    this.messageHelper = resolveMessageHelper(messageHelper);
  }

  /** Returns non-null {@link MessageHelper} fallback instance. */
  public MessageHelper resolveMessageHelper(final MessageHelper candidate) {
    if (Objects.nonNull(candidate)) {
      return candidate;
    }
    return new MessageHelper();
  }

  @Override
  public void doFilterInternal(
      final DynamicHttpRequest request,
      final DynamicHttpResponse response,
      final DynamicFilterChain filterChain)
      throws Exception {
    try {
      filterChain.doFilter(request, response);
    } catch (final Exception ex) {
      log.error(LogConstant.LOG_FILTER_EXCEPTION, ex.getMessage(), ex);
      writeStandardizedErrorResponse(request, response, ex);
    }
  }

  /**
   * Universal adapter method compatible with native servlet requests (jakarta or javax).
   *
   * @param request raw servlet request
   * @param response raw servlet response
   * @param filterChain raw filter chain
   * @throws Exception on filter error
   */
  public void doFilterInternal(
      final Object request, final Object response, final Object filterChain) throws Exception {
    final DynamicHttpRequest req = DynamicServletFilterBridge.wrapRequest(request);
    final DynamicHttpResponse resp = DynamicServletFilterBridge.wrapResponse(response);
    final DynamicFilterChain chain = DynamicServletFilterBridge.wrapChain(filterChain);
    doFilterInternal(req, resp, chain);
  }

  /**
   * Backward-compatible overload writing a standardized error response without request context.
   *
   * @param response framework HTTP response
   * @param ex caught exception
   * @throws Exception on write error
   */
  public void writeStandardizedErrorResponse(
      final DynamicHttpResponse response, final Exception ex) throws Exception {
    writeStandardizedErrorResponse(null, response, ex);
  }

  /**
   * Writes standardized UTF-8 localized error JSON preserving {@link BaseBusinessException} codes.
   *
   * @param request framework HTTP request (nullable)
   * @param response framework HTTP response
   * @param ex caught exception
   * @throws Exception on write error
   */
  public void writeStandardizedErrorResponse(
      final DynamicHttpRequest request,
      final DynamicHttpResponse response,
      final Exception ex)
      throws Exception {
    if (Objects.isNull(response)) {
      return;
    }
    if (response.isCommitted()) {
      return;
    }
    final BaseBusinessException businessEx = unwrapBusinessExceptionOrNull(ex);
    final int status = resolveHttpStatus(businessEx);
    final String errorCode = resolveErrorCode(businessEx);
    final String localizedMessage = resolveLocalizedErrorMessage(request, businessEx, errorCode);
    final String traceId = resolveOrGenerateTraceId();
    response.setStatus(status);
    response.setContentType(StandardMediaTypeConstant.APPLICATION_JSON_VALUE);
    response.setCharacterEncoding(StandardCharsets.UTF_8.name());
    response.setHeader(HttpHeaderConstant.HEADER_TRACE_ID, traceId);
    final ApiResponse<Void> errorResponse =
        ApiResponse.errorWithTraceId(errorCode, localizedMessage, traceId);
    response.getWriter().write(objectMapper.writeValueAsString(errorResponse));
  }

  /** Unwraps {@code ServletException} and nested causes to locate a {@link BaseBusinessException}. */
  public BaseBusinessException unwrapBusinessExceptionOrNull(final Throwable error) {
    Throwable current = error;
    for (int depth = CommonConstant.ZERO;
        depth < BridgeConstant.MAX_FILTER_UNWRAP_DEPTH;
        depth++) {
      if (Objects.isNull(current)) {
        return null;
      }
      if (current instanceof BaseBusinessException businessEx) {
        return businessEx;
      }
      current = resolveNextCause(current);
    }
    return null;
  }

  /** Extracts {@code ServletException#getRootCause()} reflectively or falls back to {@code getCause()}. */
  public Throwable resolveNextCause(final Throwable current) {
    if (!Objects.equals(current.getClass().getName(), BridgeConstant.CLASS_SERVLET_EXCEPTION)) {
      return current.getCause();
    }
    final Throwable root = invokeRootCauseReflectively(current);
    if (Objects.nonNull(root)) {
      return root;
    }
    return current.getCause();
  }

  /** Invokes {@code ServletException#getRootCause()} safely via cached reflection. */
  public Throwable invokeRootCauseReflectively(final Throwable servletError) {
    final Method rootCauseMethod =
        ReflectionMetadataCacheUtil.resolveMethod(
            servletError.getClass(), BridgeConstant.METHOD_GET_ROOT_CAUSE);
    if (Objects.isNull(rootCauseMethod)) {
      return null;
    }
    try {
      final Object root = rootCauseMethod.invoke(servletError);
      if (root instanceof Throwable rootThrowable) {
        return rootThrowable;
      }
      return null;
    } catch (final Exception ex) {
      log.debug(LogConstant.LOG_FILTER_EXCEPTION, ex.getMessage(), ex);
      return null;
    }
  }

  /** Resolves numeric HTTP status preserving {@link BaseBusinessException#getHttpStatus()}. */
  public int resolveHttpStatus(final BaseBusinessException businessEx) {
    if (Objects.isNull(businessEx)) {
      return StandardHttpStatus.INTERNAL_SERVER_ERROR.value();
    }
    final StandardHttpStatus status = businessEx.getHttpStatus();
    if (Objects.isNull(status)) {
      return StandardHttpStatus.INTERNAL_SERVER_ERROR.value();
    }
    return status.value();
  }

  /** Resolves machine-readable error code preserving {@link BaseBusinessException#getErrorCode()}. */
  public String resolveErrorCode(final BaseBusinessException businessEx) {
    if (Objects.isNull(businessEx)) {
      return ErrorConstant.ERR_INTERNAL_SERVER;
    }
    final String code = businessEx.getErrorCode();
    if (Objects.isNull(code)) {
      return ErrorConstant.ERR_INTERNAL_SERVER;
    }
    return code;
  }

  /** Resolves localized error text using request locale negotiation across all 20 languages. */
  public String resolveLocalizedErrorMessage(
      final DynamicHttpRequest request,
      final BaseBusinessException businessEx,
      final String errorCode) {
    final Locale locale = LocaleResolutionUtil.resolveDefaultSupportedLocale(request);
    final String fallback = resolveBusinessFallbackMessage(businessEx);
    return fallbackWithLocale(errorCode, locale, fallback);
  }

  /** Extracts fallback message from {@link BaseBusinessException} or default server error text. */
  public String resolveBusinessFallbackMessage(final BaseBusinessException businessEx) {
    if (Objects.isNull(businessEx)) {
      return ErrorConstant.MSG_INTERNAL_SERVER;
    }
    final String message = businessEx.getMessage();
    if (Objects.isNull(message)) {
      return ErrorConstant.MSG_INTERNAL_SERVER;
    }
    return message;
  }

  /** Resolves message using explicit request locale when available. */
  public String fallbackWithLocale(
      final String errorCode, final Locale locale, final String fallback) {
    final String localized = this.messageHelper.getMessageForLocale(errorCode, null, locale);
    if (Objects.isNull(localized)) {
      return fallback;
    }
    if (localized.isBlank()) {
      return fallback;
    }
    if (Objects.equals(localized, errorCode)) {
      return fallback;
    }
    return localized;
  }

  /**
   * Resolves traceId from SLF4J MDC or generates a new UUIDv7.
   *
   * @return trace ID string
   */
  public String resolveOrGenerateTraceId() {
    final String existing = MDC.get(CommonConstant.KEY_TRACE_ID);
    if (Objects.nonNull(existing)) {
      return existing;
    }
    return UuidUtil.generateUuidV7String();
  }
}
