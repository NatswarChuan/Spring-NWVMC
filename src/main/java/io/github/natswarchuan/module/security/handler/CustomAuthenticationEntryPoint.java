package io.github.natswarchuan.module.security.handler;

import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.common.constant.StandardHttpStatus;
import io.github.natswarchuan.common.constant.StandardMediaType;
import io.github.natswarchuan.common.constant.HttpHeaderConstant;
import io.github.natswarchuan.common.constant.SecurityConstant;
import io.github.natswarchuan.common.context.DynamicHttpRequest;
import io.github.natswarchuan.common.context.DynamicHttpResponse;
import io.github.natswarchuan.common.response.ApiResponse;
import io.github.natswarchuan.common.util.UuidUtil;
import io.github.natswarchuan.core.annotation.AutoComponent;
import io.github.natswarchuan.core.bridge.DynamicServletFilterBridge;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.nio.charset.StandardCharsets;
import java.util.Objects;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.slf4j.MDC;

/**
 * Pure Java authentication entrypoint formatting HTTP 401 Unauthorized into standardized {@link ApiResponse}.
 *
 * @author NatswarChuan
 * @version 0.0.1
 * @since 2026-11-06
 */
@Slf4j
@AutoComponent
@RequiredArgsConstructor
public class CustomAuthenticationEntryPoint {

  private final ObjectMapper objectMapper;

  /**
   * Default public constructor.
   */
  public CustomAuthenticationEntryPoint() {
    this.objectMapper = new ObjectMapper();
  }

  /**
   * Formats and writes standardized 401 Unauthorized response.
   *
   * @param request HTTP request
   * @param response HTTP response
   * @param authException authentication exception descriptor
   * @throws Exception on write error
   */
  public void commence(
      final Object request,
      final Object response,
      final Exception authException) throws Exception {
    final DynamicHttpRequest req = DynamicServletFilterBridge.wrapRequest(request);
    final DynamicHttpResponse resp = DynamicServletFilterBridge.wrapResponse(response);

    log.warn(
        "Unauthorized access attempt on URI={}: {}",
        req.getRequestURI(),
        authException.getMessage()
    );

    final String traceId = resolveTraceId();
    resp.setStatus(StandardHttpStatus.UNAUTHORIZED.value());
    resp.setContentType(StandardMediaType.APPLICATION_JSON_VALUE);
    resp.setCharacterEncoding(StandardCharsets.UTF_8.name());
    resp.setHeader(HttpHeaderConstant.HEADER_TRACE_ID, traceId);

    final ApiResponse<Void> errorResponse = ApiResponse.<Void>builder()
        .code(SecurityConstant.ERR_UNAUTHORIZED)
        .message(SecurityConstant.MSG_UNAUTHORIZED)
        .traceId(traceId)
        .build();

    final String jsonBody = objectMapper.writeValueAsString(errorResponse);
    resp.getWriter().write(jsonBody);
  }

  /**
   * Resolves current trace identifier from SLF4J MDC or generates a new UUIDv7.
   *
   * @return trace ID string
   */
  public String resolveTraceId() {
    final String existingTraceId = MDC.get(CommonConstant.KEY_TRACE_ID);
    if (Objects.nonNull(existingTraceId)) {
      return existingTraceId;
    }
    return UuidUtil.generateUuidV7String();
  }
}
