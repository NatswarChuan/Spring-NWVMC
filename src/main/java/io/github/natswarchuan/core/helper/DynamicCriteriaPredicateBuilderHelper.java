package io.github.natswarchuan.core.helper;

import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.common.constant.FilterOperatorConstant;
import io.github.natswarchuan.common.constant.LogConstant;
import io.github.natswarchuan.common.entity.BaseAuditEntity;
import io.github.natswarchuan.common.dto.DynamicQueryRequestDto;
import io.github.natswarchuan.common.dto.EntityMetadataDto;
import io.github.natswarchuan.common.dto.FilterCriteriaDto;
import io.github.natswarchuan.exception.custom.InvalidParameterException;
import jakarta.persistence.criteria.CriteriaBuilder;
import jakarta.persistence.criteria.Order;
import jakarta.persistence.criteria.Path;
import jakarta.persistence.criteria.Predicate;
import jakarta.persistence.criteria.Root;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import io.github.natswarchuan.core.annotation.AutoComponent;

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
    if (shouldFilterActiveOnly(root, queryRequest)) {
      predicates.add(cb.isFalse(root.get(CommonConstant.FIELD_DELETED)));
    }
    for (final FilterCriteriaDto filter : queryRequest.getFilters()) {
      predicates.add(buildSingleFilterPredicate(cb, root, filter));
    }
    if (hasSearchKeyword(queryRequest)) {
      predicates.add(buildGlobalSearchPredicate(cb, root, queryRequest));
    }
    if (hasAfterCursor(queryRequest)) {
      predicates.add(buildKeysetCursorPredicate(cb, root, queryRequest.getAfterCursorId()));
    }
    log.debug(
        LogConstant.FINISH_METHOD_WITH_RESULT,
        LogConstant.OP_BUILD_ALL_PREDICATES,
        predicates.size()
    );
    return predicates;
  }

  /**
   * Determines whether an automatic active-only filter ({@code deleted = false}) should be applied.
   *
   * @param root the query root
   * @param queryRequest the dynamic query request
   * @return {@code true} if the entity supports soft deletion and no explicit deleted filter was provided
   */
  public boolean shouldFilterActiveOnly(
      final Root<?> root,
      final DynamicQueryRequestDto queryRequest) {
    if (!BaseAuditEntity.class.isAssignableFrom(root.getJavaType())) {
      return false;
    }
    for (final FilterCriteriaDto filter : queryRequest.getFilters()) {
      if (Objects.equals(filter.getFieldPath(), CommonConstant.FIELD_DELETED)) {
        return false;
      }
    }
    return true;
  }

  /**
   * Checks whether the dynamic query request contains a full-text search keyword.
   *
   * @param queryRequest the dynamic query request
   * @return {@code true} if a non-blank search keyword is present
   */
  public boolean hasSearchKeyword(final DynamicQueryRequestDto queryRequest) {
    if (Objects.isNull(queryRequest.getSearchKeyword())) {
      return false;
    }
    return !queryRequest.getSearchKeyword().trim().isEmpty();
  }

  /**
   * Checks whether the dynamic query request contains a keyset pagination cursor.
   *
   * @param queryRequest the dynamic query request
   * @return {@code true} if {@code afterCursorId} is present and non-blank
   */
  public boolean hasAfterCursor(final DynamicQueryRequestDto queryRequest) {
    if (Objects.isNull(queryRequest.getAfterCursorId())) {
      return false;
    }
    return !queryRequest.getAfterCursorId().trim().isEmpty();
  }

  /**
   * Constructs an O(1) keyset pagination predicate {@code WHERE id > :afterCursorId}.
   *
   * @param <E> the entity type
   * @param cb the {@link CriteriaBuilder} instance
   * @param root the entity root
   * @param afterCursorId the UUIDv7 cursor identifier of the last record on the previous page
   * @return the {@link Predicate} comparing the UUIDv7 primary key
   * @throws InvalidParameterException if the cursor identifier is not a valid UUID
   */
  public <E> Predicate buildKeysetCursorPredicate(
      final CriteriaBuilder cb,
      final Root<E> root,
      final String afterCursorId) {
    try {
      final UUID cursorUuid = UUID.fromString(afterCursorId.trim());
      final Path<UUID> idPath = root.get(CommonConstant.FIELD_ID);
      return cb.greaterThan(idPath, cursorUuid);
    } catch (final IllegalArgumentException ex) {
      log.warn(LogConstant.LOG_VALIDATION_ERROR, ex.getMessage());
      throw new InvalidParameterException(CommonConstant.FIELD_ID, ex.getMessage());
    }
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
    final String pattern = CommonConstant.SQL_LIKE_WILDCARD
        + queryRequest.getSearchKeyword().trim().toLowerCase(Locale.ROOT)
        + CommonConstant.SQL_LIKE_WILDCARD;
    final List<String> targetFields = resolveSearchTargetFields(root, queryRequest);
    final List<Predicate> orPredicates = new ArrayList<>();
    for (final String fieldPath : targetFields) {
      final Path<String> path = resolveAttributePath(root, fieldPath);
      if (Objects.equals(path.getJavaType(), String.class)) {
        orPredicates.add(cb.like(cb.lower(path), pattern));
      }
    }
    if (orPredicates.isEmpty()) {
      return cb.conjunction();
    }
    return cb.or(orPredicates.toArray(new Predicate[CommonConstant.ZERO]));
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
      if (Boolean.parseBoolean(filter.getRawValue())) {
        return cb.isNull(path);
      }
      return cb.isNotNull(path);
    }
    if (Objects.equals(op, FilterOperatorConstant.OP_IN)) {
      return path.in(
          valueConverterHelper.convertCsvToComparableList(
              filter.getFieldPath(),
              filter.getRawValue(),
              path.getJavaType()
          )
      );
    }
    if (Objects.equals(op, FilterOperatorConstant.OP_NOT_IN)) {
      return cb.not(
          path.in(
              valueConverterHelper.convertCsvToComparableList(
                  filter.getFieldPath(),
                  filter.getRawValue(),
                  path.getJavaType()
              )
          )
      );
    }
    return dispatchRangeOrComparison(cb, path, filter);
  }

  /**
   * Dispatches range, string pattern, or scalar comparison operators.
   *
   * @param cb the {@link CriteriaBuilder} instance
   * @param path the criteria attribute path
   * @param filter the filter criteria specification
   * @return the generated {@link Predicate}
   * @throws InvalidParameterException if range bounds are malformed
   */
  @SuppressWarnings({CommonConstant.SUPPRESS_UNCHECKED, CommonConstant.SUPPRESS_RAWTYPES})
  public Predicate dispatchRangeOrComparison(
      final CriteriaBuilder cb,
      final Path path,
      final FilterCriteriaDto filter) {
    final String op = filter.getOperator();
    if (Objects.equals(op, FilterOperatorConstant.OP_BETWEEN)) {
      final List<Comparable> vals = valueConverterHelper.convertCsvToComparableList(
          filter.getFieldPath(),
          filter.getRawValue(),
          path.getJavaType()
      );
      if (vals.size() != CommonConstant.TWO) {
        throw new InvalidParameterException(filter.getFieldPath(), filter.getRawValue());
      }
      return cb.between(path, vals.get(CommonConstant.ZERO), vals.get(CommonConstant.ONE));
    }
    if (isStringPatternOperator(op)) {
      return buildStringPatternPredicate(cb, path, filter);
    }
    return buildComparisonPredicate(cb, path, filter);
  }

  /**
   * Checks whether the operator denotes a string pattern match condition.
   *
   * @param operator the filter operator name
   * @return {@code true} if operator is like, startsWith, or endsWith
   */
  public boolean isStringPatternOperator(final String operator) {
    if (Objects.equals(operator, FilterOperatorConstant.OP_LIKE)) {
      return true;
    }
    if (Objects.equals(operator, FilterOperatorConstant.OP_STARTS_WITH)) {
      return true;
    }
    return Objects.equals(operator, FilterOperatorConstant.OP_ENDS_WITH);
  }

  /**
   * Constructs a case-insensitive string matching predicate.
   *
   * @param cb the {@link CriteriaBuilder} instance
   * @param path the string attribute path
   * @param filter the filter criteria specification
   * @return the LIKE {@link Predicate}
   */
  public Predicate buildStringPatternPredicate(
      final CriteriaBuilder cb,
      final Path<String> path,
      final FilterCriteriaDto filter) {
    final String lowerVal = filter.getRawValue().toLowerCase(Locale.ROOT);
    final String operator = filter.getOperator();
    if (Objects.equals(operator, FilterOperatorConstant.OP_STARTS_WITH)) {
      return cb.like(cb.lower(path.as(String.class)), lowerVal + CommonConstant.SQL_LIKE_WILDCARD);
    }
    if (Objects.equals(operator, FilterOperatorConstant.OP_ENDS_WITH)) {
      return cb.like(cb.lower(path.as(String.class)), CommonConstant.SQL_LIKE_WILDCARD + lowerVal);
    }
    return cb.like(
        cb.lower(path.as(String.class)),
        CommonConstant.SQL_LIKE_WILDCARD + lowerVal + CommonConstant.SQL_LIKE_WILDCARD
    );
  }

  /**
   * Constructs a comparison predicate for {@link Comparable} attributes.
   *
   * @param <Y> the comparable attribute type
   * @param cb the {@link CriteriaBuilder} instance
   * @param path the attribute path
   * @param filter the filter criteria specification
   * @return the comparison {@link Predicate}
   */
  public <Y extends Comparable<? super Y>> Predicate buildComparisonPredicate(
      final CriteriaBuilder cb,
      final Path<Y> path,
      final FilterCriteriaDto filter) {
    final Y value = valueConverterHelper.convertToComparable(
        filter.getFieldPath(),
        filter.getRawValue(),
        path.getJavaType()
    );
    final String operator = filter.getOperator();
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
