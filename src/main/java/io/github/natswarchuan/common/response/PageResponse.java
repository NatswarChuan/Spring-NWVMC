package io.github.natswarchuan.common.response;

import io.github.natswarchuan.common.constant.OpenApiConstant;
import io.github.natswarchuan.common.util.PureJavaBeanAccessorHelper;
import io.swagger.v3.oas.annotations.media.Schema;
import java.lang.reflect.Method;
import java.util.Collections;
import java.util.List;
import java.util.Objects;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * Pure Java paginated response model supporting both Offset and Keyset cursor pagination.
 *
 * <p>Contains zero compile-time Spring imports, adapting to Spring Data {@code Page}
 * or any custom paginated container dynamically via reflection.
 *
 * @param <T> paged element data type
 * @author NatswarChuan
 * @version 0.0.1
 * @since 2026-11-06
 */
@Getter
@Setter
@Builder(toBuilder = true)
@NoArgsConstructor
@AllArgsConstructor
public class PageResponse<T> {

  @Schema(description = OpenApiConstant.SCHEMA_PAGE_CONTENT_DESC)
  private List<T> content;

  @Schema(
      description = OpenApiConstant.SCHEMA_PAGE_NUMBER_DESC,
      example = OpenApiConstant.SCHEMA_PAGE_NUMBER_EXAMPLE
  )
  private int pageNumber;

  @Schema(
      description = OpenApiConstant.SCHEMA_PAGE_SIZE_DESC,
      example = OpenApiConstant.SCHEMA_PAGE_SIZE_EXAMPLE
  )
  private int pageSize;

  @Schema(
      description = OpenApiConstant.SCHEMA_TOTAL_ELEMENTS_DESC,
      example = OpenApiConstant.SCHEMA_TOTAL_ELEMENTS_EXAMPLE
  )
  private long totalElements;

  @Schema(
      description = OpenApiConstant.SCHEMA_TOTAL_PAGES_DESC,
      example = OpenApiConstant.SCHEMA_TOTAL_PAGES_EXAMPLE
  )
  private int totalPages;

  @Schema(
      description = OpenApiConstant.SCHEMA_HAS_NEXT_DESC,
      example = OpenApiConstant.SCHEMA_HAS_NEXT_EXAMPLE
  )
  private boolean hasNext;

  @Schema(
      description = OpenApiConstant.SCHEMA_NEXT_CURSOR_DESC,
      example = OpenApiConstant.SCHEMA_TRACE_ID_EXAMPLE
  )
  private String nextCursorId;

  /**
   * Adapts any paginated object (e.g. Spring Data {@code Page}) into a {@link PageResponse} dynamically.
   *
   * @param <T> element data type
   * @param pageObject source page object
   * @param nextCursorId cursor identifier for keyset pagination
   * @return mapped PageResponse
   */
  @SuppressWarnings("unchecked")
  public static <T> PageResponse<T> fromPage(
      final Object pageObject,
      final String nextCursorId) {
    if (Objects.isNull(pageObject)) {
      return PageResponse.<T>builder()
          .content(Collections.emptyList())
          .build();
    }

    List<T> contentList = Collections.emptyList();
    int pageNum = 0;
    int pageSizeVal = 0;
    long totalElems = 0L;
    int totalPgs = 0;
    boolean hasNextPage = false;

    try {
      final Method getContentMethod = pageObject.getClass().getMethod("getContent");
      final Object contentResult = getContentMethod.invoke(pageObject);
      if (contentResult instanceof List<?> rawList) {
        contentList = (List<T>) rawList;
      }
    } catch (final Exception ignored) {
      final Object propContent = PureJavaBeanAccessorHelper.getPropertyValue(pageObject, "content");
      if (propContent instanceof List<?> rawList) {
        contentList = (List<T>) rawList;
      }
    }

    try {
      final Method getNumberMethod = pageObject.getClass().getMethod("getNumber");
      pageNum = (Integer) getNumberMethod.invoke(pageObject);
    } catch (final Exception ignored) {
      // fallback to 0
    }

    try {
      final Method getSizeMethod = pageObject.getClass().getMethod("getSize");
      pageSizeVal = (Integer) getSizeMethod.invoke(pageObject);
    } catch (final Exception ignored) {
      // fallback to 0
    }

    try {
      final Method getTotalElementsMethod = pageObject.getClass().getMethod("getTotalElements");
      totalElems = (Long) getTotalElementsMethod.invoke(pageObject);
    } catch (final Exception ignored) {
      // fallback to 0
    }

    try {
      final Method getTotalPagesMethod = pageObject.getClass().getMethod("getTotalPages");
      totalPgs = (Integer) getTotalPagesMethod.invoke(pageObject);
    } catch (final Exception ignored) {
      // fallback to 0
    }

    try {
      final Method hasNextMethod = pageObject.getClass().getMethod("hasNext");
      hasNextPage = (Boolean) hasNextMethod.invoke(pageObject);
    } catch (final Exception ignored) {
      // fallback to false
    }

    return PageResponse.<T>builder()
        .content(contentList)
        .pageNumber(pageNum)
        .pageSize(pageSizeVal)
        .totalElements(totalElems)
        .totalPages(totalPgs)
        .hasNext(hasNextPage)
        .nextCursorId(nextCursorId)
        .build();
  }
}
