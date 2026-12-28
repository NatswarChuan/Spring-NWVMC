package io.github.natswarchuan.core.util;

import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.common.constant.QueryGuardrailConstant;
import io.github.natswarchuan.common.dto.FilterCriteriaDto;
import io.github.natswarchuan.config.properties.ControllerToApiProperties;
import io.github.natswarchuan.config.properties.QueryGuardrailProperties;
import io.github.natswarchuan.exception.InvalidParameterException;
import java.util.List;
import java.util.Objects;

/**
 * Pure Java stateless utility enforcing configurable Query DoS guardrails across dynamic URL
 * parameter parsing, Criteria API relation join traversal, and in-memory sub-resource filters.
 *
 * @author NatswarChuan
 * @version 0.0.3
 * @since 2026-11-15
 */
public final class QueryGuardrailEnforcerUtil {

  private QueryGuardrailEnforcerUtil() {
    throw new UnsupportedOperationException(CommonConstant.MSG_UTILITY_CLASS);
  }

  /**
   * Resolves effective {@link QueryGuardrailProperties} with null-safe default fallback.
   *
   * @param properties parent framework configuration properties (may be null in unit tests)
   * @return resolved non-null {@link QueryGuardrailProperties} instance
   */
  public static QueryGuardrailProperties resolveGuardrails(
      final ControllerToApiProperties properties) {
    if (Objects.isNull(properties)) {
      return new QueryGuardrailProperties();
    }
    if (Objects.isNull(properties.getQueryGuardrails())) {
      return new QueryGuardrailProperties();
    }
    return properties.getQueryGuardrails();
  }

  /**
   * Resolves effective positive maximum page size enforced by query guardrails.
   *
   * @param properties parent framework configuration properties (may be null)
   * @return effective positive page size upper bound
   */
  public static int resolveMaxPageSize(final ControllerToApiProperties properties) {
    final QueryGuardrailProperties guardrails = resolveGuardrails(properties);
    final int configuredMax = guardrails.getMaxPageSize();
    if (configuredMax < QueryGuardrailConstant.MIN_GUARDRAIL_LIMIT) {
      return QueryGuardrailConstant.DEFAULT_MAX_PAGE_SIZE;
    }
    return configuredMax;
  }

  /**
   * Resolves effective positive ceiling for unpaged collection queries such as {@code GET /all}.
   *
   * @param properties parent framework configuration properties (nullable)
   * @return effective positive upper bound on unpaged records
   */
  public static int resolveMaxUnpagedFetchLimit(final ControllerToApiProperties properties) {
    final QueryGuardrailProperties guardrails = resolveGuardrails(properties);
    final int configuredLimit = guardrails.getMaxUnpagedFetchLimit();
    if (configuredLimit < QueryGuardrailConstant.MIN_GUARDRAIL_LIMIT) {
      return QueryGuardrailConstant.DEFAULT_MAX_UNPAGED_FETCH_LIMIT;
    }
    return configuredLimit;
  }

  /**
   * Checks whether default singular association eager loading is enabled.
   *
   * @param properties parent framework configuration properties (nullable)
   * @return {@code true} when singular {@code @ManyToOne} / {@code @OneToOne} joins are fetched
   */
  public static boolean isEagerFetchSingularRelationsEnabled(
      final ControllerToApiProperties properties) {
    if (Objects.isNull(properties)) {
      return true;
    }
    if (!properties.isEagerFetchSingularRelations()) {
      return false;
    }
    return resolveGuardrails(properties).isEagerFetchSingularRelations();
  }

  /**
   * Validates that total dynamic filter predicates do not exceed the configured guardrail ceiling.
   *
   * @param filterCount count of parsed dynamic filter predicates
   * @param properties parent framework configuration properties (may be null)
   * @throws InvalidParameterException when filter criteria count exceeds configured limit
   */
  public static void validateFilterCriteriaCount(
      final int filterCount, final ControllerToApiProperties properties) {
    final QueryGuardrailProperties guardrails = resolveGuardrails(properties);
    final int maxCriteria = resolvePositiveLimit(
        guardrails.getMaxFilterCriteria(), QueryGuardrailConstant.DEFAULT_MAX_FILTER_CRITERIA);
    if (filterCount > maxCriteria) {
      throw new InvalidParameterException(
          QueryGuardrailConstant.ERR_FILTER_COUNT_EXCEEDED,
          QueryGuardrailConstant.MSG_FILTER_COUNT_EXCEEDED);
    }
  }

  /**
   * Validates that a dot-separated relation path respects the maximum configured join depth.
   *
   * @param fieldPath requested field or relation path (e.g., {@code category.parent.name})
   * @param properties parent framework configuration properties (may be null)
   * @throws InvalidParameterException when traversal join hops exceed configured maximum depth
   */
  public static void validateJoinDepth(
      final String fieldPath, final ControllerToApiProperties properties) {
    if (Objects.isNull(fieldPath)) {
      return;
    }
    if (fieldPath.isBlank()) {
      return;
    }
    final QueryGuardrailProperties guardrails = resolveGuardrails(properties);
    final int maxDepth = resolvePositiveLimit(
        guardrails.getMaxJoinDepth(), QueryGuardrailConstant.DEFAULT_MAX_JOIN_DEPTH);
    final int joinHops = calculateJoinHops(fieldPath);
    if (joinHops > maxDepth) {
      throw new InvalidParameterException(
          fieldPath, QueryGuardrailConstant.MSG_JOIN_DEPTH_EXCEEDED);
    }
  }

  /**
   * Enforces join depth and allowlist membership on a single parsed filter criterion.
   *
   * @param criterion dynamic filter predicate containing target field path
   * @param properties parent framework configuration properties (may be null)
   * @throws InvalidParameterException when field path exceeds join depth or is outside allowlist
   */
  public static void validateFilterCriterion(
      final FilterCriteriaDto criterion, final ControllerToApiProperties properties) {
    if (Objects.isNull(criterion)) {
      return;
    }
    validateFilterFieldPath(criterion.getFieldPath(), properties);
  }

  /**
   * Enforces join depth and configured allowlist constraints on a filter field path.
   *
   * @param fieldPath requested filter attribute or nested relation path
   * @param properties parent framework configuration properties (may be null)
   * @throws InvalidParameterException when join depth is exceeded or field is disallowed
   */
  public static void validateFilterFieldPath(
      final String fieldPath, final ControllerToApiProperties properties) {
    if (Objects.isNull(fieldPath)) {
      return;
    }
    if (fieldPath.isBlank()) {
      return;
    }
    validateJoinDepth(fieldPath, properties);
    final QueryGuardrailProperties guardrails = resolveGuardrails(properties);
    if (!isFieldAllowed(fieldPath, guardrails.getAllowedFilterFields())) {
      throw new InvalidParameterException(
          fieldPath, QueryGuardrailConstant.MSG_FILTER_FIELD_NOT_ALLOWED);
    }
  }

  /**
   * Enforces join depth and configured allowlist constraints on a sort field path.
   *
   * @param sortField requested sort attribute or nested relation path
   * @param properties parent framework configuration properties (may be null)
   * @throws InvalidParameterException when join depth is exceeded or sort field is disallowed
   */
  public static void validateSortFieldPath(
      final String sortField, final ControllerToApiProperties properties) {
    if (Objects.isNull(sortField)) {
      return;
    }
    if (sortField.isBlank()) {
      return;
    }
    validateJoinDepth(sortField, properties);
    final QueryGuardrailProperties guardrails = resolveGuardrails(properties);
    if (!isFieldAllowed(sortField, guardrails.getAllowedSortFields())) {
      throw new InvalidParameterException(
          sortField, QueryGuardrailConstant.MSG_SORT_FIELD_NOT_ALLOWED);
    }
  }

  /**
   * Enforces count, depth, and allowlist rules across a list of filter predicates.
   *
   * @param criteriaList list of filter predicates evaluated against an entity or sub-resource
   * @param properties parent framework configuration properties (may be null)
   * @throws InvalidParameterException when any guardrail limit or allowlist rule is violated
   */
  public static void validateFilterList(
      final List<FilterCriteriaDto> criteriaList, final ControllerToApiProperties properties) {
    if (Objects.isNull(criteriaList)) {
      return;
    }
    validateFilterCriteriaCount(criteriaList.size(), properties);
    for (final FilterCriteriaDto criterion : criteriaList) {
      validateFilterCriterion(criterion, properties);
    }
  }

  /**
   * Evaluates whether a field path matches an optional guardrail allowlist.
   *
   * @param fieldPath requested field path
   * @param allowlist configured allowlist (empty list permits all pre-validated safe paths)
   * @return {@code true} when allowlist is absent, empty, contains wildcard, or explicitly lists the field
   */
  public static boolean isFieldAllowed(
      final String fieldPath, final List<String> allowlist) {
    if (Objects.isNull(allowlist)) {
      return true;
    }
    if (allowlist.isEmpty()) {
      return true;
    }
    if (allowlist.contains(QueryGuardrailConstant.WILD_CARD_ALLOWLIST)) {
      return true;
    }
    return allowlist.contains(fieldPath);
  }

  /**
   * Computes number of association join hops required to traverse a dot-separated field path.
   *
   * @param fieldPath dot-separated path (e.g., {@code customer.tier.code} yields 2 join hops)
   * @return non-negative number of join transitions
   */
  public static int calculateJoinHops(final String fieldPath) {
    final String[] segments = fieldPath.split(CommonConstant.DOT_REGEX);
    if (segments.length <= QueryGuardrailConstant.MIN_GUARDRAIL_LIMIT) {
      return 0;
    }
    return segments.length - QueryGuardrailConstant.MIN_GUARDRAIL_LIMIT;
  }

  /**
   * Returns a safe positive limit integer using fallback when configured value is below 1.
   *
   * @param configuredValue configured guardrail limit
   * @param defaultFallback fallback constant when configured limit is below 1
   * @return positive integer guardrail bound
   */
  public static int resolvePositiveLimit(final int configuredValue, final int defaultFallback) {
    if (configuredValue < QueryGuardrailConstant.MIN_GUARDRAIL_LIMIT) {
      return defaultFallback;
    }
    return configuredValue;
  }

  /**
   * Enforces filter count, join depth, filter/sort allowlists, and page-size bounds for a
   * {@link io.github.natswarchuan.common.dto.DynamicQueryRequestDto} (e.g., GraphQL queries).
   *
   * @param request query DTO to validate (nullable)
   * @param properties framework configuration properties (nullable)
   */
  public static void enforceQueryRequestGuardrails(
      final io.github.natswarchuan.common.dto.DynamicQueryRequestDto request,
      final ControllerToApiProperties properties) {
    if (Objects.isNull(request)) {
      return;
    }
    validateFilterList(request.getFilters(), properties);
    validateSortFieldPath(request.getSortField(), properties);
    final int maxSize = resolveMaxPageSize(properties);
    if (request.getSize() > maxSize) {
      throw new InvalidParameterException(
          io.github.natswarchuan.common.constant.ApiEndpointConstant.PARAM_SIZE,
          String.valueOf(request.getSize()));
    }
  }
}
