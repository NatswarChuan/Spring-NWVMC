package io.github.natswarchuan.exception.handler;

import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.common.constant.ErrorConstant;
import io.github.natswarchuan.common.constant.StandardHttpStatus;
import io.github.natswarchuan.common.constant.StandardMediaTypeConstant;
import io.github.natswarchuan.common.constant.HttpHeaderConstant;
import io.github.natswarchuan.common.constant.LogConstant;
import io.github.natswarchuan.common.context.DynamicFilterChain;
import io.github.natswarchuan.common.context.DynamicHttpRequest;
import io.github.natswarchuan.common.context.DynamicHttpResponse;
import io.github.natswarchuan.common.response.ApiResponse;
import io.github.natswarchuan.common.util.UuidUtil;
import io.github.natswarchuan.core.annotation.AutoComponent;
import io.github.natswarchuan.core.annotation.OrderPriority;
import io.github.natswarchuan.core.bridge.DynamicServletFilterBridge;
import io.github.natswarchuan.core.bridge.handler.HttpFilterHandler;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.Objects;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.slf4j.MDC;

/**
 * Pure Java filter handling unhandled servlet filter exceptions and formatting into standard {@link ApiResponse}.
 *
 * <p>Implements {@link HttpFilterHandler} with zero compile-time Spring imports.
 *
 * @author NatswarChuan
 * @version 0.0.1
 * @since 2026-11-02
 */
@Slf4j
@AutoComponent
@OrderPriority(0)
@RequiredArgsConstructor
public class ServletFilterExceptionHandler implements HttpFilterHandler {

  private final ObjectMapper objectMapper;

  @Override
  public void doFilterInternal(
      final DynamicHttpRequest request,
      final DynamicHttpResponse response,
      final DynamicFilterChain filterChain) throws Exception {
    try {
      filterChain.doFilter(request, response);
    } catch (final Exception ex) {
      log.error(LogConstant.LOG_FILTER_EXCEPTION, ex.getMessage(), ex);
      writeStandardizedErrorResponse(response, ex);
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
      final Object request,
      final Object response,
      final Object filterChain) throws Exception {
    final DynamicHttpRequest req = DynamicServletFilterBridge.wrapRequest(request);
    final DynamicHttpResponse resp = DynamicServletFilterBridge.wrapResponse(response);
    final DynamicFilterChain chain = DynamicServletFilterBridge.wrapChain(filterChain);
    doFilterInternal(req, resp, chain);
  }

  /**
   * Writes standardized error response into HTTP response stream.
   *
   * @param response framework HTTP response
   * @param ex caught exception
   * @throws Exception on write error
   */
  public void writeStandardizedErrorResponse(
      final DynamicHttpResponse response,
      final Exception ex) throws Exception {
    if (Objects.isNull(response)) {
      return;
    }
    if (response.isCommitted()) {
      return;
    }
    final String traceId = resolveOrGenerateTraceId();
    response.setStatus(StandardHttpStatus.INTERNAL_SERVER_ERROR.value());
    response.setContentType(StandardMediaTypeConstant.APPLICATION_JSON_VALUE);
    response.setHeader(HttpHeaderConstant.HEADER_TRACE_ID, traceId);

    final ApiResponse<Void> errorResponse = ApiResponse.errorWithTraceId(
        ErrorConstant.ERR_INTERNAL_SERVER,
        ErrorConstant.MSG_INTERNAL_SERVER,
        traceId
    );
    response.getWriter().write(objectMapper.writeValueAsString(errorResponse));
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
