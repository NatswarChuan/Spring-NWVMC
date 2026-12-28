package io.github.natswarchuan.module.ai.dto;

import io.github.natswarchuan.common.dto.FilterCriteriaDto;
import java.util.List;
import lombok.Builder;
import lombok.Getter;

/**
 * Parameter object carrying AI natural-language operator regex extraction state.
 *
 * @author NatswarChuan
 * @version 0.1.5
 * @since 2026-12-27
 */
@Getter
@Builder
public class AiOperatorDetectionContextDto {

  /** Normalized lowercase user prompt. */
  private final String prompt;

  /** Lowercase field name token. */
  private final String lowerField;

  /** Original entity field name. */
  private final String field;

  /** Compiled regex expression key when matching a single operator. */
  private final String fullRegex;

  /** Filter operator constant when matching a single operator. */
  private final String operator;

  /** Destination list collecting extracted filter criteria. */
  private final List<FilterCriteriaDto> filters;
}
