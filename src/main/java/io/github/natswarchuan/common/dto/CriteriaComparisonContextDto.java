package io.github.natswarchuan.common.dto;

import jakarta.persistence.criteria.CriteriaBuilder;
import jakarta.persistence.criteria.Path;
import lombok.Builder;
import lombok.Getter;

/**
 * Type-safe parameter object carrying JPA Criteria inputs for relational comparison predicates.
 *
 * @param <Y> comparable attribute type
 * @author NatswarChuan
 * @version 0.1.5
 * @since 2026-12-27
 */
@Getter
@Builder
public class CriteriaComparisonContextDto<Y extends Comparable<? super Y>> {

  /** Active JPA CriteriaBuilder. */
  private final CriteriaBuilder criteriaBuilder;

  /** Target comparable attribute path. */
  private final Path<Y> path;

  /** Comparison filter operator token. */
  private final String operator;

  /** Typed comparable operand value. */
  private final Y value;
}
