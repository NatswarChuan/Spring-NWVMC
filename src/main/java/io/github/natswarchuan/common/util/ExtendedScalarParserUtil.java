package io.github.natswarchuan.common.util;

import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.exception.InvalidParameterException;
import java.math.BigDecimal;
import java.math.BigInteger;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.OffsetDateTime;
import java.time.ZonedDateTime;
import java.util.Objects;
import java.util.UUID;

/**
 * Shared pure-Java scalar parser supporting extended numeric and Java Time types across both JPA
 * criteria conversion and CSV bulk ingestion while rejecting non-finite floating values.
 *
 * @author NatswarChuan
 * @version 0.1.6
 * @since 2026-12-28
 */
public final class ExtendedScalarParserUtil {

  private ExtendedScalarParserUtil() {
    throw new UnsupportedOperationException(CommonConstant.MSG_UTILITY_CLASS);
  }

  /** Parses supported scalar, numeric, enum, and temporal types or returns {@code null} if unknown. */
  public static Comparable<?> parseSupportedScalarOrNull(
      final String trimmed, final Class<?> targetType) {
    if (Objects.equals(targetType, String.class)) {
      return trimmed;
    }
    if (Objects.equals(targetType, UUID.class)) {
      return UUID.fromString(trimmed);
    }
    if (Objects.equals(targetType, BigDecimal.class)) {
      return new BigDecimal(trimmed);
    }
    if (Objects.equals(targetType, BigInteger.class)) {
      return new BigInteger(trimmed);
    }
    final Comparable<?> numeric = parseNumericOrBoolean(trimmed, targetType);
    if (Objects.nonNull(numeric)) {
      return numeric;
    }
    return parseTemporalOrEnum(trimmed, targetType);
  }

  /** Parses integer, floating-point (rejecting {@code NaN}/{@code Infinity}), and boolean types. */
  public static Comparable<?> parseNumericOrBoolean(
      final String trimmed, final Class<?> targetType) {
    if (isSameOrPrimitive(targetType, Long.class, long.class)) {
      return Long.valueOf(trimmed);
    }
    if (isSameOrPrimitive(targetType, Integer.class, int.class)) {
      return Integer.valueOf(trimmed);
    }
    if (isSameOrPrimitive(targetType, Short.class, short.class)) {
      return Short.valueOf(trimmed);
    }
    if (isSameOrPrimitive(targetType, Byte.class, byte.class)) {
      return Byte.valueOf(trimmed);
    }
    if (isSameOrPrimitive(targetType, Double.class, double.class)) {
      final double value = Double.parseDouble(trimmed);
      assertFiniteDouble(value, trimmed);
      return Double.valueOf(value);
    }
    if (isSameOrPrimitive(targetType, Float.class, float.class)) {
      final float value = Float.parseFloat(trimmed);
      assertFiniteFloat(value, trimmed);
      return Float.valueOf(value);
    }
    if (isSameOrPrimitive(targetType, Boolean.class, boolean.class)) {
      return Boolean.valueOf(trimmed);
    }
    return null;
  }

  /** Parses Java Time types and enums or returns {@code null} when unsupported. */
  public static Comparable<?> parseTemporalOrEnum(
      final String trimmed, final Class<?> targetType) {
    if (Objects.equals(targetType, LocalDate.class)) {
      return LocalDate.parse(trimmed);
    }
    if (Objects.equals(targetType, LocalDateTime.class)) {
      return LocalDateTime.parse(trimmed);
    }
    if (Objects.equals(targetType, LocalTime.class)) {
      return LocalTime.parse(trimmed);
    }
    if (Objects.equals(targetType, Instant.class)) {
      return CriteriaExtendedTypeUtil.parseInstant(trimmed);
    }
    if (Objects.equals(targetType, OffsetDateTime.class)) {
      return CriteriaExtendedTypeUtil.parseOffsetDateTime(trimmed);
    }
    if (Objects.equals(targetType, ZonedDateTime.class)) {
      return ZonedDateTime.parse(trimmed);
    }
    if (targetType.isEnum()) {
      return CriteriaExtendedTypeUtil.parseEnumConstant(targetType, trimmed);
    }
    return null;
  }

  /** Returns {@code true} when {@code target} equals either boxed or primitive class. */
  public static boolean isSameOrPrimitive(
      final Class<?> target, final Class<?> boxed, final Class<?> primitive) {
    if (Objects.equals(target, boxed)) {
      return true;
    }
    return Objects.equals(target, primitive);
  }

  /** Rejects non-finite {@code Double} literals ({@code NaN}, {@code Infinity}). */
  public static void assertFiniteDouble(final double value, final String raw) {
    if (!Double.isFinite(value)) {
      throw new InvalidParameterException(CommonConstant.STR_VALUE, raw);
    }
  }

  /** Rejects non-finite {@code Float} literals ({@code NaN}, {@code Infinity}). */
  public static void assertFiniteFloat(final float value, final String raw) {
    if (!Float.isFinite(value)) {
      throw new InvalidParameterException(CommonConstant.STR_VALUE, raw);
    }
  }
}
