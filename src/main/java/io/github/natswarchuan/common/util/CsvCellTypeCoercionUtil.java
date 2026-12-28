package io.github.natswarchuan.common.util;

import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.exception.InvalidParameterException;
import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.util.Objects;

/**
 * Pure Java reflection and type coercion utility supporting CSV bulk ingestion via shared {@link
 * ExtendedScalarParserUtil} (supporting enums, extended numerics, and Java Time types).
 *
 * @author NatswarChuan
 * @version 0.1.6
 * @since 2026-11-15
 */
public final class CsvCellTypeCoercionUtil {

  private CsvCellTypeCoercionUtil() {
    throw new UnsupportedOperationException(CommonConstant.MSG_UTILITY_CLASS);
  }

  /** Locates a matching declared or inherited field on an entity class for a CSV column header. */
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

  /** Checks whether a field is non-static and matches raw header or camelCase candidate. */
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

  /** Sets a coerced field value reflectively on the target entity instance. */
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

  /** Converts a CSV string cell into the target attribute Java type via shared scalar parser. */
  public static Object convertValueToFieldType(
      final String cellValue, final Class<?> targetType) {
    if (Objects.isNull(cellValue)) {
      return null;
    }
    final String trimmed = cellValue.trim();
    if (trimmed.isEmpty()) {
      return null;
    }
    final Comparable<?> parsed =
        ExtendedScalarParserUtil.parseSupportedScalarOrNull(trimmed, targetType);
    if (Objects.isNull(parsed)) {
      throw new InvalidParameterException(CommonConstant.STR_VALUE, trimmed);
    }
    return parsed;
  }

  /** Converts scalar primitive, wrapper numeric, boolean, and temporal CSV cell strings. */
  public static Object convertPrimitiveOrTemporalCell(
      final String trimmed, final Class<?> targetType) {
    return convertValueToFieldType(trimmed, targetType);
  }

  /** Converts ISO date/timestamp/enum cell strings via shared {@link ExtendedScalarParserUtil}. */
  public static Object convertTemporalCell(final String trimmed, final Class<?> targetType) {
    return ExtendedScalarParserUtil.parseTemporalOrEnum(trimmed, targetType);
  }
}
