package io.github.natswarchuan.module.tracing.controller;

import io.github.natswarchuan.common.constant.BridgeConstant;
import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.common.constant.OpenApiConstant;
import io.github.natswarchuan.common.constant.SecurityConstant;
import io.github.natswarchuan.common.response.ApiResponse;
import io.github.natswarchuan.common.util.SurfaceAccessGuardrailUtil;
import io.github.natswarchuan.config.properties.ControllerToApiProperties;
import io.github.natswarchuan.core.annotation.AutoComponent;
import io.github.natswarchuan.core.annotation.AutoGet;
import io.github.natswarchuan.core.annotation.AutoRestController;
import io.github.natswarchuan.module.tracing.dto.W3cTraceContextDto;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.Objects;
import org.slf4j.MDC;

/**
 * System REST controller providing observability inspection into the active W3C TraceContext
 * (RFC 9110) propagated across the current thread execution context.
 *
 * <p>Pure Java controller declaring zero compile-time Spring imports.
 *
 * @author NatswarChuan
 * @version 0.0.1
 * @since 2026-11-07
 */
@AutoComponent
@AutoRestController(path = "/api/v1/system/trace-context")
@Tag(name = OpenApiConstant.TAG_OBSERVABILITY, description = OpenApiConstant.TAG_OBSERVABILITY_DESC)
public class TraceContextSystemApiController {

  private final ControllerToApiProperties frameworkProperties;

  /** Default constructor for unit tests without runtime properties binding. */
  public TraceContextSystemApiController() {
    this(null);
  }

  /** Primary DI constructor enforcing admin gating on system trace telemetry. */
  public TraceContextSystemApiController(final ControllerToApiProperties frameworkProperties) {
    this.frameworkProperties = frameworkProperties;
  }

  /**
   * Retrieves the current W3C TraceContext parameters active in the SLF4J MDC context.
   *
   * @return response wrapping {@link W3cTraceContextDto}
   */
  @AutoGet
  @Operation(
      summary = OpenApiConstant.OP_TRACE_CTX_SUMMARY,
      description = OpenApiConstant.OP_TRACE_CTX_DESC)
  @ApiResponses({
    @io.swagger.v3.oas.annotations.responses.ApiResponse(
        responseCode = OpenApiConstant.RESPONSE_200_CODE,
        description = OpenApiConstant.RESPONSE_200_DESC),
    @io.swagger.v3.oas.annotations.responses.ApiResponse(
        responseCode = OpenApiConstant.RESPONSE_401_CODE,
        description = OpenApiConstant.RESPONSE_401_DESC),
    @io.swagger.v3.oas.annotations.responses.ApiResponse(
        responseCode = OpenApiConstant.RESPONSE_500_CODE,
        description = OpenApiConstant.RESPONSE_500_DESC)
  })
  public ApiResponse<W3cTraceContextDto> getActiveTraceContext() {
    SurfaceAccessGuardrailUtil.assertAdminOrDevModeAccess(
        this.frameworkProperties, SecurityConstant.RESOURCE_ADMIN_TELEMETRY);
    final String resolvedTraceId = resolveMdcOrDefault(
        CommonConstant.KEY_TRACE_ID,
        BridgeConstant.DEFAULT_ZERO_TRACE_ID
    );
    final String resolvedSpanId = resolveMdcOrDefault(
        CommonConstant.KEY_SPAN_ID,
        BridgeConstant.DEFAULT_ZERO_SPAN_ID
    );
    final String resolvedParentSpanId = resolveMdcOrDefault(
        CommonConstant.KEY_PARENT_SPAN_ID,
        BridgeConstant.DEFAULT_ZERO_SPAN_ID
    );

    final W3cTraceContextDto dto = W3cTraceContextDto.builder()
        .version(CommonConstant.DEFAULT_W3C_VERSION)
        .traceId(resolvedTraceId)
        .parentSpanId(resolvedParentSpanId)
        .spanId(resolvedSpanId)
        .traceFlags(CommonConstant.DEFAULT_W3C_FLAGS)
        .rawTraceparent(CommonConstant.DEFAULT_W3C_VERSION + CommonConstant.HYPHEN_SEPARATOR
            + resolvedTraceId + CommonConstant.HYPHEN_SEPARATOR
            + resolvedSpanId + CommonConstant.HYPHEN_SEPARATOR
            + CommonConstant.DEFAULT_W3C_FLAGS)
        .tracestate(CommonConstant.EMPTY_STRING)
        .build();

    return ApiResponse.success(dto);
  }

  /**
   * Resolves an MDC attribute value or returns the fallback default when absent.
   *
   * @param mdcKey MDC attribute key
   * @param fallbackValue default value when MDC key is null
   * @return resolved attribute string
   */
  public String resolveMdcOrDefault(final String mdcKey, final String fallbackValue) {
    final String val = MDC.get(mdcKey);
    if (Objects.isNull(val)) {
      return fallbackValue;
    }
    return val;
  }
}
