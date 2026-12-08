package io.github.natswarchuan.core.controller;

import io.github.natswarchuan.common.constant.ApiEndpointConstant;
import io.github.natswarchuan.common.response.ApiResponse;
import io.github.natswarchuan.common.response.PageResponse;
import io.github.natswarchuan.core.annotation.AutoGet;
import io.github.natswarchuan.core.annotation.AutoParam;
import java.util.Map;

/**
 * Composable O(1) cursor-based keyset pagination capability for high-volume datasets.
 *
 * @param <E> JPA entity type
 * @author NatswarChuan
 * @version 0.0.3
 * @since 2026-11-20
 */
public interface AutoKeysetApi<E> {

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
              required = false,
              defaultValue = ApiEndpointConstant.UNSPECIFIED_SIZE_STR)
          int size,
      @AutoParam(required = false) Map<String, String> queryParams);
}
