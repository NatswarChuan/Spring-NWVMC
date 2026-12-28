package io.github.natswarchuan.core.helper;

import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.common.constant.LogConstant;
import io.github.natswarchuan.common.util.ExtendedScalarParserUtil;
import io.github.natswarchuan.core.annotation.AutoComponent;
import io.github.natswarchuan.exception.InvalidParameterException;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import lombok.extern.slf4j.Slf4j;

/**
 * Helper converting raw query parameter strings into target JPA {@link Comparable} attribute types
 * via {@link ExtendedScalarParserUtil}, throwing {@link InvalidParameterException} (HTTP 400) on
 * null, malformed, non-finite, or unsupported types.
 *
 * @author NatswarChuan
 * @version 0.1.6
 * @since 2026-11-02
 */
@Slf4j
@AutoComponent
public final class CriteriaValueConverterHelper {

  /** Converts a raw string value into the target type of the entity attribute. */
  public <C extends Comparable<? super C>> C convertToComparable(
      final String fieldPath, final String rawValue, final Class<?> targetType) {
    if (Objects.isNull(rawValue)) {
      throw new InvalidParameterException(fieldPath, CommonConstant.STR_NULL);
    }
    if (Objects.isNull(targetType)) {
      throw new InvalidParameterException(fieldPath, CommonConstant.STR_NULL);
    }
    log.debug(LogConstant.START_METHOD_WITH_PARAM, LogConstant.OP_CONVERT_TO_COMPARABLE, fieldPath);
    try {
      return parseByTargetType(rawValue.trim(), targetType);
    } catch (final InvalidParameterException invalidEx) {
      throw invalidEx;
    } catch (final RuntimeException ex) {
      log.warn(LogConstant.LOG_VALIDATION_ERROR, ex.getMessage(), ex);
      throw new InvalidParameterException(fieldPath, ex.getMessage());
    }
  }

  /** Parses {@code trimmed} strictly into {@code targetType} or throws HTTP 400 on unknown type. */
  @SuppressWarnings(CommonConstant.SUPPRESS_UNCHECKED)
  public <C extends Comparable<? super C>> C parseByTargetType(
      final String trimmed, final Class<?> targetType) {
    final Comparable<?> parsed =
        ExtendedScalarParserUtil.parseSupportedScalarOrNull(trimmed, targetType);
    if (Objects.isNull(parsed)) {
      throw new InvalidParameterException(CommonConstant.STR_VALUE, trimmed);
    }
    return (C) parsed;
  }

  /** Checks whether {@code targetType} is boxed or primitive {@code Long}. */
  public boolean isLongType(final Class<?> targetType) {
    return ExtendedScalarParserUtil.isSameOrPrimitive(targetType, Long.class, long.class);
  }

  /** Checks whether {@code targetType} is boxed or primitive {@code Integer}. */
  public boolean isIntegerType(final Class<?> targetType) {
    return ExtendedScalarParserUtil.isSameOrPrimitive(targetType, Integer.class, int.class);
  }

  /** Checks whether {@code targetType} is boxed or primitive {@code Double}. */
  public boolean isDoubleType(final Class<?> targetType) {
    return ExtendedScalarParserUtil.isSameOrPrimitive(targetType, Double.class, double.class);
  }

  /** Checks whether {@code targetType} is boxed or primitive {@code Boolean}. */
  public boolean isBooleanType(final Class<?> targetType) {
    return ExtendedScalarParserUtil.isSameOrPrimitive(targetType, Boolean.class, boolean.class);
  }

  /** Parses temporal or enum values strictly via {@link ExtendedScalarParserUtil}. */
  @SuppressWarnings(CommonConstant.SUPPRESS_UNCHECKED)
  public <C extends Comparable<? super C>> C parseTemporalType(
      final String trimmed, final Class<?> targetType) {
    final Comparable<?> parsed = ExtendedScalarParserUtil.parseTemporalOrEnum(trimmed, targetType);
    if (Objects.isNull(parsed)) {
      throw new InvalidParameterException(CommonConstant.STR_VALUE, trimmed);
    }
    return (C) parsed;
  }

  /** Resolves an enum comparable or throws {@link InvalidParameterException} when unmatched. */
  @SuppressWarnings(CommonConstant.SUPPRESS_UNCHECKED)
  public <C extends Comparable<? super C>> C resolveEnumComparable(
      final Class<?> targetType, final String trimmed) {
    final Comparable<?> matched = ExtendedScalarParserUtil.parseTemporalOrEnum(trimmed, targetType);
    if (Objects.isNull(matched)) {
      throw new InvalidParameterException(CommonConstant.STR_VALUE, trimmed);
    }
    return (C) matched;
  }

  /** Converts a comma-separated string into a list of type-converted values. */
  public <C extends Comparable<? super C>> List<C> convertCsvToComparableList(
      final String fieldPath, final String rawCsv, final Class<?> targetType) {
    if (Objects.isNull(rawCsv)) {
      return new ArrayList<>();
    }
    final List<C> values = new ArrayList<>();
    for (final String part : rawCsv.split(CommonConstant.COMMA_SEPARATOR)) {
      final String clean = part.trim();
      if (!clean.isEmpty()) {
        values.add(convertToComparable(fieldPath, clean, targetType));
      }
    }
    return values;
  }
}
