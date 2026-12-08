package io.github.natswarchuan.common.util;

import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.common.constant.ErrorConstant;
import io.github.natswarchuan.common.constant.FilterOperatorConstant;
import io.github.natswarchuan.common.constant.LogConstant;
import io.github.natswarchuan.common.constant.SecurityConstant;
import io.github.natswarchuan.common.dto.FilterCriteriaDto;
import io.github.natswarchuan.exception.InvalidParameterException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import lombok.extern.slf4j.Slf4j;

/**
 * Pure stateless query parameter security validator and dynamic filter expression parser.
 *
 * @author NatswarChuan
 * @version 0.0.1
 * @since 2026-11-15
 */
@Slf4j
public final class QueryFilterParameterUtil {

  private QueryFilterParameterUtil() {
    throw new UnsupportedOperationException(CommonConstant.MSG_UTILITY_CLASS);
  }

  /**
   * Parses a query parameter key into an attribute/association path and comparison operator.
   *
   * @param rawKey query parameter key (e.g. {@code price.gte}, {@code code})
   * @param value filter raw value
   * @return parsed {@link FilterCriteriaDto}
   */
  public static FilterCriteriaDto parseSingleFilterCriterion(
      final String rawKey, final String value) {
    final int lastDotIndex = rawKey.lastIndexOf(CommonConstant.DOT_SEPARATOR);
    if (lastDotIndex <= CommonConstant.ZERO) {
      validateFieldPathSafety(rawKey);
      return FilterCriteriaDto.builder()
          .fieldPath(rawKey)
          .operator(FilterOperatorConstant.OP_EQ)
          .rawValue(value)
          .build();
    }

    final String suffix = rawKey.substring(lastDotIndex + CommonConstant.ONE);
    if (isRecognizedOperator(suffix)) {
      final String fieldPath = rawKey.substring(CommonConstant.ZERO, lastDotIndex);
      validateFieldPathSafety(fieldPath);
      return FilterCriteriaDto.builder()
          .fieldPath(fieldPath)
          .operator(suffix)
          .rawValue(value)
          .build();
    }

    validateFieldPathSafety(rawKey);
    return FilterCriteriaDto.builder()
        .fieldPath(rawKey)
        .operator(FilterOperatorConstant.OP_EQ)
        .rawValue(value)
        .build();
  }

  /**
   * Validates safety of attribute path strings to prevent SQL/JPAQL injection.
   *
   * @param fieldPath attribute path to validate
   * @throws InvalidParameterException if path contains illegal characters
   */
  public static void validateFieldPathSafety(final String fieldPath) {
    if (Objects.isNull(fieldPath)) {
      return;
    }
    final String trimmed = fieldPath.trim();
    if (trimmed.isEmpty()) {
      return;
    }
    if (!SecurityConstant.PATTERN_SAFE_FIELD_PATH.matcher(trimmed).matches()) {
      throw new InvalidParameterException(CommonConstant.FIELD_FIELD_PATH, trimmed);
    }
  }

  /**
   * Validates filter query parameter value for SQL injection or XSS payloads.
   *
   * @param key parameter key
   * @param value parameter value
   * @throws InvalidParameterException if malicious pattern is detected
   */
  public static void validateQueryValueSafety(final String key, final String value) {
    if (Objects.isNull(value)) {
      return;
    }
    if (SecurityConstant.PATTERN_MALICIOUS_SQL.matcher(value).matches()) {
      log.warn(LogConstant.LOG_MALICIOUS_QUERY, key, value);
      throw new InvalidParameterException(key, ErrorConstant.ERR_MALICIOUS_QUERY_DETECTED);
    }
    if (SecurityConstant.PATTERN_XSS.matcher(value).matches()) {
      log.warn(LogConstant.LOG_MALICIOUS_QUERY, key, value);
      throw new InvalidParameterException(key, ErrorConstant.ERR_MALICIOUS_QUERY_DETECTED);
    }
  }

  /**
   * Extracts a trimmed string parameter value or returns the supplied default when absent or blank.
   *
   * @param params URL query parameter map
   * @param key lookup parameter name
   * @param defaultValue fallback value
   * @return resolved non-blank value or default
   */
  public static String extractOrDefault(
      final Map<String, String> params, final String key, final String defaultValue) {
    if (Objects.isNull(params)) {
      return defaultValue;
    }
    final String value = params.get(key);
    if (Objects.isNull(value)) {
      return defaultValue;
    }
    final String trimmed = value.trim();
    if (trimmed.isEmpty()) {
      return defaultValue;
    }
    return trimmed;
  }

  /**
   * Splits a comma-separated attribute list into validated safe field paths.
   *
   * @param rawCsv raw CSV attribute list
   * @return immutable list of validated attribute paths
   */
  public static List<String> parseCommaSeparatedList(final String rawCsv) {
    if (Objects.isNull(rawCsv)) {
      return Collections.emptyList();
    }
    final String trimmed = rawCsv.trim();
    if (trimmed.isEmpty()) {
      return Collections.emptyList();
    }
    final String[] tokens = trimmed.split(CommonConstant.COMMA_SEPARATOR);
    final List<String> results = new ArrayList<>();
    for (final String token : tokens) {
      final String cleanToken = token.trim();
      if (!cleanToken.isEmpty()) {
        validateFieldPathSafety(cleanToken);
        results.add(cleanToken);
      }
    }
    return results;
  }

  /**
   * Checks whether a suffix corresponds to a recognized dynamic filter operator.
   *
   * @param suffix operator suffix string
   * @return {@code true} if operator is supported
   */
  public static boolean isRecognizedOperator(final String suffix) {
    return FilterOperatorConstant.ALL_OPERATORS.contains(suffix);
  }
}

