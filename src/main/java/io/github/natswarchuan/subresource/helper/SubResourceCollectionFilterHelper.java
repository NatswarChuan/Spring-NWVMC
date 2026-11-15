package io.github.natswarchuan.subresource.helper;

import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.common.constant.LogConstant;
import io.github.natswarchuan.common.dto.DynamicQueryRequestDto;
import io.github.natswarchuan.common.dto.FilterCriteriaDto;
import io.github.natswarchuan.common.response.PageResponse;
import io.github.natswarchuan.core.annotation.AutoComponent;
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

  /**
   * Filters, sorts, and paginates a sub-resource collection according to {@link
   * DynamicQueryRequestDto}.
   *
   * @param sourceCollection raw collection of sub-resource items
   * @param queryDto parsed query parameters
   * @return {@link PageResponse} wrapping filtered and paginated results
   */
  public PageResponse<Object> filterAndPaginateCollection(
      final Collection<?> sourceCollection, final DynamicQueryRequestDto queryDto) {
    if (Objects.isNull(sourceCollection)) {
      return PageResponse.<Object>builder()
          .content(Collections.emptyList())
          .pageNumber(CommonConstant.DEFAULT_PAGE_NUMBER)
          .pageSize(CommonConstant.DEFAULT_PAGE_SIZE)
          .totalElements(CommonConstant.ZERO)
          .totalPages(CommonConstant.ZERO)
          .hasNext(false)
          .build();
    }
    log.debug(
        LogConstant.START_METHOD_WITH_PARAM,
        LogConstant.OP_NAVIGATE_SUB_RESOURCES,
        sourceCollection.size());

    final List<Object> filtered = filterCollectionItems(sourceCollection, queryDto.getFilters());
    sortCollectionItems(filtered, queryDto.getSortField(), queryDto.getSortDirection());

    final int totalElements = filtered.size();
    final int page = queryDto.getPage();
    final int size = queryDto.getSize();
    final int fromIndex = Math.min(page * size, totalElements);
    final int toIndex = Math.min(fromIndex + size, totalElements);
    final List<Object> pageContent = filtered.subList(fromIndex, toIndex);
    final int totalPages = SubResourceFilterPredicateUtil.computeTotalPages(totalElements, size);
    final boolean hasNext = (page + CommonConstant.ONE) < totalPages;

    log.debug(
        LogConstant.FINISH_METHOD_WITH_RESULT,
        LogConstant.OP_NAVIGATE_SUB_RESOURCES,
        totalElements);
    return PageResponse.<Object>builder()
        .content(pageContent)
        .pageNumber(page)
        .pageSize(size)
        .totalElements(totalElements)
        .totalPages(totalPages)
        .hasNext(hasNext)
        .build();
  }

  /**
   * Filters collection items against all parsed filter criteria.
   *
   * @param source source collection
   * @param filters filter criteria list
   * @return filtered items list
   */
  public List<Object> filterCollectionItems(
      final Collection<?> source, final List<FilterCriteriaDto> filters) {
    final List<Object> result = new ArrayList<>();
    for (final Object item : source) {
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
   * @param items list of items
   * @param sortField property to sort by
   * @param sortDirection {@code "ASC"} or {@code "DESC"}
   */
  public void sortCollectionItems(
      final List<Object> items, final String sortField, final String sortDirection) {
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
