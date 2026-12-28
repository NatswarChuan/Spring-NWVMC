package io.github.natswarchuan.core.dto;

import io.github.natswarchuan.common.dto.BatchRowErrorDto;
import java.util.List;
import lombok.Builder;
import lombok.Getter;

/**
 * Parameter object carrying chunk slice persistence context for isolated batch transactions.
 *
 * @param <E> entity type
 * @author NatswarChuan
 * @version 0.1.5
 * @since 2026-12-27
 */
@Getter
@Builder
public class ChunkedBatchContextDto<E> {

  /** Target entity class. */
  private final Class<E> entityClass;

  /** Bounded slice of candidate entities to persist. */
  private final List<E> slice;

  /** Starting row offset index within the full submission. */
  private final int offset;

  /** Destination list accumulating per-row error entries. */
  private final List<BatchRowErrorDto> errors;
}
