package io.github.natswarchuan.core.helper;

import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.common.constant.ErrorConstant;
import io.github.natswarchuan.common.constant.LogConstant;
import io.github.natswarchuan.common.constant.SecurityConstant;
import io.github.natswarchuan.common.dto.DynamicQueryRequestDto;
import io.github.natswarchuan.common.dto.EntityMetadataDto;
import io.github.natswarchuan.common.util.QueryFilterParameterUtil;
import io.github.natswarchuan.exception.InvalidParameterException;
import jakarta.persistence.criteria.CriteriaBuilder;
import jakarta.persistence.criteria.From;
import jakarta.persistence.criteria.Join;
import jakarta.persistence.criteria.JoinType;
import jakarta.persistence.criteria.Order;
import jakarta.persistence.criteria.Path;
import jakarta.persistence.criteria.Root;
import java.util.Objects;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import io.github.natswarchuan.core.annotation.AutoComponent;

/**
 * Helper that manages table {@link Join}s, eager loading ({@code LEFT JOIN FETCH}) to prevent N+1
 * queries, multi-level attribute path resolution and construction of {@link Order} sort clauses.
 *
 * @author NatswarChuan
 * @version 0.0.1
 * @since 2026-11-02
 */
@Slf4j
@AutoComponent
@RequiredArgsConstructor
public final class DynamicCriteriaJoinAndSortHelper {

  private final EntityMetadataIntrospectorHelper metadataIntrospectorHelper;

  /**
   * Automatically eager-loads ({@code LEFT JOIN FETCH}) all singular relations ({@code @ManyToOne},
   * {@code @OneToOne}) of the entity to eliminate N+1 queries entirely.
   *
   * @param <E> the entity type
   * @param root the Criteria query root
   * @param entityClass the entity class
   */
  public <E> void applyEagerJoinFetches(final Root<E> root, final Class<E> entityClass) {
    final EntityMetadataDto metadata = metadataIntrospectorHelper.extractEntityMetadata(entityClass);
    for (final String relationName : metadata.getSingularEagerRelations()) {
      root.fetch(relationName, JoinType.LEFT);
    }
  }

  /**
   * Builds the {@link Order} clause used for sorting (also supports sorting on attributes of
   * relations, e.g. {@code sort=category.name&dir=desc}).
   *
   * @param <E> the entity type
   * @param cb the Criteria builder
   * @param root the query root
   * @param queryRequest the query request
   * @return the {@link Order} object
   */
  public <E> Order buildSortOrder(
      final CriteriaBuilder cb,
      final Root<E> root,
      final DynamicQueryRequestDto queryRequest) {
    final Path<?> sortPath = resolveAttributePath(root, queryRequest.getSortField());
    if (CommonConstant.SORT_DESC.equalsIgnoreCase(queryRequest.getSortDirection())) {
      return cb.desc(sortPath);
    }
    return cb.asc(sortPath);
  }

  /**
   * Resolves a simple attribute path or a path that traverses multiple related tables
   * (e.g. {@code category.name} automatically creates a {@code LEFT JOIN} to the {@code category}
   * table).
   *
   * @param <X> the type of the target attribute
   * @param root the entity root
   * @param fieldPath the dot-separated attribute path
   * @return the {@link Path} pointing to the target column
   */
  @SuppressWarnings(CommonConstant.SUPPRESS_UNCHECKED)
  public <X> Path<X> resolveAttributePath(final Root<?> root, final String fieldPath) {
    validateSafeSortOrFilterPath(fieldPath);
    try {
      if (!fieldPath.contains(CommonConstant.DOT_SEPARATOR)) {
        return (Path<X>) root.get(fieldPath);
      }
      final String[] segments = fieldPath.split(CommonConstant.DOT_REGEX);
      if (segments.length > SecurityConstant.MAX_SORT_RELATION_DEPTH) {
        throw new InvalidParameterException(fieldPath, ErrorConstant.MSG_INVALID_PARAMETER);
      }
      From<?, ?> currentFrom = root;
      for (int i = CommonConstant.ZERO; i < segments.length - CommonConstant.ONE; i++) {
        currentFrom = getOrCreateJoin(currentFrom, segments[i]);
      }
      final String finalAttribute = segments[segments.length - CommonConstant.ONE];
      return (Path<X>) currentFrom.get(finalAttribute);
    } catch (final IllegalArgumentException ex) {
      log.warn(LogConstant.LOG_VALIDATION_ERROR, ex.getMessage());
      throw new InvalidParameterException(fieldPath, ErrorConstant.MSG_INVALID_PARAMETER);
    }
  }

  /**
   * Validates sort or filter attribute path syntax before building JPA criteria expressions.
   *
   * @param fieldPath candidate dot-separated entity attribute path
   */
  public void validateSafeSortOrFilterPath(final String fieldPath) {
    if (Objects.isNull(fieldPath)) {
      throw new InvalidParameterException(
          CommonConstant.FIELD_FIELD_PATH, ErrorConstant.MSG_INVALID_PARAMETER);
    }
    if (fieldPath.isBlank()) {
      throw new InvalidParameterException(
          CommonConstant.FIELD_FIELD_PATH, ErrorConstant.MSG_INVALID_PARAMETER);
    }
    QueryFilterParameterUtil.validateFieldPathSafety(fieldPath);
  }

  /**
   * Returns the {@link Join} already existing on the current {@link From}, or creates a new
   * {@link JoinType#LEFT} join if none exists, so it can be reused across WHERE and ORDER BY clauses.
   *
   * @param <Z> the Join source type
   * @param <X> the Join target type
   * @param currentFrom the current Join source
   * @param relationSegment the name of the relation attribute to join
   * @return the {@link Join} object
   */
  public <Z, X> Join<Z, X> getOrCreateJoin(
      final From<Z, ?> currentFrom,
      final String relationSegment) {
    final Join<Z, X> existingJoin = findExistingJoin(currentFrom, relationSegment);
    if (Objects.nonNull(existingJoin)) {
      return existingJoin;
    }
    return currentFrom.join(relationSegment, JoinType.LEFT);
  }

  /**
   * Looks up a {@link Join} already created on the {@link From} source by relation attribute name.
   *
   * @param <Z> the Join source type
   * @param <X> the Join target type
   * @param currentFrom the current Join source
   * @param relationSegment the name of the relation attribute
   * @return the {@link Join} if it already exists, otherwise {@code null}
   */
  @SuppressWarnings(CommonConstant.SUPPRESS_UNCHECKED)
  public <Z, X> Join<Z, X> findExistingJoin(
      final From<Z, ?> currentFrom,
      final String relationSegment) {
    if (Objects.isNull(currentFrom.getJoins())) {
      return null;
    }
    for (final Join<?, ?> existingJoin : currentFrom.getJoins()) {
      if (isMatchingJoinAttribute(existingJoin, relationSegment)) {
        return (Join<Z, X>) existingJoin;
      }
    }
    return null;
  }

  /**
   * Checks whether the {@link Join} matches the requested relation attribute name.
   *
   * @param existingJoin the Join being checked
   * @param relationSegment the name of the relation attribute
   * @return {@code true} if the attribute name matches
   */
  public boolean isMatchingJoinAttribute(
      final Join<?, ?> existingJoin,
      final String relationSegment) {
    if (Objects.isNull(existingJoin.getAttribute())) {
      return false;
    }
    return Objects.equals(existingJoin.getAttribute().getName(), relationSegment);
  }
}
