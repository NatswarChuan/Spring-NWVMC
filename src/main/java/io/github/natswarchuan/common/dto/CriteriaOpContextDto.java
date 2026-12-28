package io.github.natswarchuan.common.dto;

import jakarta.persistence.criteria.CriteriaBuilder;
import jakarta.persistence.criteria.Order;
import jakarta.persistence.criteria.Path;
import jakarta.persistence.criteria.Root;
import java.util.List;
import lombok.Builder;
import lombok.Getter;

/**
 * Parameter object carrying JPA Criteria inputs for membership, keyset cursor, and deterministic
 * ordering predicates.
 *
 * @author NatswarChuan
 * @version 0.1.5
 * @since 2026-12-27
 */
@Getter
@Builder
public class CriteriaOpContextDto {

  /** Active JPA CriteriaBuilder. */
  private final CriteriaBuilder criteriaBuilder;

  /** Query root entity path. */
  private final Root<?> root;

  /** Target attribute path. */
  private final Path<?> path;

  /** Candidate membership values list. */
  private final List<?> values;

  /** Whether IN clause is negated to NOT IN. */
  private final boolean negated;

  /** Keyset pagination cursor UUID string. */
  private final String afterCursorId;

  /** Requested sort direction ({@code ASC} or {@code DESC}). */
  private final String sortDirection;

  /** Parsed dynamic query request metadata. */
  private final DynamicQueryRequestDto queryRequest;

  /** Resolved primary sort Order clause. */
  private final Order primaryOrder;
}
