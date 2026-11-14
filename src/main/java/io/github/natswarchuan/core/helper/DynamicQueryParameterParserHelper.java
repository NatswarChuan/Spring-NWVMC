package io.github.natswarchuan.core.helper;

import io.github.natswarchuan.common.constant.ApiEndpointConstant;
import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.common.constant.ErrorConstant;
import io.github.natswarchuan.common.constant.FilterOperatorConstant;
import io.github.natswarchuan.common.constant.LogConstant;
import io.github.natswarchuan.common.constant.SecurityConstant;
import io.github.natswarchuan.common.dto.DynamicQueryRequestDto;
import io.github.natswarchuan.common.dto.FilterCriteriaDto;
import io.github.natswarchuan.exception.custom.InvalidParameterException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.regex.Pattern;
import lombok.extern.slf4j.Slf4j;
import io.github.natswarchuan.core.annotation.AutoComponent;

/**
 * Helper parsing raw URL query parameters into strongly-typed {@link DynamicQueryRequestDto} instances.
 *
 * <p>Integrates defense mechanisms against parameter bombing DoS, SQL/JPAQL injection, and XSS attacks.
 *
 * @author NatswarChuan
 */
@Slf4j
@AutoComponent
public final class DynamicQueryParameterParserHelper {

  private static final Pattern PATTERN_SAFE_FIELD_PATH = Pattern.compile(SecurityConstant.REGEX_SAFE_FIELD_PATH);
  private static final Pattern PATTERN_MALICIOUS_SQL = Pattern.compile(SecurityConstant.REGEX_MALICIOUS_SQL_PATTERN);
  private static final Pattern PATTERN_XSS = Pattern.compile(SecurityConstant.REGEX_XSS_PATTERN);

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
    final List<FilterCriteriaDto> filters = extractFilterCriteriaList(queryParams);

    return DynamicQueryRequestDto.builder()
        .page(safePage)
        .size(safeSize)
        .sortField(sortField)
        .sortDirection(sortDir)
        .searchKeyword(queryParams.get(ApiEndpointConstant.PARAM_SEARCH))
        .searchFields(searchFields)
        .requestedFields(requestedFields)
        .afterCursorId(queryParams.get(ApiEndpointConstant.PARAM_AFTER_ID))
        .filters(filters)
        .rawQueryParams(queryParams)
        .build();
  }

  /**
   * Normalizes page size within safe bounds between 1 and {@link CommonConstant#MAX_PAGE_SIZE}.
   *
   * @param requestedSize the requested page size
   * @return the constrained safe page size
   */
  public int normalizePageSize(final int requestedSize) {
    if (requestedSize <= CommonConstant.ZERO) {
      return CommonConstant.DEFAULT_PAGE_SIZE;
    }
    return Math.min(requestedSize, CommonConstant.MAX_PAGE_SIZE);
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
      final Map<String, String> params,
      final String key,
      final String defaultValue) {
    final String value = params.get(key);
    if (Objects.isNull(value)) {
      return defaultValue;
    }
    final String trimmed = value.trim();
    if (trimmed.isEmpty()) {
      return defaultValue;
    }
    return trimmed;
  }

  /**
   * Parses a comma-separated string into a list of trimmed and validated strings.
   *
   * @param rawCsv the raw comma-separated string
   * @return the list of parsed strings
   */
  public List<String> parseCommaSeparatedList(final String rawCsv) {
    if (Objects.isNull(rawCsv)) {
      return Collections.emptyList();
    }
    final String trimmed = rawCsv.trim();
    if (trimmed.isEmpty()) {
      return Collections.emptyList();
    }
    final String[] tokens = trimmed.split(CommonConstant.COMMA_SEPARATOR);
    final List<String> results = new ArrayList<>();
    for (final String token : tokens) {
      final String cleanToken = token.trim();
      if (!cleanToken.isEmpty()) {
        validateFieldPathSafety(cleanToken);
        results.add(cleanToken);
      }
    }
    return results;
  }

  /**
   * Extracts dynamic filter criteria from non-reserved URL query parameters while enforcing maximum filter limits.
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

    if (criteriaList.size() > SecurityConstant.MAX_DYNAMIC_FILTERS) {
      throw new InvalidParameterException(
          SecurityConstant.ERR_MAX_FILTERS_EXCEEDED,
          SecurityConstant.MSG_MAX_FILTERS_EXCEEDED
      );
    }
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
      final List<FilterCriteriaDto> criteriaList,
      final String rawKey,
      final String rawValue) {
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
   * @param rawKey the query parameter key (e.g. {@code price.gte}, {@code category.name.like}, {@code code})
   * @param value the filter value
   * @return the parsed {@link FilterCriteriaDto}
   */
  public FilterCriteriaDto parseSingleFilterCriterion(final String rawKey, final String value) {
    final int lastDotIndex = rawKey.lastIndexOf(CommonConstant.DOT_SEPARATOR);
    if (lastDotIndex <= CommonConstant.ZERO) {
      validateFieldPathSafety(rawKey);
      return FilterCriteriaDto.builder()
          .fieldPath(rawKey)
          .operator(FilterOperatorConstant.OP_EQ)
          .rawValue(value)
          .build();
    }

    final String suffix = rawKey.substring(lastDotIndex + CommonConstant.ONE);
    if (isRecognizedOperator(suffix)) {
      final String fieldPath = rawKey.substring(CommonConstant.ZERO, lastDotIndex);
      validateFieldPathSafety(fieldPath);
      return FilterCriteriaDto.builder()
          .fieldPath(fieldPath)
          .operator(suffix)
          .rawValue(value)
          .build();
    }

    validateFieldPathSafety(rawKey);
    return FilterCriteriaDto.builder()
        .fieldPath(rawKey)
        .operator(FilterOperatorConstant.OP_EQ)
        .rawValue(value)
        .build();
  }

  /**
   * Validates safety of attribute path strings to prevent SQL/JPAQL injection.
   *
   * @param fieldPath the attribute path to validate
   * @throws InvalidParameterException if path contains illegal characters
   */
  public void validateFieldPathSafety(final String fieldPath) {
    if (Objects.isNull(fieldPath)) {
      return;
    }
    final String trimmed = fieldPath.trim();
    if (trimmed.isEmpty()) {
      return;
    }
    if (!PATTERN_SAFE_FIELD_PATH.matcher(trimmed).matches()) {
      throw new InvalidParameterException(
          CommonConstant.FIELD_FIELD_PATH,
          trimmed
      );
    }
  }

  /**
   * Validates filter query parameter value for dangerous injection strings or XSS payloads.
   *
   * @param key the parameter key
   * @param value the parameter value
   * @throws InvalidParameterException if malicious pattern is detected
   */
  public void validateQueryValueSafety(final String key, final String value) {
    if (Objects.isNull(value)) {
      return;
    }
    if (PATTERN_MALICIOUS_SQL.matcher(value).matches()) {
      log.warn(LogConstant.LOG_MALICIOUS_QUERY, key, value);
      throw new InvalidParameterException(key, ErrorConstant.ERR_MALICIOUS_QUERY_DETECTED);
    }
    if (PATTERN_XSS.matcher(value).matches()) {
      log.warn(LogConstant.LOG_MALICIOUS_QUERY, key, value);
      throw new InvalidParameterException(key, ErrorConstant.ERR_MALICIOUS_QUERY_DETECTED);
    }
  }

  /**
   * Checks whether a suffix corresponds to a recognized dynamic filter operator.
   *
   * @param suffix the suffix string
   * @return {@code true} if operator is supported
   */
  public boolean isRecognizedOperator(final String suffix) {
    return FilterOperatorConstant.ALL_OPERATORS.contains(suffix);
  }

  /**
   * Returns the set of reserved framework query parameter keys.
   *
   * @return the set of reserved keys
   */
  public Set<String> getReservedParameterKeys() {
    return Set.of(
        ApiEndpointConstant.PARAM_PAGE,
        ApiEndpointConstant.PARAM_SIZE,
        ApiEndpointConstant.PARAM_SORT,
        ApiEndpointConstant.PARAM_DIR,
        ApiEndpointConstant.PARAM_SEARCH,
        ApiEndpointConstant.PARAM_SEARCH_FIELDS,
        ApiEndpointConstant.PARAM_AFTER_ID,
        ApiEndpointConstant.PARAM_FIELD,
        ApiEndpointConstant.PARAM_LIMIT,
        ApiEndpointConstant.PARAM_GROUP_FIELD,
        ApiEndpointConstant.PARAM_VALUE_FIELD,
        ApiEndpointConstant.PARAM_FIELDS
    );
  }
}
