package io.github.natswarchuan.core.controller;

import io.github.natswarchuan.common.constant.ApiEndpointConstant;
import io.github.natswarchuan.common.response.ApiResponse;
import io.github.natswarchuan.common.response.PageResponse;
import io.github.natswarchuan.core.annotation.AutoGet;
import io.github.natswarchuan.core.annotation.AutoParam;
import io.github.natswarchuan.core.annotation.AutoVariable;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Composable read-only REST capability exposing paged, unpaged, count, existence, and detail
 * endpoints for an entity without granting write or workflow operations.
 *
 * @param <E> JPA entity type
 * @author NatswarChuan
 * @version 0.0.3
 * @since 2026-11-20
 */
public interface AutoReadApi<E> {

  /**
   * Paged query with filtering, sorting, sparse projection, and field-level security.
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
              required = false,
              defaultValue = ApiEndpointConstant.DEFAULT_PAGE_STR)
          int page,
      @AutoParam(
              name = ApiEndpointConstant.PARAM_SIZE,
              required = false,
              defaultValue = ApiEndpointConstant.UNSPECIFIED_SIZE_STR)
          int size,
      @AutoParam(required = false) Map<String, String> queryParams);

  /**
   * Retrieves all matching entity records bounded by {@code max-unpaged-fetch-limit}.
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
   * @return {@code true} if matching record exists
   */
  @AutoGet(ApiEndpointConstant.PATH_EXISTS)
  ApiResponse<Boolean> exists(@AutoParam Map<String, String> queryParams);

  /**
   * Retrieves a single entity record by its UUIDv7 primary key.
   *
   * @param id UUIDv7 identifier
   * @return entity record
   */
  @AutoGet(ApiEndpointConstant.PATH_ID)
  ApiResponse<E> getById(@AutoVariable(ApiEndpointConstant.PARAM_ID) UUID id);
}
