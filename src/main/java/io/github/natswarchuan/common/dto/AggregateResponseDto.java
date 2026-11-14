package io.github.natswarchuan.common.dto;

import java.math.BigDecimal;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

/**
 * Data transfer object encapsulating numeric aggregation statistics (KPI Aggregation)
 * across an entity or relationship field.
 *
 * @author NatswarChuan
 * @version 0.0.1
 * @since 2026-11-02
 */
@Getter
@Builder(toBuilder = true)
@NoArgsConstructor
@AllArgsConstructor
public class AggregateResponseDto {

  /** Name of the numeric field or relationship property being aggregated. */
  private String field;

  /** Total number of records matching the query filter criteria. */
  private long count;

  /** Sum (SUM) of all non-null values for the target numeric field. */
  private BigDecimal sum;

  /** Arithmetic mean (AVG) of all non-null values for the target numeric field. */
  private BigDecimal average;

  /** Minimum value (MIN) identified across the target numeric field. */
  private BigDecimal min;

  /** Maximum value (MAX) identified across the target numeric field. */
  private BigDecimal max;
}
