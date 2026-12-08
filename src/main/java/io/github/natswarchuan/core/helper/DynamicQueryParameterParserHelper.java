package io.github.natswarchuan.core.helper;

import io.github.natswarchuan.common.constant.ApiEndpointConstant;
import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.common.constant.LogConstant;
import io.github.natswarchuan.common.constant.QueryGuardrailConstant;
import io.github.natswarchuan.common.dto.DynamicQueryRequestDto;
import io.github.natswarchuan.common.dto.FilterCriteriaDto;
import io.github.natswarchuan.common.util.QueryFilterParameterUtil;
import io.github.natswarchuan.config.properties.ControllerToApiProperties;
import io.github.natswarchuan.core.annotation.AutoComponent;
import io.github.natswarchuan.core.util.QueryGuardrailEnforcerUtil;
import io.github.natswarchuan.exception.InvalidParameterException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

/**
 * Helper parsing raw URL query parameters into strongly-typed {@link DynamicQueryRequestDto} instances.
 *
 * <p>Integrates defense mechanisms against parameter bombing DoS, SQL/JPAQL injection, and XSS attacks.
 *
 * @author NatswarChuan
 */
@Slf4j
@AutoComponent
@RequiredArgsConstructor
public final class DynamicQueryParameterParserHelper {

  private final ControllerToApiProperties frameworkProperties;

  /**
   * Parses raw query parameters into a strongly-typed {@link DynamicQueryRequestDto} using the Builder pattern.
   *
   * @param page the zero-based page index
   * @param size the page size limit
   * @param queryParams the HTTP query parameters map
   * @return the normalized {@link DynamicQueryRequestDto}
   */
  public DynamicQueryRequestDto parseQueryRequest(
      final int page,
      final int size,
      final Map<String, String> queryParams) {
    log.info(LogConstant.START_METHOD_WITH_PARAM, LogConstant.OP_PARSE_QUERY_REQUEST, page);

    final int safePage = Math.max(page, CommonConstant.ZERO);
    final int safeSize = normalizePageSize(size);
    if (Objects.isNull(queryParams)) {
      return DynamicQueryRequestDto.builder()
          .page(safePage)
          .size(safeSize)
          .build();
    }
    final DynamicQueryRequestDto result = buildPopulatedQueryRequest(safePage, safeSize, queryParams);
    log.info(LogConstant.FINISH_METHOD_WITH_RESULT, LogConstant.OP_PARSE_QUERY_REQUEST, result.getFilters().size());
    return result;
  }

  /**
   * Builds a populated {@link DynamicQueryRequestDto} containing sort, search, cursor, and filter specifications.
   *
   * @param safePage the validated page index
   * @param safeSize the validated page size
   * @param queryParams the non-null URL query parameters map
   * @return the populated {@link DynamicQueryRequestDto}
   */
  public DynamicQueryRequestDto buildPopulatedQueryRequest(
      final int safePage,
      final int safeSize,
      final Map<String, String> queryParams) {
    final String sortField = extractOrDefault(
        queryParams,
        ApiEndpointConstant.PARAM_SORT,
        CommonConstant.FIELD_ID
    );
    validateFieldPathSafety(sortField);
    enforceRequestedSortGuardrails(queryParams, sortField);

    final String sortDir = extractOrDefault(
        queryParams,
        ApiEndpointConstant.PARAM_DIR,
        CommonConstant.SORT_ASC
    );
    final List<String> searchFields = parseCommaSeparatedList(
        queryParams.get(ApiEndpointConstant.PARAM_SEARCH_FIELDS)
    );
    final List<String> requestedFields = parseCommaSeparatedList(
        queryParams.get(ApiEndpointConstant.PARAM_FIELDS)
    );
    final List<String> expandRelations = parseCommaSeparatedList(
        queryParams.get(ApiEndpointConstant.PARAM_EXPAND)
    );
    final List<FilterCriteriaDto> filters = extractFilterCriteriaList(queryParams);

    return DynamicQueryRequestDto.builder()
        .page(safePage)
        .size(safeSize)
        .sortField(sortField)
        .sortDirection(sortDir)
        .searchKeyword(queryParams.get(ApiEndpointConstant.PARAM_SEARCH))
        .searchFields(searchFields)
        .requestedFields(requestedFields)
        .expandRelations(expandRelations)
        .afterCursorId(queryParams.get(ApiEndpointConstant.PARAM_AFTER_ID))
        .filters(filters)
        .rawQueryParams(queryParams)
        .build();
  }

  /**
   * Normalizes page size within safe bounds using configured {@code default-page-size} when omitted
   * or non-positive, clamped against query guardrail upper bounds.
   *
   * @param requestedSize the requested page size
   * @return the constrained safe page size
   */
  public int normalizePageSize(final int requestedSize) {
    if (requestedSize <= CommonConstant.ZERO) {
      return resolveDefaultPageSize();
    }
    return Math.min(
        requestedSize,
        QueryGuardrailEnforcerUtil.resolveMaxPageSize(this.frameworkProperties));
  }

  /**
   * Resolves the effective positive default page size from {@link ControllerToApiProperties}.
   *
   * @return configured positive default page size clamped to max page size
   */
  public int resolveDefaultPageSize() {
    if (Objects.isNull(this.frameworkProperties)) {
      return CommonConstant.DEFAULT_PAGE_SIZE;
    }
    final int configuredDefault = this.frameworkProperties.getDefaultPageSize();
    if (configuredDefault <= CommonConstant.ZERO) {
      return CommonConstant.DEFAULT_PAGE_SIZE;
    }
    return Math.min(
        configuredDefault,
        QueryGuardrailEnforcerUtil.resolveMaxPageSize(this.frameworkProperties));
  }

  /**
   * Enforces join depth and sort allowlist guardrails only when a client explicitly requests sorting.
   *
   * @param queryParams incoming query parameter map
   * @param sortField resolved non-blank sort attribute path
   */
  public void enforceRequestedSortGuardrails(
      final Map<String, String> queryParams, final String sortField) {
    final String explicitSortParam = queryParams.get(ApiEndpointConstant.PARAM_SORT);
    if (Objects.isNull(explicitSortParam)) {
      return;
    }
    if (explicitSortParam.isBlank()) {
      return;
    }
    QueryGuardrailEnforcerUtil.validateSortFieldPath(sortField, this.frameworkProperties);
  }

  /**
   * Extracts a value from the parameter map or returns a default fallback if absent or blank.
   *
   * @param params the parameter map
   * @param key the lookup key
   * @param defaultValue the fallback default value
   * @return the resolved string value
   */
  public String extractOrDefault(
      final Map<String, String> params, final String key, final String defaultValue) {
    return QueryFilterParameterUtil.extractOrDefault(params, key, defaultValue);
  }

  /**
   * Parses a comma-separated string into a list of trimmed and validated strings.
   *
   * @param rawCsv the raw comma-separated string
   * @return the list of parsed strings
   */
  public List<String> parseCommaSeparatedList(final String rawCsv) {
    return QueryFilterParameterUtil.parseCommaSeparatedList(rawCsv);
  }

  /**
   * Extracts dynamic filter criteria from non-reserved URL query parameters while enforcing maximum
   * filter limits.
   *
   * @param queryParams the URL query parameter map
   * @return the list of {@link FilterCriteriaDto} criteria
   * @throws InvalidParameterException if dynamic filter count exceeds threshold
   */
  public List<FilterCriteriaDto> extractFilterCriteriaList(final Map<String, String> queryParams) {
    final List<FilterCriteriaDto> criteriaList = new ArrayList<>();
    final Set<String> reservedKeys = getReservedParameterKeys();

    for (final Map.Entry<String, String> entry : queryParams.entrySet()) {
      final String key = entry.getKey();
      final String value = entry.getValue();
      if (!reservedKeys.contains(key)) {
        addCriterionIfValid(criteriaList, key, value);
      }
    }

    log.debug(QueryGuardrailConstant.LOG_START_FILTER_GUARDRAIL, criteriaList.size());
    QueryGuardrailEnforcerUtil.validateFilterList(criteriaList, this.frameworkProperties);
    log.debug(QueryGuardrailConstant.LOG_FINISH_FILTER_GUARDRAIL);
    return criteriaList;
  }

  /**
   * Adds a filter criterion to the list if key and value are valid and non-blank.
   *
   * @param criteriaList the target criteria list
   * @param rawKey the query parameter key (e.g. {@code category.name.like} or {@code status})
   * @param rawValue the filter raw value
   */
  public void addCriterionIfValid(
      final List<FilterCriteriaDto> criteriaList, final String rawKey, final String rawValue) {
    if (Objects.isNull(rawValue)) {
      return;
    }
    final String trimmedValue = rawValue.trim();
    if (trimmedValue.isEmpty()) {
      return;
    }
    validateQueryValueSafety(rawKey, trimmedValue);
    criteriaList.add(parseSingleFilterCriterion(rawKey, trimmedValue));
  }

  /**
   * Parses a query parameter key into an attribute/association path and comparison operator.
   *
   * @param rawKey the query parameter key (e.g. {@code price.gte}, {@code category.name.like})
   * @param value the filter value
   * @return the parsed {@link FilterCriteriaDto}
   */
  public FilterCriteriaDto parseSingleFilterCriterion(final String rawKey, final String value) {
    return QueryFilterParameterUtil.parseSingleFilterCriterion(rawKey, value);
  }

  /**
   * Validates safety of attribute path strings to prevent SQL/JPAQL injection.
   *
   * @param fieldPath the attribute path to validate
   * @throws InvalidParameterException if path contains illegal characters
   */
  public void validateFieldPathSafety(final String fieldPath) {
    QueryFilterParameterUtil.validateFieldPathSafety(fieldPath);
  }

  /**
   * Validates filter query parameter value for dangerous injection strings or XSS payloads.
   *
   * @param key the parameter key
   * @param value the parameter value
   * @throws InvalidParameterException if malicious pattern is detected
   */
  public void validateQueryValueSafety(final String key, final String value) {
    QueryFilterParameterUtil.validateQueryValueSafety(key, value);
  }

  /**
   * Checks whether a suffix corresponds to a recognized dynamic filter operator.
   *
   * @param suffix the suffix string
   * @return {@code true} if operator is supported
   */
  public boolean isRecognizedOperator(final String suffix) {
    return QueryFilterParameterUtil.isRecognizedOperator(suffix);
  }

  /**
   * Returns the set of reserved framework query parameter keys.
   *
   * @return the set of reserved keys
   */
  public Set<String> getReservedParameterKeys() {
    return ApiEndpointConstant.RESERVED_QUERY_PARAM_KEYS;
  }
}
