package io.github.natswarchuan.core.helper;

import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.common.constant.EnterpriseOperationConstant;
import io.github.natswarchuan.common.constant.FilterOperatorConstant;
import io.github.natswarchuan.common.constant.LogConstant;
import io.github.natswarchuan.common.dto.CriteriaComparisonContextDto;
import io.github.natswarchuan.common.dto.CriteriaOpContextDto;
import io.github.natswarchuan.common.dto.DynamicQueryRequestDto;
import io.github.natswarchuan.common.dto.EntityMetadataDto;
import io.github.natswarchuan.common.dto.FilterCriteriaDto;
import io.github.natswarchuan.common.util.CriteriaExtendedTypeUtil;
import io.github.natswarchuan.common.util.CriteriaPredicateOperatorUtil;
import io.github.natswarchuan.core.annotation.AutoComponent;
import jakarta.persistence.criteria.CriteriaBuilder;
import jakarta.persistence.criteria.Order;
import jakarta.persistence.criteria.Path;
import jakarta.persistence.criteria.Predicate;
import jakarta.persistence.criteria.Root;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

/**
 * Helper constructing dynamic JPA {@link Predicate} criteria based on entity structure and relationships.
 *
 * <p>Supports dot-navigation across multi-level associations (e.g. {@code category.name} or
 * {@code department.company.code}) and coordinates eager fetches, sorting, and keyset cursors.
 *
 * @author NatswarChuan
 */
@Slf4j
@AutoComponent
@RequiredArgsConstructor
public final class DynamicCriteriaPredicateBuilderHelper {

  private final CriteriaValueConverterHelper valueConverterHelper;
  private final EntityMetadataIntrospectorHelper metadataIntrospectorHelper;
  private final DynamicCriteriaJoinAndSortHelper joinAndSortHelper;

  /**
   * Applies eager fetching ({@code LEFT JOIN FETCH}) for singular associations.
   *
   * @param <E> the entity type
   * @param root the criteria query root
   * @param entityClass the entity class
   */
  public <E> void applyEagerJoinFetches(final Root<E> root, final Class<E> entityClass) {
    joinAndSortHelper.applyEagerJoinFetches(root, entityClass);
  }

  /**
   * Applies eager fetching ({@code LEFT JOIN FETCH}) respecting {@code ?expand=} and guardrail
   * configuration.
   *
   * @param <E> the entity type
   * @param root the criteria query root
   * @param entityClass the entity class
   * @param queryRequest dynamic query request specification
   */
  public <E> void applyEagerJoinFetches(
      final Root<E> root,
      final Class<E> entityClass,
      final DynamicQueryRequestDto queryRequest) {
    joinAndSortHelper.applyEagerJoinFetches(root, entityClass, queryRequest);
  }

  /**
   * Resolves configured unpaged fetch safety ceiling from framework properties.
   *
   * @return positive upper bound on unpaged {@code GET /all} queries
   */
  public int resolveMaxUnpagedFetchLimit() {
    return joinAndSortHelper.resolveMaxUnpagedFetchLimit();
  }

  /**
   * Constructs the criteria {@link Order} sorting clause.
   *
   * @param <E> the entity type
   * @param cb the {@link CriteriaBuilder} instance
   * @param root the query root
   * @param queryRequest the dynamic query request
   * @return the resolved {@link Order} clause
   */
  public <E> Order buildSortOrder(
      final CriteriaBuilder cb,
      final Root<E> root,
      final DynamicQueryRequestDto queryRequest) {
    return joinAndSortHelper.buildSortOrder(cb, root, queryRequest);
  }

  /**
   * Resolves a single or multi-level attribute path.
   *
   * @param <X> the target attribute type
   * @param root the entity root
   * @param fieldPath the dot-separated field path
   * @return the resolved {@link Path}
   */
  public <X> Path<X> resolveAttributePath(final Root<?> root, final String fieldPath) {
    return joinAndSortHelper.resolveAttributePath(root, fieldPath);
  }

  /**
   * Aggregates all query criteria (filters, global search, keyset cursor) into a list of predicates.
   *
   * @param <E> the entity type
   * @param cb the {@link CriteriaBuilder} instance
   * @param root the query root
   * @param queryRequest the dynamic query request DTO
   * @return the list of SQL WHERE {@link Predicate} conditions
   */
  public <E> List<Predicate> buildAllPredicates(
      final CriteriaBuilder cb,
      final Root<E> root,
      final DynamicQueryRequestDto queryRequest) {
    log.debug(
        LogConstant.START_METHOD_WITH_PARAM,
        LogConstant.OP_BUILD_ALL_PREDICATES,
        root.getJavaType().getSimpleName()
    );
    final List<Predicate> predicates = new ArrayList<>();
    if (CriteriaPredicateOperatorUtil.shouldFilterActiveOnly(root, queryRequest)) {
      predicates.add(cb.isFalse(root.get(CommonConstant.FIELD_DELETED)));
    }
    for (final FilterCriteriaDto filter : queryRequest.getFilters()) {
      predicates.add(buildSingleFilterPredicate(cb, root, filter));
    }
    if (CriteriaPredicateOperatorUtil.hasSearchKeyword(queryRequest)) {
      predicates.add(buildGlobalSearchPredicate(cb, root, queryRequest));
    }
    if (CriteriaPredicateOperatorUtil.hasAfterCursor(queryRequest)) {
      assertKeysetSortIsId(queryRequest.getSortField());
      predicates.add(CriteriaPredicateOperatorUtil.buildKeysetCursorPredicate(CriteriaOpContextDto.builder().criteriaBuilder(cb).root(root).afterCursorId(queryRequest.getAfterCursorId()).sortDirection(queryRequest.getSortDirection()).build()));
    }
    log.debug(
        LogConstant.FINISH_METHOD_WITH_RESULT,
        LogConstant.OP_BUILD_ALL_PREDICATES,
        predicates.size());
    return predicates;
  }

  /** Rejects {@code afterCursorId} queries when {@code sort} is not the UUIDv7 {@code id} column. */
  public void assertKeysetSortIsId(final String sortField) {
    io.github.natswarchuan.core.util.CriteriaJoinedPaginationUtil.assertKeysetSortIsId(sortField);
  }

  /**
   * Constructs a global full-text search predicate across candidate string fields.
   *
   * @param <E> the entity type
   * @param cb the {@link CriteriaBuilder} instance
   * @param root the query root
   * @param queryRequest the dynamic query request
   * @return the {@link Predicate} disjunction of LIKE patterns
   */
  public <E> Predicate buildGlobalSearchPredicate(
      final CriteriaBuilder cb,
      final Root<E> root,
      final DynamicQueryRequestDto queryRequest) {
    final String pattern = CriteriaPredicateOperatorUtil.buildSearchLikePattern(queryRequest);
    final List<String> targetFields = resolveSearchTargetFields(root, queryRequest);
    final boolean explicitSearchFields = !queryRequest.getSearchFields().isEmpty();
    final List<Predicate> orPredicates = new ArrayList<>();
    for (final String fieldPath : targetFields) {
      if (shouldSkipUnreadableSearchField(root.getJavaType(), fieldPath, explicitSearchFields)) {
        continue;
      }
      final Path<String> path = resolveAttributePath(root, fieldPath);
      if (Objects.equals(path.getJavaType(), String.class)) {
        orPredicates.add(
            cb.like(cb.lower(path), pattern, EnterpriseOperationConstant.SQL_LIKE_ESCAPE_CHAR));
      }
    }
    return CriteriaPredicateOperatorUtil.combineOrPredicates(cb, orPredicates);
  }

  /** Skips implicit global search fields that fail caller field-security visibility checks. */
  public boolean shouldSkipUnreadableSearchField(
      final Class<?> entityClass, final String fieldPath, final boolean explicitSearchFields) {
    if (explicitSearchFields) {
      return false;
    }
    return !joinAndSortHelper.isFieldPathReadable(entityClass, fieldPath);
  }

  /**
   * Resolves the list of candidate entity field names for full-text search.
   *
   * @param <E> the entity type
   * @param root the entity root
   * @param queryRequest the dynamic query request
   * @return the list of field names to search
   */
  public <E> List<String> resolveSearchTargetFields(
      final Root<E> root,
      final DynamicQueryRequestDto queryRequest) {
    if (!queryRequest.getSearchFields().isEmpty()) {
      return queryRequest.getSearchFields();
    }
    final EntityMetadataDto metadata = metadataIntrospectorHelper.extractEntityMetadata(
        root.getJavaType()
    );
    return metadata.getBasicFields();
  }

  /**
   * Constructs a single {@link Predicate} from a {@link FilterCriteriaDto}.
   *
   * @param <E> the entity type
   * @param cb the {@link CriteriaBuilder} instance
   * @param root the query root
   * @param filter the filter criteria specification
   * @return the corresponding {@link Predicate}
   */
  @SuppressWarnings({CommonConstant.SUPPRESS_UNCHECKED, CommonConstant.SUPPRESS_RAWTYPES})
  public <E> Predicate buildSingleFilterPredicate(
      final CriteriaBuilder cb,
      final Root<E> root,
      final FilterCriteriaDto filter) {
    final Path path = resolveAttributePath(root, filter.getFieldPath());
    final String op = filter.getOperator();
    if (Objects.equals(op, FilterOperatorConstant.OP_NULL)) {
      return CriteriaPredicateOperatorUtil.buildNullCheckPredicate(cb, path, filter.getRawValue());
    }
    if (Objects.equals(op, FilterOperatorConstant.OP_IN)) {
      return buildInOrNotInPredicate(cb, path, filter);
    }
    if (Objects.equals(op, FilterOperatorConstant.OP_NOT_IN)) {
      return buildInOrNotInPredicate(cb, path, filter);
    }
    return dispatchRangeOrComparison(cb, path, filter);
  }

  /** Constructs an IN or NOT IN predicate from a comma-separated raw filter value. */
  @SuppressWarnings({CommonConstant.SUPPRESS_UNCHECKED, CommonConstant.SUPPRESS_RAWTYPES})
  public Predicate buildInOrNotInPredicate(final CriteriaBuilder cb, final Path path, final FilterCriteriaDto filter) {
    final List<Comparable> vals = valueConverterHelper.convertCsvToComparableList(filter.getFieldPath(), filter.getRawValue(), path.getJavaType());
    final boolean negated = Objects.equals(filter.getOperator(), FilterOperatorConstant.OP_NOT_IN);
    return CriteriaExtendedTypeUtil.buildMembershipPredicate(CriteriaOpContextDto.builder().criteriaBuilder(cb).path(path).values(vals).negated(negated).build());
  }

  /**
   * Dispatches range, string pattern, or scalar comparison operators.
   *
   * @param cb the {@link CriteriaBuilder} instance
   * @param path the criteria attribute path
   * @param filter the filter criteria specification
   * @return the generated {@link Predicate}
   */
  @SuppressWarnings({CommonConstant.SUPPRESS_UNCHECKED, CommonConstant.SUPPRESS_RAWTYPES})
  public Predicate dispatchRangeOrComparison(
      final CriteriaBuilder cb,
      final Path path,
      final FilterCriteriaDto filter) {
    final String op = filter.getOperator();
    if (Objects.equals(op, FilterOperatorConstant.OP_BETWEEN)) {
      return buildBetweenPredicate(cb, path, filter);
    }
    if (CriteriaPredicateOperatorUtil.isStringPatternOperator(op)) {
      return CriteriaPredicateOperatorUtil.buildStringPatternPredicate(cb, path, filter);
    }
    return buildComparisonPredicate(cb, path, filter);
  }

  /**
   * Constructs an inclusive range predicate from two comma-separated boundary values.
   *
   * @param cb the {@link CriteriaBuilder} instance
   * @param path the attribute path
   * @param filter the filter criteria specification
   * @return the BETWEEN {@link Predicate}
   */
  @SuppressWarnings({CommonConstant.SUPPRESS_UNCHECKED, CommonConstant.SUPPRESS_RAWTYPES})
  public Predicate buildBetweenPredicate(
      final CriteriaBuilder cb,
      final Path path,
      final FilterCriteriaDto filter) {
    final List<Comparable> vals =
        valueConverterHelper.convertCsvToComparableList(
            filter.getFieldPath(), filter.getRawValue(), path.getJavaType());
    CriteriaPredicateOperatorUtil.assertTwoRangeBounds(vals, filter);
    return cb.between(path, vals.get(CommonConstant.ZERO), vals.get(CommonConstant.ONE));
  }

  /** Constructs a comparison predicate for {@link Comparable} attributes. */
  public <Y extends Comparable<? super Y>> Predicate buildComparisonPredicate(
      final CriteriaBuilder cb,
      final Path<Y> path,
      final FilterCriteriaDto filter) {
    final Y value = valueConverterHelper.convertToComparable(
        filter.getFieldPath(), filter.getRawValue(), path.getJavaType());
    return CriteriaExtendedTypeUtil.buildComparisonPredicate(CriteriaComparisonContextDto.<Y>builder().criteriaBuilder(cb).path(path).operator(filter.getOperator()).value(value).build());
  }
}
