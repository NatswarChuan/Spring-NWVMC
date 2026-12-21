package io.github.natswarchuan.core.helper;

import io.github.natswarchuan.common.constant.ApiEndpointConstant;
import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.common.constant.ErrorConstant;
import io.github.natswarchuan.common.constant.LogConstant;
import io.github.natswarchuan.common.dto.DynamicQueryRequestDto;
import io.github.natswarchuan.common.dto.EntityMetadataDto;
import io.github.natswarchuan.common.util.QueryFilterParameterUtil;
import io.github.natswarchuan.config.properties.ControllerToApiProperties;
import io.github.natswarchuan.core.annotation.AutoComponent;
import io.github.natswarchuan.core.util.QueryGuardrailEnforcerUtil;
import io.github.natswarchuan.exception.InvalidParameterException;
import io.github.natswarchuan.module.security.helper.FieldSecurityMaskingHelper;
import io.github.natswarchuan.module.security.util.FieldSecurityQueryGuardUtil;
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
public final class DynamicCriteriaJoinAndSortHelper {

  private final EntityMetadataIntrospectorHelper metadataIntrospectorHelper;
  private final ControllerToApiProperties frameworkProperties;
  private final FieldSecurityMaskingHelper fieldSecurityMaskingHelper;

  /** Backward-compatible constructor for unit tests without field-level query guard. */
  public DynamicCriteriaJoinAndSortHelper(
      final EntityMetadataIntrospectorHelper metadataIntrospectorHelper,
      final ControllerToApiProperties frameworkProperties) {
    this(metadataIntrospectorHelper, frameworkProperties, null);
  }

  /** Primary DI constructor enforcing {@code @FieldSecurity} guards on filter and sort paths. */
  public DynamicCriteriaJoinAndSortHelper(
      final EntityMetadataIntrospectorHelper metadataIntrospectorHelper,
      final ControllerToApiProperties frameworkProperties,
      final FieldSecurityMaskingHelper fieldSecurityMaskingHelper) {
    this.metadataIntrospectorHelper = metadataIntrospectorHelper;
    this.frameworkProperties = frameworkProperties;
    this.fieldSecurityMaskingHelper = fieldSecurityMaskingHelper;
  }

  /**
   * Automatically eager-loads ({@code LEFT JOIN FETCH}) all singular relations ({@code @ManyToOne},
   * {@code @OneToOne}) of the entity to eliminate N+1 queries when global eager loading is active.
   *
   * @param <E> the entity type
   * @param root the Criteria query root
   * @param entityClass the entity class
   */
  public <E> void applyEagerJoinFetches(final Root<E> root, final Class<E> entityClass) {
    applyEagerJoinFetches(root, entityClass, null);
  }

  /**
   * Eager-loads requested relations from {@code ?expand=} or all singular associations when
   * configured via {@code app.framework.query-guardrails.eager-fetch-singular-relations}.
   *
   * @param <E> the entity type
   * @param root the Criteria query root
   * @param entityClass the entity class
   * @param queryRequest optional dynamic query specification carrying {@code expandRelations}
   */
  public <E> void applyEagerJoinFetches(
      final Root<E> root,
      final Class<E> entityClass,
      final DynamicQueryRequestDto queryRequest) {
    final EntityMetadataDto metadata = metadataIntrospectorHelper.extractEntityMetadata(entityClass);
    final java.util.List<String> requestedExpand = extractRequestedExpand(queryRequest);
    if (!requestedExpand.isEmpty()) {
      applySelectiveRelationFetches(root, metadata, requestedExpand);
      return;
    }
    if (!QueryGuardrailEnforcerUtil.isEagerFetchSingularRelationsEnabled(this.frameworkProperties)) {
      return;
    }
    for (final String relationName : metadata.getSingularEagerRelations()) {
      root.fetch(relationName, JoinType.LEFT);
    }
  }

  /**
   * Resolves explicit {@code ?expand=} relation list or empty list safely.
   *
   * @param queryRequest query DTO (nullable)
   * @return list of relation attribute names to expand
   */
  public java.util.List<String> extractRequestedExpand(final DynamicQueryRequestDto queryRequest) {
    if (Objects.isNull(queryRequest)) {
      return java.util.Collections.emptyList();
    }
    if (Objects.isNull(queryRequest.getExpandRelations())) {
      return java.util.Collections.emptyList();
    }
    return queryRequest.getExpandRelations();
  }

  /**
   * Performs {@code LEFT JOIN FETCH} strictly for validated entity singular relations listed in
   * {@code ?expand=}.
   *
   * @param <E> entity type
   * @param root criteria root
   * @param metadata introspected entity metadata
   * @param requestedExpand validated relation names from query parameter
   */
  public <E> void applySelectiveRelationFetches(
      final Root<E> root,
      final EntityMetadataDto metadata,
      final java.util.List<String> requestedExpand) {
    final java.util.List<String> knownRelations = metadata.getSingularEagerRelations();
    for (final String relationName : requestedExpand) {
      if (!knownRelations.contains(relationName)) {
        throw new InvalidParameterException(ApiEndpointConstant.PARAM_EXPAND, relationName);
      }
      root.fetch(relationName, JoinType.LEFT);
    }
  }

  /**
   * Resolves configured unpaged fetch safety ceiling from framework properties.
   *
   * @return positive max record count permitted for unpaged {@code GET /all} queries
   */
  public int resolveMaxUnpagedFetchLimit() {
    return QueryGuardrailEnforcerUtil.resolveMaxUnpagedFetchLimit(this.frameworkProperties);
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
   * Non-throwing check verifying whether a field path is readable by the current caller.
   *
   * @param rootClass root JPA entity class
   * @param fieldPath dot-separated field path
   * @return {@code true} when readable or when field masking helper is absent
   */
  public boolean isFieldPathReadable(final Class<?> rootClass, final String fieldPath) {
    return FieldSecurityQueryGuardUtil.isFieldPathReadable(
        this.fieldSecurityMaskingHelper, rootClass, fieldPath);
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
    QueryGuardrailEnforcerUtil.validateJoinDepth(fieldPath, this.frameworkProperties);
    FieldSecurityQueryGuardUtil.assertFieldPathReadable(
        this.fieldSecurityMaskingHelper, root.getJavaType(), fieldPath);
    try {
      if (!fieldPath.contains(CommonConstant.DOT_SEPARATOR)) {
        return (Path<X>) root.get(fieldPath);
      }
      final String[] segments = fieldPath.split(CommonConstant.DOT_REGEX);
      From<?, ?> currentFrom = root;
      for (int i = CommonConstant.ZERO; i < segments.length - CommonConstant.ONE; i++) {
        currentFrom = getOrCreateJoin(currentFrom, segments[i]);
      }
      final String finalAttribute = segments[segments.length - CommonConstant.ONE];
      return (Path<X>) currentFrom.get(finalAttribute);
    } catch (final IllegalArgumentException ex) {
      log.warn(LogConstant.LOG_VALIDATION_ERROR, ex.getMessage(), ex);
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
