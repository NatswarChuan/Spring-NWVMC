package io.github.natswarchuan.module.timetravel.controller;

import io.github.natswarchuan.common.response.ApiResponse;
import io.github.natswarchuan.core.annotation.AutoComponent;
import io.github.natswarchuan.core.annotation.AutoGet;
import io.github.natswarchuan.core.annotation.AutoParam;
import io.github.natswarchuan.core.annotation.AutoRestController;
import io.github.natswarchuan.core.annotation.AutoVariable;
import io.github.natswarchuan.module.timetravel.constant.TimeTravelConstant;
import io.github.natswarchuan.module.timetravel.dto.HistoricalEntitySnapshotDto;
import io.github.natswarchuan.module.timetravel.helper.EntityTimeTravelReconstructionHelper;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.time.Instant;
import java.util.Objects;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

/**
 * Controller providing temporal time-travel inspection into historical entity states.
 *
 * <p>Pure Java controller declaring zero compile-time Spring imports.
 *
 * @author NatswarChuan
 * @version 0.0.1
 * @since 2026-11-07
 */
@Slf4j
@AutoComponent
@AutoRestController(path = "/api/v1/system/time-travel")
@Tag(name = "Time Travel Telemetry", description = "Endpoints for historical audit state inspection and snapshot reconstruction")
@RequiredArgsConstructor
public class TimeTravelDynamicApiController {

  private final EntityTimeTravelReconstructionHelper timeTravelHelper;

  /**
   * Reconstructs an entity snapshot at a specific point in time by replaying audit trail entries.
   *
   * @param entityName simple target entity class name
   * @param id target entity UUID identifier
   * @param timestamp ISO-8601 timestamp string
   * @return API response containing reconstructed entity snapshot
   */
  @AutoGet("/{entityName}/{id}")
  @Operation(
      summary = TimeTravelConstant.OPENAPI_TIME_TRAVEL_SUMMARY,
      description = TimeTravelConstant.OPENAPI_TIME_TRAVEL_DESCRIPTION
  )
  @ApiResponses(value = {
      @io.swagger.v3.oas.annotations.responses.ApiResponse(
          responseCode = TimeTravelConstant.RESPONSE_CODE_200,
          description = TimeTravelConstant.RESPONSE_DESC_200
      ),
      @io.swagger.v3.oas.annotations.responses.ApiResponse(
          responseCode = TimeTravelConstant.RESPONSE_CODE_404,
          description = TimeTravelConstant.RESPONSE_DESC_404
      )
  })
  public ApiResponse<HistoricalEntitySnapshotDto> getHistoricalSnapshot(
      @Parameter(description = "Target entity simple name (e.g. Order, Customer)", required = true)
      @AutoVariable("entityName") final String entityName,
      @Parameter(description = "Target entity UUID identifier", required = true)
      @AutoVariable("id") final UUID id,
      @Parameter(description = "Target historical ISO-8601 UTC timestamp", required = false)
      @AutoParam(name = "timestamp") final String timestamp) {

    log.info(TimeTravelConstant.LOG_RECONSTRUCTION_START, entityName, id, timestamp);
    Instant targetInstant = Instant.now().minusSeconds(1L);
    if (Objects.nonNull(timestamp)) {
      if (!timestamp.trim().isEmpty()) {
        targetInstant = timeTravelHelper.parseInstantSafe(timestamp.trim());
      }
    }

    final HistoricalEntitySnapshotDto snapshot = timeTravelHelper.reconstructStateAtTimestamp(
        id,
        entityName,
        new java.util.HashMap<>(),
        new java.util.ArrayList<>(),
        targetInstant
    );
    log.info(TimeTravelConstant.LOG_RECONSTRUCTION_COMPLETE, entityName, id, Integer.valueOf(0));
    return ApiResponse.success(snapshot);
  }
}
