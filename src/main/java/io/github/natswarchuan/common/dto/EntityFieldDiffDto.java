package io.github.natswarchuan.common.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

/**
 * Data transfer object encapsulating the detected difference between two values of an entity field.
 *
 * @author NatswarChuan
 * @version 0.0.1
 * @since 2026-11-07
 */
@Getter
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "Individual field-level difference between two entity records")
public final class EntityFieldDiffDto {

  @Schema(description = "Target entity property name", example = "price")
  private String fieldName;

  @Schema(description = "Previous or source value of the field", example = "100.00")
  private String oldValue;

  @Schema(description = "Target or updated value of the field", example = "149.99")
  private String newValue;

  @Schema(description = "Change classification: MODIFIED, ADDED, REMOVED", example = "MODIFIED")
  private String changeType;
}
