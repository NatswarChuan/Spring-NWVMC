package io.github.natswarchuan.common.util;

import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.common.dto.AggregateResponseDto;
import jakarta.persistence.Tuple;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Objects;

/**
 * Pure stateless mapper converting JPA {@link Tuple} aggregation projections into strongly-typed
 * numeric KPI metrics with safe null normalization.
 *
 * @author NatswarChuan
 * @version 0.0.1
 * @since 2026-11-15
 */
public final class CriteriaTupleMappingUtil {

  private CriteriaTupleMappingUtil() {
    throw new UnsupportedOperationException(CommonConstant.MSG_UTILITY_CLASS);
  }

  /**
   * Converts a criteria {@link Tuple} aggregation result into an {@link AggregateResponseDto}.
   *
   * @param fieldPath aggregated field name
   * @param tuple query result tuple
   * @return populated {@link AggregateResponseDto}
   */
  public static AggregateResponseDto buildAggregateDtoFromTuple(
      final String fieldPath, final Tuple tuple) {
    final Long countVal = CriteriaNumericTupleUtil.extractLongSafely(tuple, CommonConstant.ZERO);
    final BigDecimal sumVal =
        CriteriaNumericTupleUtil.extractBigDecimalSafely(tuple, CommonConstant.ONE);
    final Double avgVal = CriteriaNumericTupleUtil.extractDoubleSafely(tuple, CommonConstant.TWO);
    final BigDecimal minVal =
        CriteriaNumericTupleUtil.extractBigDecimalSafely(tuple, CommonConstant.THREE);
    final BigDecimal maxVal =
        CriteriaNumericTupleUtil.extractBigDecimalSafely(tuple, CommonConstant.FOUR);

    return AggregateResponseDto.builder()
        .field(fieldPath)
        .count(normalizeLong(countVal))
        .sum(normalizeBigDecimal(sumVal))
        .average(convertDoubleToBigDecimal(avgVal))
        .min(normalizeBigDecimal(minVal))
        .max(normalizeBigDecimal(maxVal))
        .build();
  }

  /**
   * Normalizes a {@link Long} value to primitive long, defaulting nulls to zero.
   *
   * @param value nullable Long value
   * @return normalized primitive long value
   */
  public static long normalizeLong(final Long value) {
    if (Objects.isNull(value)) {
      return CommonConstant.ZERO;
    }
    return value;
  }

  /**
   * Normalizes a {@link BigDecimal} value, defaulting nulls to {@link BigDecimal#ZERO}.
   *
   * @param value nullable BigDecimal value
   * @return normalized BigDecimal value
   */
  public static BigDecimal normalizeBigDecimal(final BigDecimal value) {
    if (Objects.isNull(value)) {
      return BigDecimal.ZERO;
    }
    return value;
  }

  /**
   * Converts a {@link Double} average value to {@link BigDecimal} rounded to two decimal places.
   *
   * @param value nullable double average value
   * @return rounded {@link BigDecimal}
   */
  public static BigDecimal convertDoubleToBigDecimal(final Double value) {
    if (Objects.isNull(value)) {
      return BigDecimal.ZERO;
    }
    return BigDecimal.valueOf(value).setScale(CommonConstant.TWO, RoundingMode.HALF_UP);
  }
}

