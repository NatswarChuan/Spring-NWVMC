package io.github.natswarchuan.core.helper;

import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.common.constant.EnterpriseOperationConstant;
import io.github.natswarchuan.common.constant.FilterOperatorConstant;
import io.github.natswarchuan.common.dto.DynamicQueryRequestDto;
import io.github.natswarchuan.common.dto.FilterCriteriaDto;
import io.github.natswarchuan.exception.custom.ProxyInvocationException;
import io.github.natswarchuan.exception.custom.ResourceNotFoundException;
import java.lang.reflect.Array;
import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import lombok.RequiredArgsConstructor;
import io.github.natswarchuan.core.annotation.AutoComponent;
import io.github.natswarchuan.common.util.PureJavaBeanAccessorHelper;
import io.github.natswarchuan.common.util.ReflectionMetadataCacheUtil;

/**
 * Helper resolving and executing dynamic derived query methods based on naming conventions.
 *
 * <p>Supports derived signatures such as {@code findBy...}, {@code findAllBy...},
 * {@code countBy...}, and {@code existsBy...}.
 *
 * @author NatswarChuan
 */
@AutoComponent
@RequiredArgsConstructor
public final class DynamicDerivedQueryHelper {

  private final DynamicJpaExecutionHelper jpaExecutionHelper;

  /**
   * Executes a derived controller query method supporting logical {@code And}, comparison operators,
   * {@code OrderBy} clauses, and nested association paths.
   *
   * @param <E> the entity type
   * @param <R> the return result type
   * @param <A> the input arguments type
   * @param entityClass the entity class
   * @param methodName the controller interface method name
   * @param args the method invocation arguments
   * @return the query execution result
   * @throws ProxyInvocationException if the method expression is unsupported
   */
  @SuppressWarnings(CommonConstant.SUPPRESS_UNCHECKED)
  public <E, R, A> R executeDerivedControllerQuery(
      final Class<E> entityClass,
      final String methodName,
      final A args) {
    final List<String> argValues = normalizeDerivedArguments(args);
    if (methodName.startsWith(EnterpriseOperationConstant.PREFIX_FIND_ALL_BY)) {
      final DynamicQueryRequestDto queryDto = buildDerivedQueryDto(
          entityClass,
          methodName.substring(EnterpriseOperationConstant.PREFIX_FIND_ALL_BY.length()),
          argValues
      );
      return (R) jpaExecutionHelper.fetchMatchingRecords(entityClass, queryDto, true);
    }
    if (methodName.startsWith(EnterpriseOperationConstant.PREFIX_FIND_BY)) {
      return (R) executeSingleDerivedFindBy(entityClass, methodName, argValues);
    }
    if (methodName.startsWith(EnterpriseOperationConstant.PREFIX_COUNT_BY)) {
      final DynamicQueryRequestDto queryDto = buildDerivedQueryDto(
          entityClass,
          methodName.substring(EnterpriseOperationConstant.PREFIX_COUNT_BY.length()),
          argValues
      );
      return (R) Long.valueOf(jpaExecutionHelper.executeCountQuery(entityClass, queryDto));
    }
    if (methodName.startsWith(EnterpriseOperationConstant.PREFIX_EXISTS_BY)) {
      final DynamicQueryRequestDto queryDto = buildDerivedQueryDto(
          entityClass,
          methodName.substring(EnterpriseOperationConstant.PREFIX_EXISTS_BY.length()),
          argValues
      );
      final boolean exists =
          jpaExecutionHelper.executeCountQuery(entityClass, queryDto) > CommonConstant.ZERO;
      return (R) Boolean.valueOf(exists);
    }
    throw new ProxyInvocationException(methodName, methodName);
  }

  /**
   * Executes a single-result derived query returning one matching entity.
   *
   * @param <E> the entity type
   * @param entityClass the entity class
   * @param methodName the method name
   * @param argValues the normalized list of argument strings
   * @return the first matching entity
   * @throws ResourceNotFoundException if no entity matches the criteria
   */
  public <E> E executeSingleDerivedFindBy(
      final Class<E> entityClass,
      final String methodName,
      final List<String> argValues) {
    final DynamicQueryRequestDto queryDto = buildDerivedQueryDto(
        entityClass,
        methodName.substring(EnterpriseOperationConstant.PREFIX_FIND_BY.length()),
        argValues
    );
    final List<E> matches = jpaExecutionHelper.fetchMatchingRecords(entityClass, queryDto, true);
    if (matches.isEmpty()) {
      throw new ResourceNotFoundException(entityClass.getSimpleName(), methodName);
    }
    return matches.get(CommonConstant.ZERO);
  }

  /**
   * Normalizes method arguments (scalar or array) into a list of strings.
   *
   * @param <A> the argument parameter type
   * @param args the argument object or array
   * @return the normalized list of argument strings
   */
  public <A> List<String> normalizeDerivedArguments(final A args) {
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
   * Parses the method name expression into a {@link DynamicQueryRequestDto}.
   *
   * @param <A> the argument container type
   * @param entityClass the entity class
   * @param expression the method name token following the prefix
   * @param argValues the list or array of invocation arguments
   * @return the configured {@link DynamicQueryRequestDto}
   * @throws ProxyInvocationException if the expression is empty
   */
  public <A> DynamicQueryRequestDto buildDerivedQueryDto(
      final Class<?> entityClass,
      final String expression,
      final A argValues) {
    if (expression.isEmpty()) {
      throw new ProxyInvocationException(expression, expression);
    }
    final List<String> normalizedArgs = extractNormalizedList(argValues);
    String filterPart = expression;
    String sortField = CommonConstant.FIELD_ID;
    String sortDir = CommonConstant.SORT_ASC;
    final int orderByIdx = expression.indexOf(EnterpriseOperationConstant.DERIVED_ORDER_BY_TOKEN);
    if (orderByIdx > CommonConstant.ZERO) {
      filterPart = expression.substring(CommonConstant.ZERO, orderByIdx);
      final String orderClause = expression.substring(
          orderByIdx + EnterpriseOperationConstant.DERIVED_ORDER_BY_TOKEN.length()
      );
      sortDir = resolveDerivedSortDirection(orderClause);
      sortField = resolveDerivedSortField(entityClass, orderClause);
    }
    final String[] tokens = filterPart.split(EnterpriseOperationConstant.DERIVED_AND_TOKEN);
    final List<FilterCriteriaDto> filters = new ArrayList<>();
    for (int i = CommonConstant.ZERO; i < tokens.length; i++) {
      filters.add(
          parseSingleDerivedToken(entityClass, tokens[i], extractArgAt(normalizedArgs, i))
      );
    }
    return DynamicQueryRequestDto.builder()
        .filters(filters)
        .sortField(sortField)
        .sortDirection(sortDir)
        .build();
  }

  /**
   * Converts the argument parameter into a list of strings.
   *
   * @param <A> the argument parameter type
   * @param argValues the argument object, list, or array
   * @return the list of string values
   */
  public <A> List<String> extractNormalizedList(final A argValues) {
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
   * Parses an individual token (e.g., {@code SalaryGreaterThanEqual}, {@code DepartmentCode}) into a {@link FilterCriteriaDto}.
   *
   * @param entityClass the entity class
   * @param token the method expression branch token
   * @param rawVal the argument value string
   * @return the parsed {@link FilterCriteriaDto}
   */
  public FilterCriteriaDto parseSingleDerivedToken(
      final Class<?> entityClass,
      final String token,
      final String rawVal) {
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
   * Detects the filter operator code from the method expression suffix.
   *
   * @param token the method branch token
   * @return the operator code matching {@link FilterOperatorConstant}
   */
  public String detectOperatorFromToken(final String token) {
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
   * @param token the method branch token
   * @return the operator code
   */
  public String detectStringOrCollectionOperator(final String token) {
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
   * Strips the operator suffix from a method token to extract the raw field name.
   *
   * @param token the method branch token
   * @return the stripped PascalCase field name
   */
  public String stripOperatorSuffix(final String token) {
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
   * Resolves a PascalCase field token into a direct attribute or nested dot-separated relationship path.
   *
   * @param entityClass the root entity class
   * @param pascalField the PascalCase field name
   * @return the resolved field or association path
   */
  public String resolveFieldOrRelationPath(final Class<?> entityClass, final String pascalField) {
    final String camelCase = decapitalize(pascalField);
    if (Objects.nonNull(PureJavaBeanAccessorHelper.findField(entityClass, camelCase))) {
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
   * Checks whether the camelCase string starts with an entity relationship name followed by nested attributes.
   *
   * @param camelCase the candidate camelCase field path
   * @param relationName the relationship field name on the entity
   * @return the dot-separated path if matched, or {@code null}
   */
  public String matchRelationPrefix(final String camelCase, final String relationName) {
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
   * Resolves the sort direction from the {@code OrderBy} clause.
   *
   * @param orderClause the clause following OrderBy
   * @return {@code asc} or {@code desc}
   */
  public String resolveDerivedSortDirection(final String orderClause) {
    if (orderClause.endsWith(EnterpriseOperationConstant.DERIVED_DESC_SUFFIX)) {
      return CommonConstant.SORT_DESC;
    }
    return CommonConstant.SORT_ASC;
  }

  /**
   * Resolves the sort field path from the {@code OrderBy} clause.
   *
   * @param entityClass the entity class
   * @param orderClause the clause following OrderBy
   * @return the resolved sort field name
   */
  public String resolveDerivedSortField(final Class<?> entityClass, final String orderClause) {
    if (orderClause.endsWith(EnterpriseOperationConstant.DERIVED_DESC_SUFFIX)) {
      final String rawField = orderClause.substring(
          CommonConstant.ZERO,
          orderClause.length() - EnterpriseOperationConstant.DERIVED_DESC_SUFFIX.length()
      );
      return resolveFieldOrRelationPath(entityClass, rawField);
    }
    if (orderClause.endsWith(EnterpriseOperationConstant.DERIVED_ASC_SUFFIX)) {
      final String rawField = orderClause.substring(
          CommonConstant.ZERO,
          orderClause.length() - EnterpriseOperationConstant.DERIVED_ASC_SUFFIX.length()
      );
      return resolveFieldOrRelationPath(entityClass, rawField);
    }
    return resolveFieldOrRelationPath(entityClass, orderClause);
  }

  /**
   * Retrieves an element from the argument list safely by index.
   *
   * @param argValues the list of argument strings
   * @param index the target index
   * @return the argument value at the specified index, or {@code null} if out of bounds
   */
  public String extractArgAt(final List<String> argValues, final int index) {
    if (index < argValues.size()) {
      return argValues.get(index);
    }
    return null;
  }

  /**
   * Converts the first character of the string to lowercase.
   *
   * @param input the input string
   * @return the camelCase string
   */
  public String decapitalize(final String input) {
    if (input.isEmpty()) {
      return input;
    }
    return input.substring(CommonConstant.ZERO, CommonConstant.ONE).toLowerCase(Locale.ROOT)
        + input.substring(CommonConstant.ONE);
  }
}
