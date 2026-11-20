package io.github.natswarchuan.module.security.handler;

import com.fasterxml.jackson.databind.ObjectMapper;
import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.common.constant.SecurityConstant;
import io.github.natswarchuan.common.constant.StandardHttpStatus;
import io.github.natswarchuan.common.context.DynamicHttpRequest;
import io.github.natswarchuan.common.helper.MessageHelper;
import io.github.natswarchuan.common.response.ApiResponse;
import io.github.natswarchuan.core.annotation.AutoComponent;
import io.github.natswarchuan.core.bridge.DynamicServletFilterBridge;
import io.github.natswarchuan.module.security.util.SecurityErrorResponseUtil;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

/**
 * Pure Java access denied handler formatting HTTP 403 Forbidden into standardized localized
 * {@link ApiResponse} envelopes.
 *
 * @author NatswarChuan
 * @version 0.0.1
 * @since 2026-11-06
 */
@Slf4j
@AutoComponent
@RequiredArgsConstructor
public class CustomAccessDeniedHandler {

  private final ObjectMapper objectMapper;
  private final MessageHelper messageHelper;

  /**
   * Initializes access denied handler with explicit Jackson serializer and fallback messaging.
   *
   * @param objectMapper host Jackson serializer
   */
  public CustomAccessDeniedHandler(final ObjectMapper objectMapper) {
    this(objectMapper, null);
  }

  /**
   * Formats and writes standardized localized 403 Forbidden response.
   *
   * @param request HTTP request
   * @param response HTTP response
   * @param accessDeniedException exception descriptor
   * @throws Exception on write error
   */
  public void handle(
      final Object request, final Object response, final Exception accessDeniedException)
      throws Exception {
    final DynamicHttpRequest req = DynamicServletFilterBridge.wrapRequest(request);
    log.warn(
        CommonConstant.STR_FORBIDDEN_ACCESS_ATTEMPT_ON_URI,
        req.getRequestURI(),
        accessDeniedException.getMessage(),
        accessDeniedException);

    final ApiResponse<Void> seedEnvelope =
        ApiResponse.error(SecurityConstant.ERR_FORBIDDEN, SecurityConstant.MSG_FORBIDDEN);
    final String jsonBody =
        SecurityErrorResponseUtil.serializeLocalizedError(
            this.objectMapper, this.messageHelper, seedEnvelope);
    SecurityErrorResponseUtil.writeSerializedErrorResponse(
        response, StandardHttpStatus.FORBIDDEN.value(), jsonBody);
  }

  /**
   * Resolves current trace identifier from SLF4J MDC or generates a new UUIDv7.
   *
   * @return trace ID string
   */
  public String resolveTraceId() {
    return SecurityErrorResponseUtil.resolveTraceId();
  }
}
