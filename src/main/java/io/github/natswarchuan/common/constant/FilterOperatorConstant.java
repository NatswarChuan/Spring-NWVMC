package io.github.natswarchuan.common.constant;

import java.util.Set;

/**
 * Standardized query parameter operator tokens for dynamic REST API filtering and searching.
 *
 * <p>Supports filtering directly on entity fields and traversing relationships
 * (e.g., {@code category.name.like=Phones}, {@code price.gte=100}, {@code status.in=ACTIVE,PENDING}).
 *
 * @author NatswarChuan
 * @version 0.0.1
 * @since 2026-11-02
 */
public final class FilterOperatorConstant {

  private FilterOperatorConstant() {
    throw new UnsupportedOperationException(CommonConstant.MSG_UTILITY_CLASS);
  }

  /** Operator token for exact equality matching (Equals). */
  public static final String OP_EQ = "eq";

  /** Operator token for inequality matching (Not Equals). */
  public static final String OP_NE = "ne";

  /** Operator token for case-insensitive substring matching (LIKE %value%). */
  public static final String OP_LIKE = "like";

  /** Operator token for strictly greater than numeric/temporal comparison (>). */
  public static final String OP_GT = "gt";

  /** Operator token for greater than or equal comparison (>=). */
  public static final String OP_GTE = "gte";

  /** Operator token for strictly less than comparison ({@code <}). */
  public static final String OP_LT = "lt";

  /** Operator token for less than or equal comparison ({@code <=}). */
  public static final String OP_LTE = "lte";

  /** Operator token for collection membership comparison (IN). */
  public static final String OP_IN = "in";

  /** Operator token for negated collection membership comparison (NOT IN). */
  public static final String OP_NOT_IN = "notIn";

  /** Operator token for range boundary matching (BETWEEN min,max). */
  public static final String OP_BETWEEN = "between";

  /** Operator token for nullability testing (IS NULL / IS NOT NULL). */
  public static final String OP_NULL = "null";

  /** Operator token for prefix string matching (Starts With). */
  public static final String OP_STARTS_WITH = "startsWith";

  /** Operator token for suffix string matching (Ends With). */
  public static final String OP_ENDS_WITH = "endsWith";

  /** Immutable set of all supported dynamic filter operator tokens. */
  public static final Set<String> ALL_OPERATORS = Set.of(
      OP_EQ, OP_NE, OP_LIKE, OP_GT, OP_GTE, OP_LT, OP_LTE,
      OP_IN, OP_NOT_IN, OP_BETWEEN, OP_NULL, OP_STARTS_WITH, OP_ENDS_WITH
  );
}
