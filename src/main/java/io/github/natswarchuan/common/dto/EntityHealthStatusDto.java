package io.github.natswarchuan.common.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import java.time.Instant;
import java.util.Map;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.ToString;

/**
 * Data transfer object encapsulating runtime health, metrics, and diagnostics of an individual entity controller proxy.
 *
 * @author NatswarChuan
 * @version 0.0.1
 * @since 2026-11-07
 */
@Getter
@Builder(toBuilder = true)
@NoArgsConstructor
@AllArgsConstructor
@ToString
@Schema(description = "Runtime health, throughput, and status summary of a dynamic controller proxy")
public class EntityHealthStatusDto {

  @Schema(description = "Entity simple name", example = "Student")
  private String entityName;

  @Schema(description = "Controller base route path", example = "/api/v1/students")
  private String basePath;

  @Schema(description = "Operational status", example = "HEALTHY")
  private String status;

  @Schema(description = "Total records in underlying database table", example = "1250")
  private long totalRecords;

  @Schema(description = "Whether Virtual Threads are active for this runtime", example = "true")
  private boolean virtualThreadsEnabled;

  @Schema(description = "Whether L1 Caffeine Cache is enabled for findById", example = "true")
  private boolean cacheEnabled;

  @Schema(description = "Whether CNCF CloudEvent publishing is configured", example = "false")
  private boolean cloudEventsEnabled;

  @Schema(description = "Count of active Spring Ecosystem Customizers", example = "7")
  private int activeCustomizersCount;

  @Schema(description = "Timestamp of health check evaluation (ISO-8601 UTC)", example = "2026-11-07T18:00:00Z")
  @Builder.Default
  private Instant timestamp = Instant.now();
}

