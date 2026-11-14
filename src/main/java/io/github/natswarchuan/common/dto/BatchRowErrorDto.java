package io.github.natswarchuan.common.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * Diagnostic error descriptor pinpointing exact row index, field, and error message
 * for rejected items in an enterprise chunked batch operation.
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
public class BatchRowErrorDto {

  private int rowIndex;
  private String fieldName;
  private String errorCode;
  private String errorMessage;
}
