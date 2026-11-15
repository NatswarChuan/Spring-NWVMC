package io.github.natswarchuan.subresource.util;

import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.common.util.PureJavaBeanAccessorUtil;
import java.util.Objects;

/**
 * Pure stateless sorting comparator utility for in-memory sub-resource collections.
 *
 * @author NatswarChuan
 * @version 0.0.1
 * @since 2026-11-15
 */
public final class SubResourceSortComparatorUtil {

  private SubResourceSortComparatorUtil() {
    throw new UnsupportedOperationException(CommonConstant.MSG_UTILITY_CLASS);
  }

  /**
   * Reads a readable JavaBean property safely for sorting, returning {@code null} when inaccessible.
   *
   * @param item target item
   * @param sortField property name
   * @return property value or {@code null}
   */
  public static Object readComparableField(final Object item, final String sortField) {
    if (!PureJavaBeanAccessorUtil.isReadableProperty(item, sortField)) {
      return null;
    }
    return PureJavaBeanAccessorUtil.getPropertyValue(item, sortField);
  }

  /**
   * Compares two extracted property values honoring sort direction.
   *
   * @param v1 first value
   * @param v2 second value
   * @param isDescending true for descending sort
   * @return directional comparator order integer
   */
  public static int compareFieldValues(
      final Object v1, final Object v2, final boolean isDescending) {
    if (Objects.isNull(v1)) {
      return compareFirstNull(v2, isDescending);
    }
    if (Objects.isNull(v2)) {
      return applyDirectionSign(CommonConstant.NEGATIVE_ONE, isDescending);
    }
    return applyDirectionSign(
        SubResourceFilterPredicateUtil.evaluateComparison(v1, String.valueOf(v2)), isDescending);
  }

  /**
   * Resolves ordering when the first operand is {@code null}.
   *
   * @param v2 second value
   * @param isDescending true for descending sort
   * @return directional comparator order integer
   */
  public static int compareFirstNull(final Object v2, final boolean isDescending) {
    if (Objects.isNull(v2)) {
      return CommonConstant.ZERO;
    }
    return applyDirectionSign(CommonConstant.ONE, isDescending);
  }

  /**
   * Applies directional negation to raw ascending comparison results.
   *
   * @param comparisonResult raw ascending order
   * @param isDescending true for descending sort
   * @return direction-adjusted comparison integer
   */
  public static int applyDirectionSign(final int comparisonResult, final boolean isDescending) {
    if (isDescending) {
      return -comparisonResult;
    }
    return comparisonResult;
  }
}

