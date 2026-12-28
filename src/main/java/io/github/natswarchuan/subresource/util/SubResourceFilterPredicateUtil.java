package io.github.natswarchuan.subresource.util;

import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.common.constant.FilterOperatorConstant;
import io.github.natswarchuan.common.dto.FilterCriteriaDto;
import io.github.natswarchuan.common.util.PureJavaBeanAccessorUtil;
import java.math.BigDecimal;
import java.util.Objects;

/**
 * Pure stateless predicate evaluation and sorting utility for in-memory sub-resource collections.
 *
 * @author NatswarChuan
 * @version 0.0.1
 * @since 2026-11-15
 */
public final class SubResourceFilterPredicateUtil {

  private SubResourceFilterPredicateUtil() {
    throw new UnsupportedOperationException(CommonConstant.MSG_UTILITY_CLASS);
  }

  /**
   * Computes total pages safely avoiding division by zero.
   *
   * @param totalElements total element count
   * @param size page size
   * @return total page count
   */
  public static int computeTotalPages(final int totalElements, final int size) {
    if (totalElements == CommonConstant.ZERO) {
      return CommonConstant.ZERO;
    }
    if (size <= CommonConstant.ZERO) {
      return CommonConstant.ONE;
    }
    return (int) Math.ceil((double) totalElements / (double) size);
  }

  /**
   * Evaluates a single filter criterion against a sub-resource entity item.
   *
   * @param item entity instance
   * @param criteria filter specification
   * @return {@code true} if the item satisfies the filter criterion
   */
  public static boolean matchesSingleFilter(
      final Object item, final FilterCriteriaDto criteria) {
    final String path = criteria.getFieldPath();
    if (!PureJavaBeanAccessorUtil.isReadableProperty(item, path)) {
      return true;
    }
    final Object propertyValue = PureJavaBeanAccessorUtil.getPropertyValue(item, path);
    final String op = criteria.getOperator();
    final String rawVal = criteria.getRawValue();
    final Boolean equalityResult = evaluateEqualityOrMembership(propertyValue, op, rawVal);
    if (Objects.nonNull(equalityResult)) {
      return equalityResult;
    }
    final Boolean numericResult = evaluateNumericComparison(propertyValue, op, rawVal);
    if (Objects.nonNull(numericResult)) {
      return numericResult;
    }
    return evaluateStringOperator(propertyValue, op, rawVal);
  }

  /**
   * Evaluates equality, membership, and null-check operators.
   *
   * @param propertyValue actual property value
   * @param op operator code
   * @param rawVal raw target value string
   * @return evaluation result or {@code null} if operator belongs to another category
   */
  public static Boolean evaluateEqualityOrMembership(
      final Object propertyValue, final String op, final String rawVal) {
    if (Objects.equals(op, FilterOperatorConstant.OP_EQ)) {
      return evaluateEquals(propertyValue, rawVal);
    }
    if (Objects.equals(op, FilterOperatorConstant.OP_NE)) {
      return !evaluateEquals(propertyValue, rawVal);
    }
    if (Objects.equals(op, FilterOperatorConstant.OP_IN)) {
      return evaluateIn(propertyValue, rawVal);
    }
    if (Objects.equals(op, FilterOperatorConstant.OP_NOT_IN)) {
      return !evaluateIn(propertyValue, rawVal);
    }
    if (Objects.equals(op, FilterOperatorConstant.OP_NULL)) {
      return evaluateNull(propertyValue, rawVal);
    }
    return null;
  }

  /**
   * Evaluates ordered range comparison operators ({@code gt}, {@code gte}, {@code lt}, {@code lte}).
   *
   * @param propertyValue actual property value
   * @param op operator code
   * @param rawVal raw target value string
   * @return evaluation result or {@code null} if operator does not match
   */
  public static Boolean evaluateNumericComparison(
      final Object propertyValue, final String op, final String rawVal) {
    if (Objects.equals(op, FilterOperatorConstant.OP_GT)) {
      return evaluateComparison(propertyValue, rawVal) > CommonConstant.ZERO;
    }
    if (Objects.equals(op, FilterOperatorConstant.OP_GTE)) {
      return evaluateComparison(propertyValue, rawVal) >= CommonConstant.ZERO;
    }
    if (Objects.equals(op, FilterOperatorConstant.OP_LT)) {
      return evaluateComparison(propertyValue, rawVal) < CommonConstant.ZERO;
    }
    if (Objects.equals(op, FilterOperatorConstant.OP_LTE)) {
      return evaluateComparison(propertyValue, rawVal) <= CommonConstant.ZERO;
    }
    return null;
  }

  /**
   * Evaluates string pattern matching operators ({@code like}, {@code startsWith}, {@code endsWith}).
   *
   * @param propertyValue actual property value
   * @param op operator code
   * @param rawVal raw target value string
   * @return {@code true} if matches or operator unrecognized
   */
  public static boolean evaluateStringOperator(
      final Object propertyValue, final String op, final String rawVal) {
    if (Objects.equals(op, FilterOperatorConstant.OP_LIKE)) {
      return evaluateLike(propertyValue, rawVal);
    }
    if (Objects.equals(op, FilterOperatorConstant.OP_STARTS_WITH)) {
      return evaluateStartsWith(propertyValue, rawVal);
    }
    if (Objects.equals(op, FilterOperatorConstant.OP_ENDS_WITH)) {
      return evaluateEndsWith(propertyValue, rawVal);
    }
    return true;
  }

  /**
   * Evaluates case-insensitive equality between a property value and raw string.
   *
   * @param propertyValue actual value
   * @param rawVal target string
   * @return {@code true} if equal
   */
  public static boolean evaluateEquals(final Object propertyValue, final String rawVal) {
    if (Objects.isNull(propertyValue)) {
      return Objects.isNull(rawVal);
    }
    return String.valueOf(propertyValue).equalsIgnoreCase(rawVal);
  }

  /**
   * Evaluates case-insensitive substring contains matching.
   *
   * @param propertyValue actual value
   * @param rawVal target keyword
   * @return {@code true} if contains
   */
  public static boolean evaluateLike(final Object propertyValue, final String rawVal) {
    if (Objects.isNull(propertyValue)) {
      return false;
    }
    if (Objects.isNull(rawVal)) {
      return false;
    }
    return String.valueOf(propertyValue).toLowerCase(java.util.Locale.ROOT).contains(rawVal.toLowerCase(java.util.Locale.ROOT));
  }

  /**
   * Compares numeric values using {@link BigDecimal} with fallback to case-insensitive lexicographical comparison.
   *
   * @param propertyValue actual value
   * @param rawVal comparison string
   * @return negative, zero, or positive ordering integer
   */
  public static int evaluateComparison(final Object propertyValue, final String rawVal) {
    if (Objects.isNull(propertyValue)) {
      return CommonConstant.NEGATIVE_ONE;
    }
    if (Objects.isNull(rawVal)) {
      return CommonConstant.ONE;
    }
    try {
      final BigDecimal propNum = new BigDecimal(String.valueOf(propertyValue));
      final BigDecimal targetNum = new BigDecimal(rawVal);
      return propNum.compareTo(targetNum);
    } catch (final Exception ex) {
      return String.valueOf(propertyValue).compareToIgnoreCase(rawVal);
    }
  }

  /**
   * Evaluates membership in a comma-separated list of raw values.
   *
   * @param propertyValue actual value
   * @param rawVal comma-separated list
   * @return {@code true} if present in list
   */
  public static boolean evaluateIn(final Object propertyValue, final String rawVal) {
    if (Objects.isNull(propertyValue)) {
      return false;
    }
    if (Objects.isNull(rawVal)) {
      return false;
    }
    final String propStr = String.valueOf(propertyValue);
    final String[] tokens = rawVal.split(CommonConstant.COMMA_SEPARATOR);
    for (final String token : tokens) {
      if (propStr.equalsIgnoreCase(token.trim())) {
        return true;
      }
    }
    return false;
  }

  /**
   * Evaluates nullability expectation from boolean text.
   *
   * @param propertyValue actual value
   * @param rawVal boolean text ({@code "true"} expects null)
   * @return {@code true} if null expectation matches
   */
  public static boolean evaluateNull(final Object propertyValue, final String rawVal) {
    if (Boolean.parseBoolean(rawVal)) {
      return Objects.isNull(propertyValue);
    }
    return Objects.nonNull(propertyValue);
  }

  /**
   * Evaluates case-insensitive prefix matching.
   *
   * @param propertyValue actual value
   * @param rawVal expected prefix
   * @return {@code true} if starts with prefix
   */
  public static boolean evaluateStartsWith(final Object propertyValue, final String rawVal) {
    if (Objects.isNull(propertyValue)) {
      return false;
    }
    if (Objects.isNull(rawVal)) {
      return false;
    }
    return String.valueOf(propertyValue).toLowerCase(java.util.Locale.ROOT).startsWith(rawVal.toLowerCase(java.util.Locale.ROOT));
  }

  /**
   * Evaluates case-insensitive suffix matching.
   *
   * @param propertyValue actual value
   * @param rawVal expected suffix
   * @return {@code true} if ends with suffix
   */
  public static boolean evaluateEndsWith(final Object propertyValue, final String rawVal) {
    if (Objects.isNull(propertyValue)) {
      return false;
    }
    if (Objects.isNull(rawVal)) {
      return false;
    }
    return String.valueOf(propertyValue).toLowerCase(java.util.Locale.ROOT).endsWith(rawVal.toLowerCase(java.util.Locale.ROOT));
  }
}
