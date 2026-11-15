package io.github.natswarchuan.core.helper;

import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.common.constant.EnterpriseOperationConstant;
import io.github.natswarchuan.common.dto.DynamicQueryRequestDto;
import io.github.natswarchuan.common.dto.FilterCriteriaDto;
import io.github.natswarchuan.common.util.DerivedQueryTokenParserUtil;
import io.github.natswarchuan.core.annotation.AutoComponent;
import io.github.natswarchuan.exception.ProxyInvocationException;
import io.github.natswarchuan.exception.ResourceNotFoundException;
import java.util.ArrayList;
import java.util.List;
import lombok.RequiredArgsConstructor;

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
    return DerivedQueryTokenParserUtil.normalizeDerivedArguments(args);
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
    final List<String> normalizedArgs =
        DerivedQueryTokenParserUtil.extractNormalizedList(argValues);
    String filterPart = expression;
    String sortField = CommonConstant.FIELD_ID;
    String sortDir = CommonConstant.SORT_ASC;
    final int orderByIdx =
        expression.indexOf(EnterpriseOperationConstant.DERIVED_ORDER_BY_TOKEN);
    if (orderByIdx > CommonConstant.ZERO) {
      filterPart = expression.substring(CommonConstant.ZERO, orderByIdx);
      final String orderClause =
          expression.substring(
              orderByIdx + EnterpriseOperationConstant.DERIVED_ORDER_BY_TOKEN.length());
      sortDir = DerivedQueryTokenParserUtil.resolveDerivedSortDirection(orderClause);
      sortField = DerivedQueryTokenParserUtil.resolveDerivedSortField(entityClass, orderClause);
    }
    final String[] tokens = filterPart.split(EnterpriseOperationConstant.DERIVED_AND_TOKEN);
    final List<FilterCriteriaDto> filters = new ArrayList<>();
    for (int i = CommonConstant.ZERO; i < tokens.length; i++) {
      filters.add(
          DerivedQueryTokenParserUtil.parseSingleDerivedToken(
              entityClass, tokens[i], DerivedQueryTokenParserUtil.extractArgAt(normalizedArgs, i)));
    }
    return DynamicQueryRequestDto.builder()
        .filters(filters)
        .sortField(sortField)
        .sortDirection(sortDir)
        .build();
  }
}
