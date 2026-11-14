package io.github.natswarchuan.module.datasource.controller;

import io.github.natswarchuan.common.response.ApiResponse;
import io.github.natswarchuan.core.annotation.AutoComponent;
import io.github.natswarchuan.core.annotation.AutoGet;
import io.github.natswarchuan.core.annotation.AutoRestController;
import io.github.natswarchuan.module.datasource.constant.DatabasePlatformConstant;
import io.github.natswarchuan.module.datasource.dto.DatabaseClusterMetadataDto;
import io.github.natswarchuan.module.datasource.routing.MultiPlatformDataSourceRegistryHelper;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.List;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

/**
 * Controller exposing real-time health and replication telemetry across registered database platforms.
 *
 * <p>Pure Java controller declaring zero compile-time Spring imports.
 *
 * @author NatswarChuan
 * @version 0.0.1
 * @since 2026-11-07
 */
@Slf4j
@AutoComponent
@AutoRestController(path = "/api/v1/system/databases")
@Tag(name = "Database Cluster Telemetry", description = "Endpoints for inspecting multi-platform database cluster connectivity and replication state")
@RequiredArgsConstructor
public class MultiDatabaseHealthCheckController {

  private final MultiPlatformDataSourceRegistryHelper dataSourceRegistryHelper;

  /**
   * Retrieves connectivity and latency health reports across all configured database clusters.
   *
   * @return API response containing list of cluster health metadata
   */
  @AutoGet("/health")
  @Operation(
      summary = "Check Multi-Platform Database Cluster Health",
      description = "Pings primary and replica nodes across Postgres, MySQL, Oracle, and SQL Server to verify latency and failover availability"
  )
  public ApiResponse<List<DatabaseClusterMetadataDto>> getDatabaseClustersHealth() {
    log.info(DatabasePlatformConstant.LOG_START_HEALTH_CHECK);
    final List<DatabaseClusterMetadataDto> reports = dataSourceRegistryHelper.checkClusterHealth();
    log.info(DatabasePlatformConstant.LOG_FINISH_HEALTH_CHECK, Integer.valueOf(reports.size()));
    return ApiResponse.success(reports);
  }
}
