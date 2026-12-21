package io.github.natswarchuan.common.response;


import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.common.constant.OpenApiConstant;
import io.github.natswarchuan.common.util.PureJavaBeanAccessorUtil;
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
  @SuppressWarnings(CommonConstant.SUPPRESS_UNCHECKED)
  public static <T> PageResponse<T> fromPage(
      final Object pageObject,
      final String nextCursorId) {
    if (Objects.isNull(pageObject)) {
      return PageResponse.<T>builder()
          .content(Collections.emptyList())
          .build();
    }

    final List<T> contentList = resolvePageContent(pageObject);
    final int pageNum = invokeIntProperty(pageObject, CommonConstant.STR_GET_NUMBER);
    final int pageSizeVal = invokeIntProperty(pageObject, CommonConstant.STR_GET_SIZE);
    final long totalElems = invokeLongProperty(pageObject, CommonConstant.STR_GET_TOTAL_ELEMENTS);
    final int totalPgs = invokeIntProperty(pageObject, CommonConstant.STR_GET_TOTAL_PAGES);
    final boolean hasNextPage = invokeBooleanProperty(pageObject, CommonConstant.STR_HAS_NEXT);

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

  @SuppressWarnings(CommonConstant.SUPPRESS_UNCHECKED)
  public static <T> List<T> resolvePageContent(final Object pageObject) {
    final Method method =
        io.github.natswarchuan.common.util.ReflectionMetadataCacheUtil.resolveMethod(
            pageObject.getClass(), CommonConstant.STR_GET_CONTENT);
    if (Objects.isNull(method)) {
      return resolvePageContentProperty(pageObject);
    }
    final List<T> getterList = invokeContentGetter(pageObject, method);
    if (Objects.nonNull(getterList)) {
      return getterList;
    }
    return resolvePageContentProperty(pageObject);
  }

  /**
   * Resolves the {@code content} bean property directly when {@code getContent()} yields no list.
   *
   * @param <T> element type
   * @param pageObject source page object
   * @return resolved list or empty list
   */
  @SuppressWarnings(CommonConstant.SUPPRESS_UNCHECKED)
  public static <T> List<T> resolvePageContentProperty(final Object pageObject) {
    final Object propContent =
        PureJavaBeanAccessorUtil.getPropertyValue(pageObject, CommonConstant.STR_CONTENT);
    if (propContent instanceof List<?> rawList) {
      return (List<T>) rawList;
    }
    return Collections.emptyList();
  }

  /**
   * Invokes a page {@code getContent()} accessor reflectively, returning {@code null} on failure.
   *
   * @param <T> element type
   * @param pageObject source page object
   * @param method cached {@code getContent} method handle
   * @return resolved list or {@code null}
   */
  @SuppressWarnings(CommonConstant.SUPPRESS_UNCHECKED)
  public static <T> List<T> invokeContentGetter(final Object pageObject, final Method method) {
    try {
      final Object contentResult = method.invoke(pageObject);
      if (contentResult instanceof List<?> rawList) {
        return (List<T>) rawList;
      }
    } catch (final Exception ignored) {
      return null;
    }
    return null;
  }

  public static int invokeIntProperty(final Object target, final String methodName) {
    final Method method =
        io.github.natswarchuan.common.util.ReflectionMetadataCacheUtil.resolveMethod(
            target.getClass(), methodName);
    if (Objects.isNull(method)) {
      return CommonConstant.ZERO;
    }
    try {
      final Object val = method.invoke(target);
      if (val instanceof Number num) {
        return num.intValue();
      }
    } catch (final Exception ignored) {
      // Fallback to 0
    }
    return CommonConstant.ZERO;
  }

  public static long invokeLongProperty(final Object target, final String methodName) {
    final Method method =
        io.github.natswarchuan.common.util.ReflectionMetadataCacheUtil.resolveMethod(
            target.getClass(), methodName);
    if (Objects.isNull(method)) {
      return CommonConstant.ZERO_LONG;
    }
    try {
      final Object val = method.invoke(target);
      if (val instanceof Number num) {
        return num.longValue();
      }
    } catch (final Exception ignored) {
      // Fallback to 0
    }
    return CommonConstant.ZERO_LONG;
  }

  public static boolean invokeBooleanProperty(final Object target, final String methodName) {
    final Method method =
        io.github.natswarchuan.common.util.ReflectionMetadataCacheUtil.resolveMethod(
            target.getClass(), methodName);
    if (Objects.isNull(method)) {
      return false;
    }
    try {
      return Boolean.TRUE.equals(method.invoke(target));
    } catch (final Exception ignored) {
      return false;
    }
  }
}
