package io.github.natswarchuan.core.controller;

import io.github.natswarchuan.common.constant.ApiEndpointConstant;
import io.github.natswarchuan.common.dto.AggregateResponseDto;
import io.github.natswarchuan.common.dto.GroupByAnalyticsDto;
import io.github.natswarchuan.common.response.ApiResponse;
import io.github.natswarchuan.core.annotation.AutoGet;
import io.github.natswarchuan.core.annotation.AutoParam;
import java.util.List;
import java.util.Map;

/**
 * Composable BI analytics capability exposing aggregate statistics, distinct lookups, Top-N
 * rankings, and multi-dimensional GROUP BY reporting.
 *
 * @param <E> JPA entity type
 * @author NatswarChuan
 * @version 0.0.3
 * @since 2026-11-20
 */
public interface AutoAnalyticsApi<E> {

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
}
