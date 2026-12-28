package io.github.natswarchuan.module.timetravel.controller;

import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.common.constant.SecurityConstant;
import io.github.natswarchuan.common.response.ApiResponse;
import io.github.natswarchuan.common.util.SurfaceAccessGuardrailUtil;
import io.github.natswarchuan.config.properties.ControllerToApiProperties;
import io.github.natswarchuan.core.annotation.AutoComponent;
import io.github.natswarchuan.core.annotation.AutoGet;
import io.github.natswarchuan.core.annotation.AutoParam;
import io.github.natswarchuan.core.annotation.AutoRestController;
import io.github.natswarchuan.core.annotation.AutoVariable;
import io.github.natswarchuan.module.timetravel.constant.TimeTravelConstant;
import io.github.natswarchuan.module.timetravel.dto.HistoricalEntitySnapshotDto;
import io.github.natswarchuan.module.timetravel.dto.TimeTravelReconstructionRequestDto;
import io.github.natswarchuan.module.timetravel.helper.EntityTimeTravelReconstructionHelper;
import io.github.natswarchuan.module.timetravel.helper.TimeTravelSnapshotQueryHelper;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.time.Instant;
import java.util.ArrayList;
import java.util.HashMap;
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
public class TimeTravelDynamicApiController {

  private final EntityTimeTravelReconstructionHelper timeTravelHelper;
  private final ControllerToApiProperties frameworkProperties;
  private final TimeTravelSnapshotQueryHelper snapshotQueryHelper;

  /** Backward-compatible constructor for isolated unit tests without properties binding. */
  public TimeTravelDynamicApiController(
      final EntityTimeTravelReconstructionHelper timeTravelHelper) {
    this(timeTravelHelper, null, null);
  }

  /** Backward-compatible constructor binding properties without live store query helper. */
  public TimeTravelDynamicApiController(
      final EntityTimeTravelReconstructionHelper timeTravelHelper,
      final ControllerToApiProperties frameworkProperties) {
    this(timeTravelHelper, frameworkProperties, null);
  }

  /** Primary DI constructor enforcing RBAC, tenancy, RLS, field masking, and audit replay. */
  public TimeTravelDynamicApiController(
      final EntityTimeTravelReconstructionHelper timeTravelHelper,
      final ControllerToApiProperties frameworkProperties,
      final TimeTravelSnapshotQueryHelper snapshotQueryHelper) {
    this.timeTravelHelper = timeTravelHelper;
    this.frameworkProperties = frameworkProperties;
    this.snapshotQueryHelper = snapshotQueryHelper;
  }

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
      @AutoParam(name = "timestamp", required = false) final String timestamp) {

    log.info(TimeTravelConstant.LOG_RECONSTRUCTION_START, entityName, id, timestamp);
    SurfaceAccessGuardrailUtil.assertAdminOrDevModeAccess(
        this.frameworkProperties, SecurityConstant.RESOURCE_ADMIN_TELEMETRY);
    final Instant targetInstant = timeTravelHelper.resolveTargetInstant(timestamp);
    final HistoricalEntitySnapshotDto snapshot;
    if (Objects.nonNull(this.snapshotQueryHelper)) {
      snapshot = this.snapshotQueryHelper.querySecuredSnapshot(entityName, id, targetInstant);
    } else {
      snapshot =
          timeTravelHelper.reconstructStateAtTimestamp(
              TimeTravelReconstructionRequestDto.builder()
                  .entityId(id)
                  .entityName(entityName)
                  .currentState(new HashMap<>())
                  .auditRecords(new ArrayList<>())
                  .asOf(targetInstant)
                  .build());
    }
    log.info(
        TimeTravelConstant.LOG_RECONSTRUCTION_COMPLETE,
        entityName,
        id,
        Integer.valueOf(CommonConstant.ZERO));
    return ApiResponse.success(snapshot);
  }
}
