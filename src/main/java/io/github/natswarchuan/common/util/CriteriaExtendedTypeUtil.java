package io.github.natswarchuan.common.util;

import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.common.constant.EnterpriseOperationConstant;
import io.github.natswarchuan.common.constant.FilterOperatorConstant;
import jakarta.persistence.criteria.CriteriaBuilder;
import jakarta.persistence.criteria.Path;
import jakarta.persistence.criteria.Predicate;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Objects;

/**
 * Pure stateless conversion and SQL LIKE sanitization helpers extending dynamic criteria support
 * for Java {@link Enum}, {@link Instant}, {@link OffsetDateTime}, and escaped pattern matching.
 *
 * @author NatswarChuan
 * @version 0.1.2
 * @since 2026-12-08
 */
public final class CriteriaExtendedTypeUtil {

  private CriteriaExtendedTypeUtil() {
    throw new UnsupportedOperationException(CommonConstant.MSG_UTILITY_CLASS);
  }

  /**
   * Parses an {@link Enum} constant case-insensitively by matching declared constant names.
   *
   * @param targetClass enum class
   * @param rawValue trimmed textual value
   * @return matching {@link Comparable} enum constant, or {@code null} when unmatched
   */
  public static Comparable<?> parseEnumConstant(final Class<?> targetClass, final String rawValue) {
    if (Objects.isNull(targetClass)) {
      return null;
    }
    if (!targetClass.isEnum()) {
      return null;
    }
    if (Objects.isNull(rawValue)) {
      return null;
    }
    final Object[] constants = targetClass.getEnumConstants();
    if (Objects.isNull(constants)) {
      return null;
    }
    for (final Object constant : constants) {
      if (constant instanceof Enum<?> enumConst) {
        if (enumConst.name().equalsIgnoreCase(rawValue)) {
          return enumConst;
        }
      }
    }
    return null;
  }

  /**
   * Parses an ISO-8601 string into an {@link Instant}, tolerating offsetless local date-time strings
   * in UTC as fallback.
   *
   * @param rawValue trimmed temporal string
   * @return parsed {@link Instant}
   */
  public static Instant parseInstant(final String rawValue) {
    try {
      return Instant.parse(rawValue);
    } catch (final RuntimeException ex) {
      try {
        return OffsetDateTime.parse(rawValue).toInstant();
      } catch (final RuntimeException nestedEx) {
        return LocalDateTime.parse(rawValue).toInstant(ZoneOffset.UTC);
      }
    }
  }

  /**
   * Parses an ISO-8601 string into an {@link OffsetDateTime}, tolerating UTC instant strings and
   * offsetless local date-time strings in UTC.
   *
   * @param rawValue trimmed temporal string
   * @return parsed {@link OffsetDateTime}
   */
  public static OffsetDateTime parseOffsetDateTime(final String rawValue) {
    try {
      return OffsetDateTime.parse(rawValue);
    } catch (final RuntimeException ex) {
      try {
        return Instant.parse(rawValue).atOffset(ZoneOffset.UTC);
      } catch (final RuntimeException nestedEx) {
        return LocalDateTime.parse(rawValue).atOffset(ZoneOffset.UTC);
      }
    }
  }

  /**
   * Escapes SQL LIKE wildcards ({@code \}, {@code %}, {@code _}) so user-supplied substrings cannot
   * trigger wildcard amplification or full-table LIKE scans.
   *
   * @param rawInput candidate search string
   * @return LIKE-escaped string safe for {@code cb.like(..., '\\')}
   */
  public static String escapeSqlLikeWildcards(final String rawInput) {
    if (Objects.isNull(rawInput)) {
      return CommonConstant.EMPTY_STRING;
    }
    return rawInput
        .replace(
            EnterpriseOperationConstant.SQL_LIKE_ESCAPE_STR,
            EnterpriseOperationConstant.SQL_LIKE_ESCAPED_ESCAPE)
        .replace(
            EnterpriseOperationConstant.SQL_LIKE_PERCENT,
            EnterpriseOperationConstant.SQL_LIKE_ESCAPED_PERCENT)
        .replace(
            EnterpriseOperationConstant.SQL_LIKE_UNDERSCORE,
            EnterpriseOperationConstant.SQL_LIKE_ESCAPED_UNDERSCORE);
  }

  /**
   * Builds an empty-safe SQL {@code IN} or {@code NOT IN} predicate so empty CSV lists never emit
   * malformed {@code IN ()} SQL syntax.
   *
   * @param cb criteria builder
   * @param path attribute path
   * @param values comparable value list
   * @param negated {@code true} for {@code NOT IN}, {@code false} for {@code IN}
   * @return resulting {@link Predicate}
   */
  @SuppressWarnings({CommonConstant.SUPPRESS_UNCHECKED, CommonConstant.SUPPRESS_RAWTYPES})
  public static Predicate buildMembershipPredicate(
      final CriteriaBuilder cb,
      final Path path,
      final List<?> values,
      final boolean negated) {
    if (Objects.isNull(values)) {
      return emptyMembershipPredicate(cb, negated);
    }
    if (values.isEmpty()) {
      return emptyMembershipPredicate(cb, negated);
    }
    if (negated) {
      return cb.not(path.in(values));
    }
    return path.in(values);
  }

  /** Returns conjunction for empty NOT IN or disjunction for empty IN clauses. */
  public static Predicate emptyMembershipPredicate(
      final CriteriaBuilder cb, final boolean negated) {
    if (negated) {
      return cb.conjunction();
    }
    return cb.disjunction();
  }

  /**
   * Builds a relational comparison predicate ({@code ne}, {@code gt}, {@code gte}, {@code lt},
   * {@code lte}, or default equality) for {@link Comparable} attributes.
   *
   * @param <Y> comparable attribute type
   * @param cb criteria builder
   * @param path target path
   * @param operator filter operator
   * @param value typed value
   * @return constructed {@link Predicate}
   */
  public static <Y extends Comparable<? super Y>> Predicate buildComparisonPredicate(
      final CriteriaBuilder cb, final Path<Y> path, final String operator, final Y value) {
    if (Objects.equals(operator, FilterOperatorConstant.OP_NE)) {
      return cb.notEqual(path, value);
    }
    if (Objects.equals(operator, FilterOperatorConstant.OP_GT)) {
      return cb.greaterThan(path, value);
    }
    if (Objects.equals(operator, FilterOperatorConstant.OP_GTE)) {
      return cb.greaterThanOrEqualTo(path, value);
    }
    if (Objects.equals(operator, FilterOperatorConstant.OP_LT)) {
      return cb.lessThan(path, value);
    }
    if (Objects.equals(operator, FilterOperatorConstant.OP_LTE)) {
      return cb.lessThanOrEqualTo(path, value);
    }
    return cb.equal(path, value);
  }
}
