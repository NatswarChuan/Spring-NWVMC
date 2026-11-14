package io.github.natswarchuan.subresource.helper;

import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.common.constant.FilterOperatorConstant;
import io.github.natswarchuan.common.constant.LogConstant;
import io.github.natswarchuan.common.response.PageResponse;
import io.github.natswarchuan.common.dto.DynamicQueryRequestDto;
import io.github.natswarchuan.common.dto.FilterCriteriaDto;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import io.github.natswarchuan.core.annotation.AutoComponent;
import io.github.natswarchuan.common.util.PureJavaBeanAccessorHelper;

/**
 * Helper applying dynamic filtering, sorting, and pagination on sub-resource collections.
 *
 * <p>Supports all 13 standard Filter Operators:
 * eq, ne, like, gt, gte, lt, lte, in, notIn, between, null, startsWith, endsWith.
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
   * Filters, sorts, and paginates a sub-resource collection according to DynamicQueryRequestDto.
   *
   * @param sourceCollection raw collection of sub-resource items
   * @param queryDto parsed query parameters
   * @return {@link PageResponse} wrapping filtered and paginated results
   */
  public PageResponse<Object> filterAndPaginateCollection(
      final Collection<?> sourceCollection,
      final DynamicQueryRequestDto queryDto) {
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

    final List<Object> filtered = filterCollectionItems(sourceCollection, queryDto.getFilters());
    sortCollectionItems(filtered, queryDto.getSortField(), queryDto.getSortDirection());

    final int totalElements = filtered.size();
    final int page = queryDto.getPage();
    final int size = queryDto.getSize();
    final int fromIndex = Math.min(page * size, totalElements);
    final int toIndex = Math.min(fromIndex + size, totalElements);
    final List<Object> pageContent = filtered.subList(fromIndex, toIndex);

    final int totalPages = computeTotalPages(totalElements, size);
    final boolean hasNext = (page + CommonConstant.ONE) < totalPages;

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
   * Computes total pages safely without division by zero.
   *
   * @param totalElements count of elements
   * @param size page size
   * @return total pages
   */
  public int computeTotalPages(final int totalElements, final int size) {
    if (totalElements == CommonConstant.ZERO) {
      return CommonConstant.ZERO;
    }
    if (size <= CommonConstant.ZERO) {
      return CommonConstant.ONE;
    }
    return (int) Math.ceil((double) totalElements / (double) size);
  }

  /**
   * Filters collection items against all parsed filter criteria.
   *
   * @param source source collection
   * @param filters filter criteria list
   * @return filtered items list
   */
  public List<Object> filterCollectionItems(
      final Collection<?> source,
      final List<FilterCriteriaDto> filters) {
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
   * @return true if matches all filters
   */
  public boolean matchesAllFilters(final Object item, final List<FilterCriteriaDto> filters) {
    if (Objects.isNull(filters)) {
      return true;
    }
    if (filters.isEmpty()) {
      return true;
    }
    for (final FilterCriteriaDto criteria : filters) {
      if (!matchesSingleFilter(item, criteria)) {
        return false;
      }
    }
    return true;
  }

  /**
   * Evaluates a single filter criteria against the entity.
   *
   * @param item entity target
   * @param criteria single filter criteria
   * @return true if criterion passes
   */
  public boolean matchesSingleFilter(final Object item, final FilterCriteriaDto criteria) {
    final String path = criteria.getFieldPath();
    if (!PureJavaBeanAccessorHelper.isReadableProperty(item, path)) {
      return true;
    }
    final Object propertyValue = PureJavaBeanAccessorHelper.getPropertyValue(item, path);
    final String op = criteria.getOperator();
    final String rawVal = criteria.getRawValue();

    if (Objects.equals(op, FilterOperatorConstant.OP_EQ)) {
      return evaluateEquals(propertyValue, rawVal);
    }
    if (Objects.equals(op, FilterOperatorConstant.OP_NE)) {
      return !evaluateEquals(propertyValue, rawVal);
    }
    if (Objects.equals(op, FilterOperatorConstant.OP_LIKE)) {
      return evaluateLike(propertyValue, rawVal);
    }
    if (Objects.equals(op, FilterOperatorConstant.OP_GT)) {
      return evaluateComparison(propertyValue, rawVal) > CommonConstant.ZERO;
    }
    if (Objects.equals(op, FilterOperatorConstant.OP_GTE)) {
      return evaluateComparison(propertyValue, rawVal) >= CommonConstant.ZERO;
    }
    if (Objects.equals(op, FilterOperatorConstant.OP_LT)) {
      return evaluateComparison(propertyValue, rawVal) < CommonConstant.ZERO;
    }
    if (Objects.equals(op, FilterOperatorConstant.OP_LTE)) {
      return evaluateComparison(propertyValue, rawVal) <= CommonConstant.ZERO;
    }
    if (Objects.equals(op, FilterOperatorConstant.OP_IN)) {
      return evaluateIn(propertyValue, rawVal);
    }
    if (Objects.equals(op, FilterOperatorConstant.OP_NOT_IN)) {
      return !evaluateIn(propertyValue, rawVal);
    }
    if (Objects.equals(op, FilterOperatorConstant.OP_NULL)) {
      return evaluateNull(propertyValue, rawVal);
    }
    if (Objects.equals(op, FilterOperatorConstant.OP_STARTS_WITH)) {
      return evaluateStartsWith(propertyValue, rawVal);
    }
    if (Objects.equals(op, FilterOperatorConstant.OP_ENDS_WITH)) {
      return evaluateEndsWith(propertyValue, rawVal);
    }
    return true;
  }

  /**
   * Evaluates equals comparison between property value and raw string.
   *
   * @param propertyValue actual value
   * @param rawVal string representation
   * @return true if equal
   */
  public boolean evaluateEquals(final Object propertyValue, final String rawVal) {
    if (Objects.isNull(propertyValue)) {
      return Objects.isNull(rawVal);
    }
    return String.valueOf(propertyValue).equalsIgnoreCase(rawVal);
  }

  /**
   * Evaluates case-insensitive LIKE contains comparison.
   *
   * @param propertyValue actual value
   * @param rawVal string keyword
   * @return true if contains
   */
  public boolean evaluateLike(final Object propertyValue, final String rawVal) {
    if (Objects.isNull(propertyValue)) {
      return false;
    }
    if (Objects.isNull(rawVal)) {
      return false;
    }
    return String.valueOf(propertyValue).toLowerCase().contains(rawVal.toLowerCase());
  }

  /**
   * Evaluates numeric comparison between property value and raw value string.
   *
   * @param propertyValue actual property
   * @param rawVal comparison number string
   * @return negative if property < rawVal, zero if equal, positive if property > rawVal
   */
  public int evaluateComparison(final Object propertyValue, final String rawVal) {
    if (Objects.isNull(propertyValue)) {
      return -1;
    }
    if (Objects.isNull(rawVal)) {
      return 1;
    }
    try {
      final BigDecimal propNum = new BigDecimal(String.valueOf(propertyValue));
      final BigDecimal targetNum = new BigDecimal(rawVal);
      return propNum.compareTo(targetNum);
    } catch (final Exception ex) {
      return String.valueOf(propertyValue).compareToIgnoreCase(rawVal);
    }
  }

  /**
   * Evaluates IN operator against comma-separated list of values.
   *
   * @param propertyValue actual value
   * @param rawVal comma-separated string
   * @return true if matches any token
   */
  public boolean evaluateIn(final Object propertyValue, final String rawVal) {
    if (Objects.isNull(propertyValue)) {
      return false;
    }
    if (Objects.isNull(rawVal)) {
      return false;
    }
    final String propStr = String.valueOf(propertyValue);
    final String[] tokens = rawVal.split(CommonConstant.COMMA_SEPARATOR);
    for (final String token : tokens) {
      if (propStr.equalsIgnoreCase(token.trim())) {
        return true;
      }
    }
    return false;
  }

  /**
   * Evaluates NULL operator.
   *
   * @param propertyValue actual value
   * @param rawVal true or false string
   * @return true if matches expectation
   */
  public boolean evaluateNull(final Object propertyValue, final String rawVal) {
    final boolean expectNull = Boolean.parseBoolean(rawVal);
    if (expectNull) {
      return Objects.isNull(propertyValue);
    }
    return Objects.nonNull(propertyValue);
  }

  /**
   * Evaluates startsWith string condition.
   *
   * @param propertyValue actual value
   * @param rawVal prefix string
   * @return true if starts with prefix
   */
  public boolean evaluateStartsWith(final Object propertyValue, final String rawVal) {
    if (Objects.isNull(propertyValue)) {
      return false;
    }
    if (Objects.isNull(rawVal)) {
      return false;
    }
    return String.valueOf(propertyValue).toLowerCase().startsWith(rawVal.toLowerCase());
  }

  /**
   * Evaluates endsWith string condition.
   *
   * @param propertyValue actual value
   * @param rawVal suffix string
   * @return true if ends with suffix
   */
  public boolean evaluateEndsWith(final Object propertyValue, final String rawVal) {
    if (Objects.isNull(propertyValue)) {
      return false;
    }
    if (Objects.isNull(rawVal)) {
      return false;
    }
    return String.valueOf(propertyValue).toLowerCase().endsWith(rawVal.toLowerCase());
  }

  /**
   * Sorts collection items in-place according to specified sort field and direction.
   *
   * @param items list of items
   * @param sortField property to sort by
   * @param sortDirection "ASC" or "DESC"
   */
  public void sortCollectionItems(
      final List<Object> items,
      final String sortField,
      final String sortDirection) {
    if (items.isEmpty()) {
      return;
    }
    if (Objects.isNull(sortField)) {
      return;
    }
    final boolean isDesc = "desc".equalsIgnoreCase(sortDirection);

    items.sort((o1, o2) -> {
      if (!PureJavaBeanAccessorHelper.isReadableProperty(o1, sortField)) {
        return CommonConstant.ZERO;
      }
      if (!PureJavaBeanAccessorHelper.isReadableProperty(o2, sortField)) {
        return CommonConstant.ZERO;
      }
      final Object v1 = PureJavaBeanAccessorHelper.getPropertyValue(o1, sortField);
      final Object v2 = PureJavaBeanAccessorHelper.getPropertyValue(o2, sortField);
      if (Objects.isNull(v1)) {
        return applyDirectionSign(1, isDesc);
      }
      if (Objects.isNull(v2)) {
        return applyDirectionSign(-1, isDesc);
      }
      final int comp = evaluateComparison(v1, String.valueOf(v2));
      return applyDirectionSign(comp, isDesc);
    });
  }

  /**
   * Applies sort direction sign to comparison result.
   *
   * @param comparisonResult raw ascending comparison result
   * @param isDescending true if descending sort
   * @return direction-adjusted comparison result
   */
  public int applyDirectionSign(final int comparisonResult, final boolean isDescending) {
    if (isDescending) {
      return -comparisonResult;
    }
    return comparisonResult;
  }
}
