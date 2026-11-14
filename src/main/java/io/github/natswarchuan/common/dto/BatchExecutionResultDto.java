package io.github.natswarchuan.common.dto;

import java.util.ArrayList;
import java.util.List;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * Data transfer object encapsulating the detailed execution results of an enterprise
 * chunked batch import or upsert operation.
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
public class BatchExecutionResultDto {

  @Builder.Default
  private int totalSubmitted = 0;

  @Builder.Default
  private int totalProcessed = 0;

  @Builder.Default
  private int successCount = 0;

  @Builder.Default
  private int failureCount = 0;

  @Builder.Default
  private List<BatchRowErrorDto> errors = new ArrayList<>();
}
