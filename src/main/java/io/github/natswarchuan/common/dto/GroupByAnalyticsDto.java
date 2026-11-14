package io.github.natswarchuan.common.dto;

import java.math.BigDecimal;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

/**
 * Data transfer object encapsulating grouped aggregation metrics ({@code GROUP BY})
 * for business intelligence reporting, aggregating {@code COUNT, SUM, AVG, MIN, MAX} per bucket.
 *
 * @author NatswarChuan
 * @version 0.0.1
 * @since 2026-11-02
 */
@Getter
@Builder(toBuilder = true)
@NoArgsConstructor
@AllArgsConstructor
public class GroupByAnalyticsDto {

  /** Property path identifying the grouping attribute (e.g., {@code orderStatus}, {@code department.name}). */
  private String groupField;

  /** Resolved string key for the current category bucket (e.g., {@code PAID}, {@code CONFIRMED}). */
  private String groupKey;

  /** Name of the numeric target property aggregated within each group (e.g., {@code totalAmount}, {@code salary}). */
  private String valueField;

  /** Count of records belonging to this category group. */
  private long count;

  /** Sum of target numeric values within this category group. */
  private BigDecimal sum;

  /** Arithmetic mean of target numeric values within this category group. */
  private BigDecimal average;

  /** Minimum target numeric value identified within this category group. */
  private BigDecimal min;

  /** Maximum target numeric value identified within this category group. */
  private BigDecimal max;
}
