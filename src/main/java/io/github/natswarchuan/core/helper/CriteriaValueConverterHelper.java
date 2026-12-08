package io.github.natswarchuan.core.helper;

import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.common.constant.LogConstant;
import io.github.natswarchuan.common.util.CriteriaExtendedTypeUtil;
import io.github.natswarchuan.exception.InvalidParameterException;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.UUID;
import lombok.extern.slf4j.Slf4j;
import io.github.natswarchuan.core.annotation.AutoComponent;

/**
 * Helper that converts raw query parameter strings into the target Java type of a JPA attribute.
 *
 * <p>Fully supports {@link UUID}, {@link String}, {@link BigDecimal}, {@link Long}, {@link Integer},
 * {@link Double}, {@link Boolean}, {@link LocalDate} and {@link LocalDateTime}, and throws
 * {@link InvalidParameterException} (HTTP 400) when the format is invalid.
 *
 * @author NatswarChuan
 * @version 0.0.1
 * @since 2026-11-02
 */
@Slf4j
@AutoComponent
public final class CriteriaValueConverterHelper {

  /**
   * Converts a raw string value into the target type of the entity attribute.
   *
   * @param <C> the {@link Comparable} type
   * @param fieldPath the path of the attribute being filtered
   * @param rawValue the raw string value from the URL
   * @param targetType the Java type of the JPA attribute
   * @return the converted {@link Comparable} value of the matching type
   */
  public <C extends Comparable<? super C>> C convertToComparable(
      final String fieldPath,
      final String rawValue,
      final Class<?> targetType) {
    Objects.requireNonNull(rawValue);
    Objects.requireNonNull(targetType);
    log.debug(LogConstant.START_METHOD_WITH_PARAM, LogConstant.OP_CONVERT_TO_COMPARABLE, fieldPath);

    try {
      return parseByTargetType(rawValue.trim(), targetType);
    } catch (final RuntimeException ex) {
      log.warn(LogConstant.LOG_VALIDATION_ERROR, ex.getMessage(), ex);
      throw new InvalidParameterException(fieldPath, ex.getMessage());
    }
  }

  /**
   * Parses the string according to the exact target type.
   *
   * @param <C> the {@link Comparable} type
   * @param trimmed the trimmed string
   * @param targetType the target type
   * @return the converted value
   */
  @SuppressWarnings(CommonConstant.SUPPRESS_UNCHECKED)
  public <C extends Comparable<? super C>> C parseByTargetType(
      final String trimmed,
      final Class<?> targetType) {
    if (Objects.equals(targetType, String.class)) {
      return (C) trimmed;
    }
    if (Objects.equals(targetType, UUID.class)) {
      return (C) UUID.fromString(trimmed);
    }
    if (Objects.equals(targetType, BigDecimal.class)) {
      return (C) new BigDecimal(trimmed);
    }
    if (isLongType(targetType)) {
      return (C) Long.valueOf(trimmed);
    }
    if (isIntegerType(targetType)) {
      return (C) Integer.valueOf(trimmed);
    }
    if (isDoubleType(targetType)) {
      return (C) Double.valueOf(trimmed);
    }
    if (isBooleanType(targetType)) {
      return (C) Boolean.valueOf(trimmed);
    }
    return parseTemporalType(trimmed, targetType);
  }

  /**
   * Checks whether the target type is Long.
   *
   * @param targetType the type to check
   * @return {@code true} if it is Long
   */
  public boolean isLongType(final Class<?> targetType) {
    if (Objects.equals(targetType, Long.class)) {
      return true;
    }
    return Objects.equals(targetType, long.class);
  }

  /**
   * Checks whether the target type is Integer.
   *
   * @param targetType the type to check
   * @return {@code true} if it is Integer
   */
  public boolean isIntegerType(final Class<?> targetType) {
    if (Objects.equals(targetType, Integer.class)) {
      return true;
    }
    return Objects.equals(targetType, int.class);
  }

  /**
   * Checks whether the target type is Double.
   *
   * @param targetType the type to check
   * @return {@code true} if it is Double
   */
  public boolean isDoubleType(final Class<?> targetType) {
    if (Objects.equals(targetType, Double.class)) {
      return true;
    }
    return Objects.equals(targetType, double.class);
  }

  /**
   * Checks whether the target type is Boolean.
   *
   * @param targetType the type to check
   * @return {@code true} if it is Boolean
   */
  public boolean isBooleanType(final Class<?> targetType) {
    if (Objects.equals(targetType, Boolean.class)) {
      return true;
    }
    return Objects.equals(targetType, boolean.class);
  }

  /**
   * Parses temporal types {@link LocalDate} or {@link LocalDateTime}.
   *
   * @param <C> the {@link Comparable} type
   * @param trimmed the ISO-8601 date/time string
   * @param targetType the target type
   * @return the temporal value, or the original string
   */
  @SuppressWarnings(CommonConstant.SUPPRESS_UNCHECKED)
  public <C extends Comparable<? super C>> C parseTemporalType(
      final String trimmed,
      final Class<?> targetType) {
    if (Objects.equals(targetType, LocalDate.class)) {
      return (C) LocalDate.parse(trimmed);
    }
    if (Objects.equals(targetType, LocalDateTime.class)) {
      return (C) LocalDateTime.parse(trimmed);
    }
    if (Objects.equals(targetType, Instant.class)) {
      return (C) CriteriaExtendedTypeUtil.parseInstant(trimmed);
    }
    if (Objects.equals(targetType, OffsetDateTime.class)) {
      return (C) CriteriaExtendedTypeUtil.parseOffsetDateTime(trimmed);
    }
    if (targetType.isEnum()) {
      return resolveEnumComparable(targetType, trimmed);
    }
    return (C) trimmed;
  }

  /** Resolves an enum comparable or throws {@link InvalidParameterException} when unmatched. */
  @SuppressWarnings(CommonConstant.SUPPRESS_UNCHECKED)
  public <C extends Comparable<? super C>> C resolveEnumComparable(
      final Class<?> targetType, final String trimmed) {
    final Comparable<?> matched = CriteriaExtendedTypeUtil.parseEnumConstant(targetType, trimmed);
    if (Objects.isNull(matched)) {
      throw new InvalidParameterException(CommonConstant.STR_VALUE, trimmed);
    }
    return (C) matched;
  }

  /**
   * Converts a comma-separated string into a list of type-converted values.
   *
   * @param <C> the {@link Comparable} type
   * @param fieldPath the path of the field being filtered
   * @param rawCsv the comma-separated values
   * @param targetType the target type of the field
   * @return the list of converted values for an SQL IN clause
   */
  public <C extends Comparable<? super C>> List<C> convertCsvToComparableList(
      final String fieldPath,
      final String rawCsv,
      final Class<?> targetType) {
    final String[] parts = rawCsv.split(CommonConstant.COMMA_SEPARATOR);
    final List<C> values = new ArrayList<>();
    for (final String part : parts) {
      final String clean = part.trim();
      if (!clean.isEmpty()) {
        values.add(convertToComparable(fieldPath, clean, targetType));
      }
    }
    return values;
  }
}
