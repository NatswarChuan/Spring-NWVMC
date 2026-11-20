package io.github.natswarchuan.core.resilience.controller;


import io.github.natswarchuan.common.constant.CircuitBreakerConstant;
import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.common.constant.OpenApiConstant;
import io.github.natswarchuan.common.constant.SecurityConstant;
import io.github.natswarchuan.common.response.ApiResponse;
import io.github.natswarchuan.common.util.SurfaceAccessGuardrailUtil;
import io.github.natswarchuan.config.properties.ControllerToApiProperties;
import io.github.natswarchuan.core.annotation.AutoComponent;
import io.github.natswarchuan.core.annotation.AutoGet;
import io.github.natswarchuan.core.annotation.AutoRestController;
import io.github.natswarchuan.core.helper.DeclarativeCircuitBreakerHelper;
import io.github.natswarchuan.core.resilience.dto.CircuitBreakerStatusDto;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.List;
import lombok.extern.slf4j.Slf4j;

/**
 * System REST Controller providing real-time telemetry inspection into active Resilience4j Circuit Breakers.
 *
 * @author NatswarChuan
 * @version 0.0.1
 * @since 2026-11-07
 */
@Slf4j
@AutoComponent
@AutoRestController
@Tag(name = CircuitBreakerConstant.SWAGGER_TAG_RESILIENCE, description = CircuitBreakerConstant.SWAGGER_DESC_RESILIENCE)
public class CircuitBreakerTelemetryApiController {

  private final DeclarativeCircuitBreakerHelper circuitBreakerHelper;
  private final ControllerToApiProperties frameworkProperties;

  /**
   * Initializes controller for isolated unit tests without runtime properties binding.
   *
   * @param circuitBreakerHelper circuit breaker registry helper
   */
  public CircuitBreakerTelemetryApiController(
      final DeclarativeCircuitBreakerHelper circuitBreakerHelper) {
    this(circuitBreakerHelper, null);
  }

  /**
   * Initializes controller with container-bound framework properties enforcing Secure-by-Default
   * admin telemetry RBAC gating.
   *
   * @param circuitBreakerHelper circuit breaker registry helper
   * @param frameworkProperties bound framework configuration properties
   */
  public CircuitBreakerTelemetryApiController(
      final DeclarativeCircuitBreakerHelper circuitBreakerHelper,
      final ControllerToApiProperties frameworkProperties) {
    this.circuitBreakerHelper = circuitBreakerHelper;
    this.frameworkProperties = frameworkProperties;
  }

  /**
   * Retrieves live metrics, states, and failure rates of all registered Circuit Breakers.
   *
   * @return API response wrapping circuit breaker status list
   */
  @AutoGet(CircuitBreakerConstant.PATH_CIRCUIT_BREAKER_HEALTH)
  @Operation(
      summary = OpenApiConstant.OP_CB_SUMMARY,
      description = OpenApiConstant.OP_CB_DESC)
  @ApiResponses({
    @io.swagger.v3.oas.annotations.responses.ApiResponse(
        responseCode = OpenApiConstant.RESPONSE_200_CODE,
        description = OpenApiConstant.RESPONSE_200_DESC),
    @io.swagger.v3.oas.annotations.responses.ApiResponse(
        responseCode = OpenApiConstant.RESPONSE_401_CODE,
        description = OpenApiConstant.RESPONSE_401_DESC),
    @io.swagger.v3.oas.annotations.responses.ApiResponse(
        responseCode = OpenApiConstant.RESPONSE_403_CODE,
        description = OpenApiConstant.RESPONSE_403_DESC),
    @io.swagger.v3.oas.annotations.responses.ApiResponse(
        responseCode = OpenApiConstant.RESPONSE_500_CODE,
        description = OpenApiConstant.RESPONSE_500_DESC)
  })
  public ApiResponse<List<CircuitBreakerStatusDto>> getCircuitBreakersTelemetry() {
    log.info(CommonConstant.STR_STARTING_CIRCUIT_BREAKERS_TELEMETRY);
    SurfaceAccessGuardrailUtil.assertAdminOrDevModeAccess(
        this.frameworkProperties, SecurityConstant.RESOURCE_ADMIN_TELEMETRY);
    final List<CircuitBreakerStatusDto> statuses = circuitBreakerHelper.getAllCircuitBreakerStatuses();
    log.info(CommonConstant.STR_FINISHED_CIRCUIT_BREAKERS_TELEMETRY, statuses.size());
    return ApiResponse.success(statuses);
  }
}

