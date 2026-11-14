package io.github.natswarchuan.core.resilience.controller;

import io.github.natswarchuan.common.response.ApiResponse;
import io.github.natswarchuan.common.constant.CircuitBreakerConstant;
import io.github.natswarchuan.core.annotation.AutoComponent;
import io.github.natswarchuan.core.annotation.AutoGet;
import io.github.natswarchuan.core.annotation.AutoRestController;
import io.github.natswarchuan.core.helper.DeclarativeCircuitBreakerHelper;
import io.github.natswarchuan.core.resilience.dto.CircuitBreakerStatusDto;
import io.swagger.v3.oas.annotations.Operation;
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
      summary = "Inspect Circuit Breakers Telemetry",
      description = "Returns current state (CLOSED, OPEN, HALF_OPEN), failure rates, and call counters for all entity circuit breakers"
  )
  public ApiResponse<List<CircuitBreakerStatusDto>> getCircuitBreakersTelemetry() {
    log.info("Starting circuit breakers telemetry inspection");
    final List<CircuitBreakerStatusDto> statuses = circuitBreakerHelper.getAllCircuitBreakerStatuses();
    log.info("Finished circuit breakers telemetry inspection: totalTracked={}", statuses.size());
    return ApiResponse.success(statuses);
  }
}

