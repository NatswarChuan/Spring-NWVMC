package io.github.natswarchuan.common.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

/**
 * Data transfer object encapsulating a comprehensive state comparison report between two entity instances.
 *
 * @author NatswarChuan
 * @version 0.0.1
 * @since 2026-11-07
 */
@Getter
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "Comprehensive report highlighting state differences between two entity instances")
public final class EntityDiffReportDto {

  @Schema(description = "UUIDv7 identifier of the source entity", example = "01a1b636-71dd-73f0-ae9e-97f0041405ec")
  private UUID sourceId;

  @Schema(description = "UUIDv7 identifier of the comparison target entity", example = "01a1b636-71dd-73f0-ae9e-97f0041405ed")
  private UUID targetId;

  @Schema(description = "Name of target entity class", example = "CustomerOrder")
  private String entityName;

  @Schema(description = "Total number of attributes differing between instances", example = "3")
  private int totalDifferences;

  @Schema(description = "List of individual field differences")
  private List<EntityFieldDiffDto> differences;

  @Schema(description = "Evaluation timestamp in UTC")
  private Instant evaluatedAt;
}

