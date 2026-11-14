package io.github.natswarchuan.customization.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * Diagnostic summary reporting the registered count of customizers across all 7 Spring Ecosystem Groups.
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
@Schema(description = "Diagnostic summary of all active Spring Ecosystem Customizers")
public class CustomizerRegistrySummaryDto {

  @Schema(description = "Count of Group 1 (Spring Core) active customizers", example = "1")
  private int coreCustomizerCount;

  @Schema(description = "Count of Group 2 (Platform & AI) active customizers", example = "1")
  private int platformAiCustomizerCount;

  @Schema(description = "Count of Group 3 (Security & Identity) active customizers", example = "1")
  private int securityCustomizerCount;

  @Schema(description = "Count of Group 4 (Data Access) active customizers", example = "1")
  private int dataCustomizerCount;

  @Schema(description = "Count of Group 5 (Spring Cloud) active customizers", example = "1")
  private int cloudCustomizerCount;

  @Schema(description = "Count of Group 6 (Messaging & Events) active customizers", example = "1")
  private int messagingCustomizerCount;

  @Schema(description = "Count of Group 7 (Architecture & Modularity) active customizers", example = "1")
  private int architectureCustomizerCount;

  @Schema(description = "Total registered customizers across all 7 groups", example = "7")
  private int totalCustomizerCount;
}

