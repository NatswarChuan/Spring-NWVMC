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
 * Pure Java authentication entrypoint formatting HTTP 401 Unauthorized into standardized
 * localized {@link ApiResponse} envelopes.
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
  private final MessageHelper messageHelper;

  /**
   * Initializes authentication entrypoint with explicit Jackson serializer and fallback messaging.
   *
   * @param objectMapper host Jackson serializer
   */
  public CustomAuthenticationEntryPoint(final ObjectMapper objectMapper) {
    this(objectMapper, null);
  }

  /**
   * Formats and writes standardized localized 401 Unauthorized response.
   *
   * @param request HTTP request
   * @param response HTTP response
   * @param authException authentication exception descriptor
   * @throws Exception on write error
   */
  public void commence(
      final Object request, final Object response, final Exception authException)
      throws Exception {
    final DynamicHttpRequest req = DynamicServletFilterBridge.wrapRequest(request);
    log.warn(
        CommonConstant.STR_UNAUTHORIZED_ACCESS_ATTEMPT_ON_URI,
        req.getRequestURI(),
        authException.getMessage(),
        authException);

    final ApiResponse<Void> seedEnvelope =
        ApiResponse.error(SecurityConstant.ERR_UNAUTHORIZED, SecurityConstant.MSG_UNAUTHORIZED);
    final String jsonBody =
        SecurityErrorResponseUtil.serializeLocalizedError(
            this.objectMapper, this.messageHelper, seedEnvelope);
    SecurityErrorResponseUtil.writeSerializedErrorResponse(
        response, StandardHttpStatus.UNAUTHORIZED.value(), jsonBody);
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
