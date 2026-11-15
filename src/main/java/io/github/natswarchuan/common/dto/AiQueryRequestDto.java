package io.github.natswarchuan.common.dto;


import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.common.constant.ValidationConstant;
import jakarta.validation.constraints.NotBlank;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * Data transfer object encapsulating natural language query requests submitted to the AI assistant.
 *
 * @author NatswarChuan
 * @version 0.0.1
 * @since 2026-11-06
 */
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AiQueryRequestDto {

  /**
   * Free-form natural language query prompt (in English or Vietnamese).
   */
  @NotBlank(message = ValidationConstant.MSG_NAME_NOT_BLANK)
  private String prompt;

  /**
   * Desired page index for pagination (0-based).
   */
  @Builder.Default
  private int page = 0;

  /**
   * Number of items per page.
   */
  @Builder.Default
  private int size = 20;

  /**
   * Sort field name if explicitly requested.
   */
  private String sort;

  /**
   * Sort direction ("asc" or "desc").
   */
  @Builder.Default
  private String dir = CommonConstant.SORT_ASC;
}

