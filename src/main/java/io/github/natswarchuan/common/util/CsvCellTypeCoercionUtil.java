package io.github.natswarchuan.common.util;

import io.github.natswarchuan.common.constant.CommonConstant;
import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Objects;
import java.util.UUID;

/**
 * Pure Java reflection and type coercion utility supporting CSV bulk ingestion and field mapping.
 *
 * @author NatswarChuan
 * @version 0.0.1
 * @since 2026-11-15
 */
public final class CsvCellTypeCoercionUtil {

  private CsvCellTypeCoercionUtil() {
    throw new UnsupportedOperationException(CommonConstant.MSG_UTILITY_CLASS);
  }

  /**
   * Locates a matching declared or inherited field on an entity class for a CSV column header.
   *
   * @param <E> entity type
   * @param entityClass target entity class
   * @param normalizedHeader cleaned header name
   * @return matched {@link Field} or {@code null}
   */
  public static <E> Field findMatchingField(
      final Class<E> entityClass, final String normalizedHeader) {
    if (normalizedHeader.isEmpty()) {
      return null;
    }
    final String camelCaseCandidate =
        CsvParsingAndCoercionUtil.toCamelCaseFromSnakeCase(normalizedHeader);
    for (final Field field : ReflectionMetadataCacheUtil.resolveAllHierarchyFields(entityClass)) {
      if (isEligibleField(field, normalizedHeader, camelCaseCandidate)) {
        return field;
      }
    }
    return null;
  }

  /**
   * Checks whether a field is non-static and matches either raw header or camelCase candidate.
   *
   * @param field reflection field
   * @param rawCandidate normalized raw candidate
   * @param camelCandidate camelCase converted candidate
   * @return {@code true} if matching
   */
  public static boolean isEligibleField(
      final Field field, final String rawCandidate, final String camelCandidate) {
    if (Modifier.isStatic(field.getModifiers())) {
      return false;
    }
    final String name = field.getName();
    if (Objects.equals(name, rawCandidate)) {
      return true;
    }
    if (name.equalsIgnoreCase(rawCandidate)) {
      return true;
    }
    return name.equalsIgnoreCase(camelCandidate);
  }

  /**
   * Sets a coerced field value reflectively on the target entity instance.
   *
   * @param <E> entity type
   * @param entity target entity instance
   * @param field target reflection field
   * @param value converted attribute value
   * @return {@code null} on success, or the caught exception message/cause exception on failure
   */
  public static <E> Exception assignFieldValueSafely(
      final E entity, final Field field, final Object value) {
    try {
      field.trySetAccessible();
      field.set(entity, value);
      return null;
    } catch (final Exception ex) {
      return ex;
    }
  }

  /**
   * Converts a CSV string cell into the target attribute Java type.
   *
   * @param cellValue raw cell value
   * @param targetType destination Java class
   * @return coerced typed value or {@code null}
   */
  public static Object convertValueToFieldType(
      final String cellValue, final Class<?> targetType) {
    if (Objects.isNull(cellValue)) {
      return null;
    }
    final String trimmed = cellValue.trim();
    if (trimmed.isEmpty()) {
      return null;
    }
    if (Objects.equals(targetType, String.class)) {
      return trimmed;
    }
    if (Objects.equals(targetType, UUID.class)) {
      return UUID.fromString(trimmed);
    }
    if (Objects.equals(targetType, BigDecimal.class)) {
      return new BigDecimal(trimmed);
    }
    return convertPrimitiveOrTemporalCell(trimmed, targetType);
  }

  /**
   * Converts scalar primitive, wrapper numeric, boolean, and temporal CSV cell strings.
   *
   * @param trimmed trimmed non-empty cell string
   * @param targetType destination Java class
   * @return coerced typed value
   */
  public static Object convertPrimitiveOrTemporalCell(
      final String trimmed, final Class<?> targetType) {
    if (Objects.equals(targetType, Integer.class)) {
      return Integer.valueOf(trimmed);
    }
    if (Objects.equals(targetType, int.class)) {
      return Integer.valueOf(trimmed);
    }
    if (Objects.equals(targetType, Long.class)) {
      return Long.valueOf(trimmed);
    }
    if (Objects.equals(targetType, long.class)) {
      return Long.valueOf(trimmed);
    }
    if (Objects.equals(targetType, Double.class)) {
      return Double.valueOf(trimmed);
    }
    if (Objects.equals(targetType, double.class)) {
      return Double.valueOf(trimmed);
    }
    if (Objects.equals(targetType, Boolean.class)) {
      return Boolean.valueOf(trimmed);
    }
    if (Objects.equals(targetType, boolean.class)) {
      return Boolean.valueOf(trimmed);
    }
    return convertTemporalCell(trimmed, targetType);
  }

  /**
   * Converts ISO date/timestamp cell strings to Java Time types when requested.
   *
   * @param trimmed trimmed cell text
   * @param targetType target Java type
   * @return parsed temporal object or raw string fallback
   */
  public static Object convertTemporalCell(final String trimmed, final Class<?> targetType) {
    if (Objects.equals(targetType, LocalDate.class)) {
      return LocalDate.parse(trimmed);
    }
    if (Objects.equals(targetType, Instant.class)) {
      return Instant.parse(trimmed);
    }
    if (Objects.equals(targetType, LocalDateTime.class)) {
      return LocalDateTime.parse(trimmed);
    }
    return trimmed;
  }
}

