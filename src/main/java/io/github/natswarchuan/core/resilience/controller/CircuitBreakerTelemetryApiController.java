package io.github.natswarchuan.core.resilience.controller;


import io.github.natswarchuan.common.constant.CircuitBreakerConstant;
import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.common.constant.OpenApiConstant;
import io.github.natswarchuan.common.response.ApiResponse;
import io.github.natswarchuan.core.annotation.AutoComponent;
import io.github.natswarchuan.core.annotation.AutoGet;
import io.github.natswarchuan.core.annotation.AutoRestController;
import io.github.natswarchuan.core.helper.DeclarativeCircuitBreakerHelper;
import io.github.natswarchuan.core.resilience.dto.CircuitBreakerStatusDto;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.List;
import lombok.RequiredArgsConstructor;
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
@RequiredArgsConstructor
@Tag(name = CircuitBreakerConstant.SWAGGER_TAG_RESILIENCE, description = CircuitBreakerConstant.SWAGGER_DESC_RESILIENCE)
public class CircuitBreakerTelemetryApiController {

  private final DeclarativeCircuitBreakerHelper circuitBreakerHelper;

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
    final List<CircuitBreakerStatusDto> statuses = circuitBreakerHelper.getAllCircuitBreakerStatuses();
    log.info(CommonConstant.STR_FINISHED_CIRCUIT_BREAKERS_TELEMETRY, statuses.size());
    return ApiResponse.success(statuses);
  }
}

