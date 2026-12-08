package io.github.natswarchuan.common.util;

import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.common.dto.DynamicQueryRequestDto;
import jakarta.persistence.criteria.CriteriaBuilder;
import jakarta.persistence.criteria.CriteriaQuery;
import jakarta.persistence.criteria.Order;
import jakarta.persistence.criteria.Path;
import jakarta.persistence.criteria.Root;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * Pure stateless JPA Criteria ordering and distinction utility preventing duplicate rows on
 * relation-joined queries and ensuring deterministic pagination tie-breaking via primary {@code id}.
 *
 * @author NatswarChuan
 * @version 0.1.2
 * @since 2026-12-08
 */
public final class CriteriaQueryDeterministicOrderUtil {

  private CriteriaQueryDeterministicOrderUtil() {
    throw new UnsupportedOperationException(CommonConstant.MSG_UTILITY_CLASS);
  }

  /**
   * Applies {@code distinct(true)} when collection or relation joins exist on the Criteria {@link
   * Root} so paged queries avoid row multiplication.
   *
   * @param cq criteria query being constructed
   * @param root root entity path
   */
  public static void applyDistinctIfJoined(final CriteriaQuery<?> cq, final Root<?> root) {
    if (Objects.isNull(cq)) {
      return;
    }
    if (Objects.isNull(root)) {
      return;
    }
    if (Objects.isNull(root.getJoins())) {
      return;
    }
    if (!root.getJoins().isEmpty()) {
      cq.distinct(true);
    }
  }

  /**
   * Appends a deterministic {@code id} tie-breaker order after {@code primaryOrder} when sorting
   * on a non-unique column and when the entity exposes an {@code id} attribute.
   *
   * @param <E> entity type
   * @param cb criteria builder
   * @param root criteria root
   * @param queryRequest parsed query request carrying sort field and direction
   * @param primaryOrder resolved primary order clause
   * @return immutable order list for {@link CriteriaQuery#orderBy(List)}
   */
  public static <E> List<Order> buildOrderListWithIdTieBreaker(
      final CriteriaBuilder cb,
      final Root<E> root,
      final DynamicQueryRequestDto queryRequest,
      final Order primaryOrder) {
    final List<Order> orders = new ArrayList<>();
    orders.add(primaryOrder);
    if (isSortingByIdField(queryRequest)) {
      return orders;
    }
    final Order tieBreaker = resolveIdTieBreakerOrder(cb, root, queryRequest);
    if (Objects.nonNull(tieBreaker)) {
      orders.add(tieBreaker);
    }
    return orders;
  }

  /** Checks whether the primary sort attribute is already {@code id}. */
  public static boolean isSortingByIdField(final DynamicQueryRequestDto queryRequest) {
    if (Objects.isNull(queryRequest)) {
      return false;
    }
    return CommonConstant.FIELD_ID.equalsIgnoreCase(queryRequest.getSortField());
  }

  /** Resolves an optional ascending/descending {@code id} tie-breaker clause safely. */
  public static Order resolveIdTieBreakerOrder(
      final CriteriaBuilder cb, final Root<?> root, final DynamicQueryRequestDto queryRequest) {
    try {
      final Path<?> idPath = root.get(CommonConstant.FIELD_ID);
      if (isDescendingDirection(queryRequest)) {
        return cb.desc(idPath);
      }
      return cb.asc(idPath);
    } catch (final IllegalArgumentException ex) {
      return null;
    }
  }

  /** Checks whether the requested sort direction is descending. */
  public static boolean isDescendingDirection(final DynamicQueryRequestDto queryRequest) {
    if (Objects.isNull(queryRequest)) {
      return false;
    }
    return CommonConstant.SORT_DESC.equalsIgnoreCase(queryRequest.getSortDirection());
  }
}
