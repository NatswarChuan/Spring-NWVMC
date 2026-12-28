package io.github.natswarchuan.subresource.helper;

import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.common.constant.LogConstant;
import io.github.natswarchuan.common.dto.DynamicQueryRequestDto;
import io.github.natswarchuan.common.dto.FilterCriteriaDto;
import io.github.natswarchuan.common.response.PageResponse;
import io.github.natswarchuan.config.properties.ControllerToApiProperties;
import io.github.natswarchuan.core.annotation.AutoComponent;
import io.github.natswarchuan.core.util.QueryGuardrailEnforcerUtil;
import io.github.natswarchuan.subresource.util.SubResourceFilterPredicateUtil;
import io.github.natswarchuan.subresource.util.SubResourceSortComparatorUtil;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.List;
import java.util.Objects;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

/**
 * Helper applying dynamic filtering, sorting, and pagination on sub-resource collections.
 *
 * <p>Supports all 13 standard Filter Operators: eq, ne, like, gt, gte, lt, lte, in, notIn, between,
 * null, startsWith, and endsWith.
 *
 * @author NatswarChuan
 * @version 0.0.1
 * @since 2026-11-07
 */
@Slf4j
@AutoComponent
@RequiredArgsConstructor
public final class SubResourceCollectionFilterHelper {

  private final ControllerToApiProperties frameworkProperties;

  /**
   * Filters, sorts, and paginates a sub-resource collection according to {@link
   * DynamicQueryRequestDto}.
   *
   * @param <T> element type of the collection
   * @param sourceCollection raw collection of sub-resource items
   * @param queryDto parsed query parameters
   * @return {@link PageResponse} wrapping filtered and paginated results
   */
  public <T> PageResponse<T> filterAndPaginateCollection(
      final Collection<T> sourceCollection, final DynamicQueryRequestDto queryDto) {
    if (Objects.isNull(sourceCollection)) {
      return buildEmptyPageResponse();
    }
    log.debug(
        LogConstant.START_METHOD_WITH_PARAM,
        LogConstant.OP_NAVIGATE_SUB_RESOURCES,
        sourceCollection.size());
    QueryGuardrailEnforcerUtil.validateFilterList(queryDto.getFilters(), this.frameworkProperties);
    final List<T> filtered = filterCollectionItems(sourceCollection, queryDto.getFilters());
    sortCollectionItems(filtered, queryDto.getSortField(), queryDto.getSortDirection());
    final PageResponse<T> response = paginateFilteredItems(filtered, queryDto);
    log.debug(
        LogConstant.FINISH_METHOD_WITH_RESULT,
        LogConstant.OP_NAVIGATE_SUB_RESOURCES,
        response.getTotalElements());
    return response;
  }

  /** Returns an empty {@link PageResponse} with default paging metadata. */
  public <T> PageResponse<T> buildEmptyPageResponse() {
    return PageResponse.<T>builder()
        .content(Collections.emptyList())
        .pageNumber(CommonConstant.DEFAULT_PAGE_NUMBER)
        .pageSize(CommonConstant.DEFAULT_PAGE_SIZE)
        .totalElements(CommonConstant.ZERO)
        .totalPages(CommonConstant.ZERO)
        .hasNext(false)
        .build();
  }

  /** Applies guardrailed page slicing over an already filtered and sorted collection. */
  public <T> PageResponse<T> paginateFilteredItems(
      final List<T> filtered, final DynamicQueryRequestDto queryDto) {
    final int totalElements = filtered.size();
    final int page = Math.max(CommonConstant.ZERO, queryDto.getPage());
    final int maxAllowedSize =
        QueryGuardrailEnforcerUtil.resolveMaxPageSize(this.frameworkProperties);
    final int size = Math.max(CommonConstant.ONE, Math.min(queryDto.getSize(), maxAllowedSize));
    final long rawFrom = (long) page * (long) size;
    final int fromIndex = (int) Math.min(rawFrom, (long) totalElements);
    final int toIndex = (int) Math.min(rawFrom + (long) size, (long) totalElements);
    final int totalPages = SubResourceFilterPredicateUtil.computeTotalPages(totalElements, size);
    return PageResponse.<T>builder()
        .content(filtered.subList(fromIndex, toIndex))
        .pageNumber(page)
        .pageSize(size)
        .totalElements(totalElements)
        .totalPages(totalPages)
        .hasNext((page + CommonConstant.ONE) < totalPages)
        .build();
  }

  /**
   * Filters collection items against all parsed filter criteria.
   *
   * @param <T> element type
   * @param source source collection
   * @param filters filter criteria list
   * @return filtered items list
   */
  public <T> List<T> filterCollectionItems(
      final Collection<T> source, final List<FilterCriteriaDto> filters) {
    final List<T> result = new ArrayList<>();
    for (final T item : source) {
      if (matchesAllFilters(item, filters)) {
        result.add(item);
      }
    }
    return result;
  }

  /**
   * Evaluates whether an entity item satisfies all filter criteria.
   *
   * @param item target entity item
   * @param filters list of filter criteria
   * @return {@code true} if item satisfies every filter
   */
  public boolean matchesAllFilters(final Object item, final List<FilterCriteriaDto> filters) {
    if (Objects.isNull(filters)) {
      return true;
    }
    if (filters.isEmpty()) {
      return true;
    }
    for (final FilterCriteriaDto criteria : filters) {
      if (!SubResourceFilterPredicateUtil.matchesSingleFilter(item, criteria)) {
        return false;
      }
    }
    return true;
  }

  /**
   * Sorts collection items in-place according to specified sort field and direction.
   *
   * @param <T> element type
   * @param items list of items
   * @param sortField property to sort by
   * @param sortDirection {@code "ASC"} or {@code "DESC"}
   */
  public <T> void sortCollectionItems(
      final List<T> items, final String sortField, final String sortDirection) {
    if (items.isEmpty()) {
      return;
    }
    if (Objects.isNull(sortField)) {
      return;
    }
    final boolean isDesc = CommonConstant.SORT_DESC.equalsIgnoreCase(sortDirection);
    items.sort(
        (first, second) ->
            SubResourceSortComparatorUtil.compareFieldValues(
                SubResourceSortComparatorUtil.readComparableField(first, sortField),
                SubResourceSortComparatorUtil.readComparableField(second, sortField),
                isDesc));
  }
}
