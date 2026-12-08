package io.github.natswarchuan.common.util;

import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.common.dto.GroupByAnalyticsDto;
import jakarta.persistence.Tuple;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * Hibernate 6 compatible numeric {@link Tuple} extraction utility.
 *
 * <p>Preserves strict compatibility with mocked JPA typed {@code Tuple.get(int, Class)} calls
 * while falling back to {@link Number} conversion when dialects return boxed integers, doubles,
 * or big integers from {@code SUM}, {@code AVG}, {@code MIN}, {@code MAX}, or {@code COUNT}.
 *
 * @author NatswarChuan
 * @version 0.1.2
 * @since 2026-12-08
 */
public final class CriteriaNumericTupleUtil {

  private CriteriaNumericTupleUtil() {
    throw new UnsupportedOperationException(CommonConstant.MSG_UTILITY_CLASS);
  }

  /**
   * Extracts a {@link Long} count value safely from a criteria {@link Tuple}.
   *
   * @param tuple JPA criteria result tuple
   * @param index column position
   * @return extracted {@link Long}, or {@code null} when absent
   */
  public static Long extractLongSafely(final Tuple tuple, final int index) {
    if (Objects.isNull(tuple)) {
      return null;
    }
    try {
      final Long direct = tuple.get(index, Long.class);
      if (Objects.nonNull(direct)) {
        return direct;
      }
    } catch (final RuntimeException ex) {
      return numberToLong(tuple.get(index, Number.class));
    }
    final Number fallback = tuple.get(index, Number.class);
    return numberToLong(fallback);
  }

  /**
   * Extracts a {@link BigDecimal} value safely from a criteria {@link Tuple}.
   *
   * @param tuple JPA criteria result tuple
   * @param index column position
   * @return extracted {@link BigDecimal}, or {@code null} when absent
   */
  public static BigDecimal extractBigDecimalSafely(final Tuple tuple, final int index) {
    if (Objects.isNull(tuple)) {
      return null;
    }
    try {
      final BigDecimal direct = tuple.get(index, BigDecimal.class);
      if (Objects.nonNull(direct)) {
        return direct;
      }
    } catch (final RuntimeException ex) {
      return numberToBigDecimal(tuple.get(index, Number.class));
    }
    return numberToBigDecimal(tuple.get(index, Number.class));
  }

  /**
   * Extracts a {@link Double} value safely from a criteria {@link Tuple}.
   *
   * @param tuple JPA criteria result tuple
   * @param index column position
   * @return extracted {@link Double}, or {@code null} when absent
   */
  public static Double extractDoubleSafely(final Tuple tuple, final int index) {
    if (Objects.isNull(tuple)) {
      return null;
    }
    try {
      final Double direct = tuple.get(index, Double.class);
      if (Objects.nonNull(direct)) {
        return direct;
      }
    } catch (final RuntimeException ex) {
      return numberToDouble(tuple.get(index, Number.class));
    }
    return numberToDouble(tuple.get(index, Number.class));
  }

  /**
   * Extracts a rounded {@link BigDecimal} metric directly from a numeric tuple column (used in
   * group-by analytics).
   *
   * @param tuple JPA criteria result tuple
   * @param index column position
   * @return non-null normalized {@link BigDecimal} rounded to two decimal places
   */
  public static BigDecimal extractRoundedBigDecimal(final Tuple tuple, final int index) {
    final Number rawNumber = extractRawNumber(tuple, index);
    if (Objects.isNull(rawNumber)) {
      return BigDecimal.ZERO;
    }
    final BigDecimal converted = numberToBigDecimal(rawNumber);
    if (Objects.isNull(converted)) {
      return BigDecimal.ZERO;
    }
    return converted.setScale(CommonConstant.TWO, RoundingMode.HALF_UP);
  }

  /**
   * Extracts a raw {@link Number} from a tuple slot without assuming dialect-specific wrappers.
   *
   * @param tuple JPA criteria result tuple
   * @param index column position
   * @return raw {@link Number} or {@code null}
   */
  public static Number extractRawNumber(final Tuple tuple, final int index) {
    if (Objects.isNull(tuple)) {
      return null;
    }
    final Number direct = tuple.get(index, Number.class);
    if (Objects.nonNull(direct)) {
      return direct;
    }
    final Double dbl = tuple.get(index, Double.class);
    if (Objects.nonNull(dbl)) {
      return dbl;
    }
    return tuple.get(index, BigDecimal.class);
  }

  /** Converts a nullable {@link Number} into {@link Long}. */
  public static Long numberToLong(final Number value) {
    if (Objects.isNull(value)) {
      return null;
    }
    return value.longValue();
  }

  /** Converts a nullable {@link Number} into {@link Double}. */
  public static Double numberToDouble(final Number value) {
    if (Objects.isNull(value)) {
      return null;
    }
    return value.doubleValue();
  }

  /** Converts a nullable {@link Number} into {@link BigDecimal}. */
  public static BigDecimal numberToBigDecimal(final Number value) {
    if (Objects.isNull(value)) {
      return null;
    }
    if (value instanceof BigDecimal decimalValue) {
      return decimalValue;
    }
    if (value instanceof Long longValue) {
      return BigDecimal.valueOf(longValue);
    }
    if (value instanceof Integer intValue) {
      return BigDecimal.valueOf(intValue);
    }
    return BigDecimal.valueOf(value.doubleValue());
  }

  /**
   * Maps group-by aggregation {@link Tuple} rows into {@link GroupByAnalyticsDto} records using
   * Hibernate 6 safe {@link Number} coercion.
   *
   * @param groupField grouping attribute path
   * @param valueField metric attribute path
   * @param tuples criteria result tuples
   * @return formatted group-by analytics list
   */
  public static List<GroupByAnalyticsDto> mapTuplesToGroupByDtos(
      final String groupField, final String valueField, final List<Tuple> tuples) {
    final List<GroupByAnalyticsDto> results = new ArrayList<>();
    for (final Tuple tuple : tuples) {
      final String groupKey = Objects.toString(tuple.get(CommonConstant.ZERO), CommonConstant.EMPTY_STRING);
      final Long countVal = numberToLong(extractRawNumber(tuple, CommonConstant.ONE));
      results.add(
          GroupByAnalyticsDto.builder()
              .groupField(groupField)
              .groupKey(groupKey)
              .valueField(valueField)
              .count(Objects.requireNonNullElse(countVal, CommonConstant.ZERO_LONG))
              .sum(extractRoundedBigDecimal(tuple, CommonConstant.TWO))
              .average(extractRoundedBigDecimal(tuple, CommonConstant.THREE))
              .min(extractRoundedBigDecimal(tuple, CommonConstant.FOUR))
              .max(extractRoundedBigDecimal(tuple, CommonConstant.FIVE))
              .build());
    }
    return results;
  }
}
