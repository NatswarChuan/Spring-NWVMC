package io.github.natswarchuan.common.util;

import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.common.constant.EnterpriseOperationConstant;
import io.github.natswarchuan.common.constant.FilterOperatorConstant;
import io.github.natswarchuan.common.constant.LogConstant;
import io.github.natswarchuan.common.constant.RoleConstant;
import io.github.natswarchuan.common.dto.CriteriaOpContextDto;
import io.github.natswarchuan.common.dto.DynamicQueryRequestDto;
import io.github.natswarchuan.common.dto.FilterCriteriaDto;
import io.github.natswarchuan.common.entity.BaseAuditEntity;
import io.github.natswarchuan.core.annotation.EntitySecurity;
import io.github.natswarchuan.core.bridge.SecurityRuntimeBridge;
import io.github.natswarchuan.exception.InvalidParameterException;
import jakarta.persistence.criteria.CriteriaBuilder;
import jakarta.persistence.criteria.Path;
import jakarta.persistence.criteria.Predicate;
import jakarta.persistence.criteria.Root;
import java.util.Collection;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.UUID;
import lombok.extern.slf4j.Slf4j;

/**
 * Pure stateless utility building JPA Criteria API predicates for active soft-delete checks,
 * keyset cursor pagination, null-check filters, and case-insensitive string pattern matching.
 *
 * @author NatswarChuan
 * @version 0.0.1
 * @since 2026-11-15
 */
@Slf4j
public final class CriteriaPredicateOperatorUtil {

  private CriteriaPredicateOperatorUtil() {
    throw new UnsupportedOperationException(CommonConstant.MSG_UTILITY_CLASS);
  }

  /**
   * Determines whether an automatic active-only filter ({@code deleted = false}) should apply,
   * restricting {@code ?deleted=...} overrides on {@link EntitySecurity} entities to administrators.
   *
   * @param root query root
   * @param queryRequest dynamic query request
   * @return {@code true} when {@code deleted = false} must be enforced
   */
  public static boolean shouldFilterActiveOnly(
      final Root<?> root, final DynamicQueryRequestDto queryRequest) {
    if (!BaseAuditEntity.class.isAssignableFrom(root.getJavaType())) {
      return false;
    }
    if (!hasExplicitDeletedFilter(queryRequest)) {
      return true;
    }
    if (!root.getJavaType().isAnnotationPresent(EntitySecurity.class)) {
      return false;
    }
    return !isCallerAdminForSoftDeleteOverride();
  }

  /**
   * Checks whether caller supplied an explicit filter targeting the {@code deleted} attribute.
   *
   * @param queryRequest dynamic query request
   * @return {@code true} when {@code deleted} filter is present
   */
  public static boolean hasExplicitDeletedFilter(final DynamicQueryRequestDto queryRequest) {
    for (final FilterCriteriaDto filter : queryRequest.getFilters()) {
      if (Objects.equals(filter.getFieldPath(), CommonConstant.FIELD_DELETED)) {
        return true;
      }
    }
    return false;
  }

  /**
   * Checks whether current security authorities include {@code ROLE_ADMIN} or {@code
   * ROLE_SUPER_ADMIN}, permitting audited inspection of soft-deleted records.
   *
   * @return {@code true} if caller holds administrative authority
   */
  public static boolean isCallerAdminForSoftDeleteOverride() {
    final Collection<String> authorities = SecurityRuntimeBridge.getCurrentAuthorities();
    if (Objects.isNull(authorities)) {
      return false;
    }
    if (authorities.contains(RoleConstant.ROLE_ADMIN)) {
      return true;
    }
    return authorities.contains(RoleConstant.ROLE_SUPER_ADMIN);
  }

  /**
   * Checks whether the dynamic query request contains a non-blank global search keyword.
   *
   * @param queryRequest dynamic query request
   * @return {@code true} if a non-blank search keyword is present
   */
  public static boolean hasSearchKeyword(final DynamicQueryRequestDto queryRequest) {
    if (Objects.isNull(queryRequest.getSearchKeyword())) {
      return false;
    }
    return !queryRequest.getSearchKeyword().trim().isEmpty();
  }

  /**
   * Checks whether the dynamic query request specifies a non-blank keyset pagination cursor.
   *
   * @param queryRequest dynamic query request
   * @return {@code true} if {@code afterCursorId} is present and non-blank
   */
  public static boolean hasAfterCursor(final DynamicQueryRequestDto queryRequest) {
    if (Objects.isNull(queryRequest.getAfterCursorId())) {
      return false;
    }
    return !queryRequest.getAfterCursorId().trim().isEmpty();
  }

  /**
   * Constructs an O(1) keyset pagination predicate using ascending cursor order.
   *
   * @param <E> entity type
   * @param cb {@link CriteriaBuilder} instance
   * @param root entity query root
   * @param afterCursorId UUIDv7 cursor identifier from the previous page
   * @return {@link Predicate} comparing the UUIDv7 primary key
   * @throws InvalidParameterException if cursor identifier is not a valid UUID
   */
  public static <E> Predicate buildKeysetCursorPredicate(
      final CriteriaBuilder cb, final Root<E> root, final String afterCursorId) {
    return buildKeysetCursorPredicate(
        CriteriaOpContextDto.builder()
            .criteriaBuilder(cb)
            .root(root)
            .afterCursorId(afterCursorId)
            .sortDirection(CommonConstant.SORT_ASC)
            .build());
  }

  /**
   * Constructs an O(1) keyset pagination predicate honoring requested sort direction ({@code ASC}
   * -> {@code id > cursor}, {@code DESC} -> {@code id < cursor}).
   *
   * @param ctx criteria keyset context carrying builder, root, cursor ID, and direction
   * @return {@link Predicate} comparing the UUIDv7 primary key
   * @throws InvalidParameterException if cursor identifier is not a valid UUID
   */
  public static Predicate buildKeysetCursorPredicate(final CriteriaOpContextDto ctx) {
    try {
      final UUID cursorUuid = UUID.fromString(ctx.getAfterCursorId().trim());
      final Path<UUID> idPath = ctx.getRoot().get(CommonConstant.FIELD_ID);
      if (CommonConstant.SORT_DESC.equalsIgnoreCase(ctx.getSortDirection())) {
        return ctx.getCriteriaBuilder().lessThan(idPath, cursorUuid);
      }
      return ctx.getCriteriaBuilder().greaterThan(idPath, cursorUuid);
    } catch (final IllegalArgumentException ex) {
      log.warn(LogConstant.LOG_VALIDATION_ERROR, ex.getMessage(), ex);
      throw new InvalidParameterException(CommonConstant.FIELD_ID, ex.getMessage());
    }
  }

  /**
   * Builds a lowercase SQL LIKE wildcard pattern from the search keyword.
   *
   * @param queryRequest dynamic query request
   * @return formatted wildcard search pattern
   */
  public static String buildSearchLikePattern(final DynamicQueryRequestDto queryRequest) {
    final String escaped =
        CriteriaExtendedTypeUtil.escapeSqlLikeWildcards(
            queryRequest.getSearchKeyword().trim().toLowerCase(Locale.ROOT));
    return CommonConstant.SQL_LIKE_WILDCARD + escaped + CommonConstant.SQL_LIKE_WILDCARD;
  }

  /**
   * Combines OR predicates into a single disjunction, returning disjunction (match none) when empty.
   *
   * @param cb {@link CriteriaBuilder} instance
   * @param orPredicates collected OR predicate list
   * @return combined {@link Predicate}
   */
  public static Predicate combineOrPredicates(
      final CriteriaBuilder cb, final List<Predicate> orPredicates) {
    if (orPredicates.isEmpty()) {
      return cb.disjunction();
    }
    return cb.or(orPredicates.toArray(new Predicate[CommonConstant.ZERO]));
  }

  /**
   * Builds either an {@code IS NULL} or {@code IS NOT NULL} predicate based on raw boolean text.
   *
   * @param cb {@link CriteriaBuilder} instance
   * @param path attribute path
   * @param rawBoolean raw boolean string ({@code "true"} for {@code IS NULL})
   * @return resulting null-check {@link Predicate}
   */
  public static Predicate buildNullCheckPredicate(
      final CriteriaBuilder cb, final Path<?> path, final String rawBoolean) {
    if (Boolean.parseBoolean(rawBoolean)) {
      return cb.isNull(path);
    }
    return cb.isNotNull(path);
  }

  /**
   * Validates that exactly two boundary values exist for a BETWEEN filter.
   *
   * @param vals parsed comparable range bounds
   * @param filter filter specification
   * @throws InvalidParameterException if range bounds count does not equal two
   */
  @SuppressWarnings(CommonConstant.SUPPRESS_RAWTYPES)
  public static void assertTwoRangeBounds(
      final List<Comparable> vals, final FilterCriteriaDto filter) {
    if (vals.size() != CommonConstant.TWO) {
      throw new InvalidParameterException(filter.getFieldPath(), filter.getRawValue());
    }
  }

  /**
   * Checks whether the operator denotes a string pattern match condition.
   *
   * @param operator filter operator name
   * @return {@code true} if operator is like, startsWith, or endsWith
   */
  public static boolean isStringPatternOperator(final String operator) {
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
   * @param cb {@link CriteriaBuilder} instance
   * @param path string attribute path
   * @param filter filter criteria specification
   * @return SQL LIKE {@link Predicate}
   */
  public static Predicate buildStringPatternPredicate(
      final CriteriaBuilder cb, final Path<String> path, final FilterCriteriaDto filter) {
    final String lowerVal =
        CriteriaExtendedTypeUtil.escapeSqlLikeWildcards(
            filter.getRawValue().toLowerCase(Locale.ROOT));
    final String operator = filter.getOperator();
    if (Objects.equals(operator, FilterOperatorConstant.OP_STARTS_WITH)) {
      return cb.like(
          cb.lower(path.as(String.class)),
          lowerVal + CommonConstant.SQL_LIKE_WILDCARD,
          EnterpriseOperationConstant.SQL_LIKE_ESCAPE_CHAR);
    }
    if (Objects.equals(operator, FilterOperatorConstant.OP_ENDS_WITH)) {
      return cb.like(
          cb.lower(path.as(String.class)),
          CommonConstant.SQL_LIKE_WILDCARD + lowerVal,
          EnterpriseOperationConstant.SQL_LIKE_ESCAPE_CHAR);
    }
    return cb.like(
        cb.lower(path.as(String.class)),
        CommonConstant.SQL_LIKE_WILDCARD + lowerVal + CommonConstant.SQL_LIKE_WILDCARD,
        EnterpriseOperationConstant.SQL_LIKE_ESCAPE_CHAR);
  }
}

