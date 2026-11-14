package io.github.natswarchuan.module.devex.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * Diagnostic report evaluating an entity class for beginner-friendly compliance and instant fixes.
 *
 * @author NatswarChuan
 * @version 0.0.1
 * @since 2026-11-07
 */
@Getter
@Setter
@Builder(toBuilder = true)
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "Diagnostic inspection details for an entity class")
public class EntityValidationDiagnosticDto {

  @Schema(description = "Simple name of the inspected entity class", example = "Product")
  private String entityName;

  @Schema(description = "Whether the entity has an @Id primary key annotation", example = "true")
  private boolean hasIdAnnotation;

  @Schema(description = "Whether the entity has a default no-argument constructor", example = "true")
  private boolean hasDefaultConstructor;

  @Schema(description = "Name of the primary key field identified", example = "id")
  private String primaryKeyFieldName;

  @Schema(description = "Whether the entity is fully compliant and ready for auto API generation", example = "true")
  private boolean fullyCompliant;

  @Schema(description = "Friendly recommendation or fix guidance if an issue is detected")
  private String recommendedFix;
}

