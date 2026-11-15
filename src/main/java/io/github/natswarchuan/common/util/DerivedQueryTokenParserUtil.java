package io.github.natswarchuan.common.util;

import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.common.constant.EnterpriseOperationConstant;
import io.github.natswarchuan.common.constant.FilterOperatorConstant;
import io.github.natswarchuan.common.dto.FilterCriteriaDto;
import java.lang.reflect.Array;
import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Objects;

/**
 * Pure stateless utility parsing derived controller method names (e.g. {@code findBy...OrderBy...})
 * into dynamic filter criteria and sort descriptors.
 *
 * @author NatswarChuan
 * @version 0.0.1
 * @since 2026-11-15
 */
public final class DerivedQueryTokenParserUtil {

  private DerivedQueryTokenParserUtil() {
    throw new UnsupportedOperationException(CommonConstant.MSG_UTILITY_CLASS);
  }

  /**
   * Normalizes method arguments (scalar or array) into a list of strings.
   *
   * @param <A> argument parameter type
   * @param args argument object or array
   * @return normalized list of argument strings
   */
  public static <A> List<String> normalizeDerivedArguments(final A args) {
    final List<String> values = new ArrayList<>();
    if (Objects.isNull(args)) {
      return values;
    }
    if (args.getClass().isArray()) {
      final int len = Array.getLength(args);
      for (int i = CommonConstant.ZERO; i < len; i++) {
        values.add(String.valueOf(Array.get(args, i)));
      }
      return values;
    }
    values.add(String.valueOf(args));
    return values;
  }

  /**
   * Converts argument parameter into a list of strings supporting lists, scalars, and arrays.
   *
   * @param <A> argument parameter type
   * @param argValues argument object, list, or array
   * @return list of string values
   */
  public static <A> List<String> extractNormalizedList(final A argValues) {
    if (argValues instanceof List<?> list) {
      final List<String> result = new ArrayList<>();
      for (int i = CommonConstant.ZERO; i < list.size(); i++) {
        result.add(String.valueOf(list.get(i)));
      }
      return result;
    }
    return normalizeDerivedArguments(argValues);
  }

  /**
   * Parses an individual derived query expression token into a {@link FilterCriteriaDto}.
   *
   * @param entityClass target entity class
   * @param token method expression branch token
   * @param rawVal argument value string
   * @return parsed {@link FilterCriteriaDto}
   */
  public static FilterCriteriaDto parseSingleDerivedToken(
      final Class<?> entityClass, final String token, final String rawVal) {
    final String operator = detectOperatorFromToken(token);
    final String strippedField = stripOperatorSuffix(token);
    final String resolvedPath = resolveFieldOrRelationPath(entityClass, strippedField);
    return FilterCriteriaDto.builder()
        .fieldPath(resolvedPath)
        .operator(operator)
        .rawValue(String.valueOf(rawVal))
        .build();
  }

  /**
   * Detects the filter operator code from a derived method token suffix.
   *
   * @param token method branch token
   * @return operator code matching {@link FilterOperatorConstant}
   */
  public static String detectOperatorFromToken(final String token) {
    if (token.endsWith(EnterpriseOperationConstant.SUFFIX_GREATER_THAN_EQUAL)) {
      return FilterOperatorConstant.OP_GTE;
    }
    if (token.endsWith(EnterpriseOperationConstant.SUFFIX_LESS_THAN_EQUAL)) {
      return FilterOperatorConstant.OP_LTE;
    }
    if (token.endsWith(EnterpriseOperationConstant.SUFFIX_GREATER_THAN)) {
      return FilterOperatorConstant.OP_GT;
    }
    if (token.endsWith(EnterpriseOperationConstant.SUFFIX_LESS_THAN)) {
      return FilterOperatorConstant.OP_LT;
    }
    return detectStringOrCollectionOperator(token);
  }

  /**
   * Detects string pattern or collection operators from the token suffix.
   *
   * @param token method branch token
   * @return operator code
   */
  public static String detectStringOrCollectionOperator(final String token) {
    if (token.endsWith(EnterpriseOperationConstant.SUFFIX_CONTAINING)) {
      return FilterOperatorConstant.OP_LIKE;
    }
    if (token.endsWith(EnterpriseOperationConstant.SUFFIX_STARTING_WITH)) {
      return FilterOperatorConstant.OP_STARTS_WITH;
    }
    if (token.endsWith(EnterpriseOperationConstant.SUFFIX_ENDING_WITH)) {
      return FilterOperatorConstant.OP_ENDS_WITH;
    }
    if (token.endsWith(EnterpriseOperationConstant.SUFFIX_IN)) {
      return FilterOperatorConstant.OP_IN;
    }
    if (token.endsWith(EnterpriseOperationConstant.SUFFIX_NOT)) {
      return FilterOperatorConstant.OP_NE;
    }
    return FilterOperatorConstant.OP_EQ;
  }

  /**
   * Strips any recognized operator suffix from a method token.
   *
   * @param token method branch token
   * @return stripped PascalCase field name
   */
  public static String stripOperatorSuffix(final String token) {
    final String[] suffixes = {
      EnterpriseOperationConstant.SUFFIX_GREATER_THAN_EQUAL,
      EnterpriseOperationConstant.SUFFIX_LESS_THAN_EQUAL,
      EnterpriseOperationConstant.SUFFIX_GREATER_THAN,
      EnterpriseOperationConstant.SUFFIX_LESS_THAN,
      EnterpriseOperationConstant.SUFFIX_CONTAINING,
      EnterpriseOperationConstant.SUFFIX_STARTING_WITH,
      EnterpriseOperationConstant.SUFFIX_ENDING_WITH,
      EnterpriseOperationConstant.SUFFIX_IGNORE_CASE,
      EnterpriseOperationConstant.SUFFIX_IN,
      EnterpriseOperationConstant.SUFFIX_NOT
    };
    for (final String suffix : suffixes) {
      if (token.endsWith(suffix)) {
        return token.substring(CommonConstant.ZERO, token.length() - suffix.length());
      }
    }
    return token;
  }

  /**
   * Resolves a PascalCase field token into a direct attribute or nested relationship path.
   *
   * @param entityClass root entity class
   * @param pascalField PascalCase field name
   * @return resolved field or association path
   */
  public static String resolveFieldOrRelationPath(
      final Class<?> entityClass, final String pascalField) {
    final String camelCase = decapitalize(pascalField);
    if (Objects.nonNull(PureJavaBeanAccessorUtil.findField(entityClass, camelCase))) {
      return camelCase;
    }
    for (final Field field : ReflectionMetadataCacheUtil.resolveAllHierarchyFields(entityClass)) {
      final String nestedCandidate = matchRelationPrefix(camelCase, field.getName());
      if (Objects.nonNull(nestedCandidate)) {
        return nestedCandidate;
      }
    }
    return camelCase;
  }

  /**
   * Checks whether camelCase string starts with an entity relationship name plus nested field.
   *
   * @param camelCase candidate camelCase field path
   * @param relationName relationship field name
   * @return dot-separated path if matched or {@code null}
   */
  public static String matchRelationPrefix(final String camelCase, final String relationName) {
    if (!camelCase.startsWith(relationName)) {
      return null;
    }
    final String remainder = camelCase.substring(relationName.length());
    if (remainder.isEmpty()) {
      return null;
    }
    return relationName + CommonConstant.DOT_SEPARATOR + decapitalize(remainder);
  }

  /**
   * Resolves sort direction from the {@code OrderBy} clause.
   *
   * @param orderClause clause following OrderBy
   * @return {@code asc} or {@code desc}
   */
  public static String resolveDerivedSortDirection(final String orderClause) {
    if (orderClause.endsWith(EnterpriseOperationConstant.DERIVED_DESC_SUFFIX)) {
      return CommonConstant.SORT_DESC;
    }
    return CommonConstant.SORT_ASC;
  }

  /**
   * Resolves sort field path from the {@code OrderBy} clause.
   *
   * @param entityClass entity class
   * @param orderClause clause following OrderBy
   * @return resolved sort field name
   */
  public static String resolveDerivedSortField(
      final Class<?> entityClass, final String orderClause) {
    if (orderClause.endsWith(EnterpriseOperationConstant.DERIVED_DESC_SUFFIX)) {
      final String rawField =
          orderClause.substring(
              CommonConstant.ZERO,
              orderClause.length() - EnterpriseOperationConstant.DERIVED_DESC_SUFFIX.length());
      return resolveFieldOrRelationPath(entityClass, rawField);
    }
    if (orderClause.endsWith(EnterpriseOperationConstant.DERIVED_ASC_SUFFIX)) {
      final String rawField =
          orderClause.substring(
              CommonConstant.ZERO,
              orderClause.length() - EnterpriseOperationConstant.DERIVED_ASC_SUFFIX.length());
      return resolveFieldOrRelationPath(entityClass, rawField);
    }
    return resolveFieldOrRelationPath(entityClass, orderClause);
  }

  /**
   * Safely retrieves an element from the argument list by index.
   *
   * @param argValues list of argument strings
   * @param index target index
   * @return element at index or {@code null} if out of bounds
   */
  public static String extractArgAt(final List<String> argValues, final int index) {
    if (index < argValues.size()) {
      return argValues.get(index);
    }
    return null;
  }

  /**
   * Converts the first character of a string to lowercase.
   *
   * @param input raw string
   * @return camelCase string
   */
  public static String decapitalize(final String input) {
    if (input.isEmpty()) {
      return input;
    }
    return input.substring(CommonConstant.ZERO, CommonConstant.ONE).toLowerCase(Locale.ROOT)
        + input.substring(CommonConstant.ONE);
  }
}

