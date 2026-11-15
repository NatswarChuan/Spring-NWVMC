package io.github.natswarchuan.core.controller;

import io.github.natswarchuan.common.constant.ApiEndpointConstant;
import io.github.natswarchuan.common.constant.StandardMediaTypeConstant;
import io.github.natswarchuan.common.dto.AggregateResponseDto;
import io.github.natswarchuan.common.dto.EntityMetadataDto;
import io.github.natswarchuan.common.dto.GroupByAnalyticsDto;
import io.github.natswarchuan.common.response.ApiResponse;
import io.github.natswarchuan.common.response.PageResponse;
import io.github.natswarchuan.core.annotation.AutoGet;
import io.github.natswarchuan.core.annotation.AutoParam;
import io.github.natswarchuan.core.annotation.AutoVariable;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Pure Java read, analytics, export, and schema introspection contract inherited by {@link
 * AutoApiController}.
 *
 * <p>All methods are dynamically dispatched at runtime by {@code ControllerProxyInvocationHandler}
 * with zero compile-time Spring WebMVC dependencies.
 *
 * @param <E> JPA entity type
 * @author NatswarChuan
 * @version 0.0.1
 * @since 2026-11-15
 */
public interface AutoApiReadController<E> {

  /**
   * Paged query with filtering, sorting, and field-level security.
   *
   * @param page page index starting from 0
   * @param size page size
   * @param queryParams dynamic query parameters
   * @return paginated response payload
   */
  @AutoGet
  ApiResponse<PageResponse<E>> getPage(
      @AutoParam(
              name = ApiEndpointConstant.PARAM_PAGE,
              defaultValue = ApiEndpointConstant.DEFAULT_PAGE_STR)
          int page,
      @AutoParam(
              name = ApiEndpointConstant.PARAM_SIZE,
              defaultValue = ApiEndpointConstant.DEFAULT_SIZE_STR)
          int size,
      @AutoParam Map<String, String> queryParams);

  /**
   * O(1) keyset pagination based on UUIDv7 for Big Data streaming.
   *
   * @param afterId cursor ID from previous page
   * @param size page size
   * @param queryParams query parameters
   * @return paginated response with cursor
   */
  @AutoGet(ApiEndpointConstant.PATH_KEYSET)
  ApiResponse<PageResponse<E>> getKeysetPage(
      @AutoParam(name = ApiEndpointConstant.PARAM_AFTER_ID, required = false) String afterId,
      @AutoParam(
              name = ApiEndpointConstant.PARAM_SIZE,
              defaultValue = ApiEndpointConstant.DEFAULT_SIZE_STR)
          int size,
      @AutoParam Map<String, String> queryParams);

  /**
   * Retrieves all matching entity records without offset pagination.
   *
   * @param queryParams query filter criteria
   * @return list of matching entities
   */
  @AutoGet(ApiEndpointConstant.PATH_ALL)
  ApiResponse<List<E>> getAll(@AutoParam Map<String, String> queryParams);

  /**
   * Counts total matching records.
   *
   * @param queryParams query filter criteria
   * @return total matching record count
   */
  @AutoGet(ApiEndpointConstant.PATH_COUNT)
  ApiResponse<Long> count(@AutoParam Map<String, String> queryParams);

  /**
   * Checks existence of at least one matching record.
   *
   * @param queryParams query filter criteria
   * @return true if record exists
   */
  @AutoGet(ApiEndpointConstant.PATH_EXISTS)
  ApiResponse<Boolean> exists(@AutoParam Map<String, String> queryParams);

  /**
   * Executes statistical aggregation (SUM, AVG, MIN, MAX, COUNT).
   *
   * @param field property name to aggregate
   * @param queryParams filter parameters
   * @return aggregation result
   */
  @AutoGet(ApiEndpointConstant.PATH_AGGREGATE)
  ApiResponse<AggregateResponseDto> aggregate(
      @AutoParam(name = ApiEndpointConstant.PARAM_FIELD) String field,
      @AutoParam Map<String, String> queryParams);

  /**
   * Finds distinct values of a target field.
   *
   * @param field property name
   * @param queryParams filter criteria
   * @return list of distinct string values
   */
  @AutoGet(ApiEndpointConstant.PATH_DISTINCT)
  ApiResponse<List<String>> findDistinctValues(
      @AutoParam(name = ApiEndpointConstant.PARAM_FIELD) String field,
      @AutoParam Map<String, String> queryParams);

  /**
   * Finds top N records ordered by a target property.
   *
   * @param field sorting property
   * @param limit maximum record count
   * @param queryParams filter criteria
   * @return top records
   */
  @AutoGet(ApiEndpointConstant.PATH_TOP)
  ApiResponse<List<E>> findTopRecords(
      @AutoParam(name = ApiEndpointConstant.PARAM_FIELD) String field,
      @AutoParam(
              name = ApiEndpointConstant.PARAM_LIMIT,
              defaultValue = ApiEndpointConstant.DEFAULT_TOP_LIMIT_STR)
          int limit,
      @AutoParam Map<String, String> queryParams);

  /**
   * Executes GROUP BY analytics.
   *
   * @param queryParams filter and grouping criteria
   * @return list of grouped analytics
   */
  @AutoGet(ApiEndpointConstant.PATH_GROUP_BY_ANALYTICS)
  ApiResponse<List<GroupByAnalyticsDto>> groupByAnalytics(
      @AutoParam Map<String, String> queryParams);

  /**
   * Exports matching records as RFC-4180 CSV format.
   *
   * @param queryParams filter criteria
   * @return CSV string
   */
  @AutoGet(
      value = ApiEndpointConstant.PATH_EXPORT_CSV,
      produces = ApiEndpointConstant.MEDIA_TYPE_TEXT_CSV_UTF8)
  String exportCsv(@AutoParam Map<String, String> queryParams);

  /**
   * Exports matching records as streaming JSON Lines (NDJSON).
   *
   * @param queryParams filter criteria
   * @return NDJSON newline-delimited stream
   */
  @AutoGet(
      value = ApiEndpointConstant.PATH_EXPORT_JSONL,
      produces = ApiEndpointConstant.MEDIA_TYPE_APPLICATION_NDJSON_VALUE)
  String exportJsonl(@AutoParam Map<String, String> queryParams);

  /**
   * Retrieves schema metadata descriptor.
   *
   * @return entity metadata DTO
   */
  @AutoGet(
      value = ApiEndpointConstant.PATH_METADATA,
      produces = StandardMediaTypeConstant.APPLICATION_JSON_VALUE)
  ApiResponse<EntityMetadataDto> getMetadata();

  /**
   * Generates TypeScript interface definitions.
   *
   * @return TypeScript type definition string
   */
  @AutoGet(
      value = ApiEndpointConstant.PATH_TYPESCRIPT_SCHEMA,
      produces = StandardMediaTypeConstant.TEXT_PLAIN_VALUE)
  String generateTypeScript();

  /**
   * Generates JSON Schema draft-07.
   *
   * @return JSON Schema map
   */
  @AutoGet(
      value = ApiEndpointConstant.PATH_JSON_SCHEMA,
      produces = StandardMediaTypeConstant.APPLICATION_JSON_VALUE)
  ApiResponse<Map<String, Object>> getJsonSchema();

  /**
   * Retrieves a single entity record by its UUIDv7 primary key.
   *
   * @param id UUIDv7 identifier
   * @return entity record
   */
  @AutoGet(ApiEndpointConstant.PATH_ID)
  ApiResponse<E> getById(@AutoVariable(ApiEndpointConstant.PARAM_ID) UUID id);
}

