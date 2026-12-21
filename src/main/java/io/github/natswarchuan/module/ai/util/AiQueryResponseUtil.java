package io.github.natswarchuan.module.ai.util;

import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.common.dto.DynamicQueryRequestDto;
import io.github.natswarchuan.common.response.PageResponse;
import io.github.natswarchuan.module.security.helper.FieldSecurityMaskingHelper;
import io.github.natswarchuan.module.security.util.FieldDetachedCopyUtil;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * Pure stateless utility sanitizing AI query result pages and formatting interpretation summaries.
 *
 * @author NatswarChuan
 * @version 0.1.4
 * @since 2026-12-21
 */
public final class AiQueryResponseUtil {

  private AiQueryResponseUtil() {
    throw new UnsupportedOperationException(CommonConstant.MSG_UTILITY_CLASS);
  }

  /** Detaches and applies caller-scoped {@code @FieldSecurity} masking to AI query results. */
  public static <T> PageResponse<T> detachAndMaskPage(
      final PageResponse<T> rawPage, final FieldSecurityMaskingHelper maskingHelper) {
    if (Objects.isNull(rawPage)) {
      return null;
    }
    if (Objects.isNull(rawPage.getContent())) {
      return rawPage;
    }
    final List<T> sanitized = new ArrayList<>(rawPage.getContent().size());
    for (final T item : rawPage.getContent()) {
      final T detached = FieldDetachedCopyUtil.createDetachedCopy(item);
      if (Objects.nonNull(maskingHelper)) {
        sanitized.add(maskingHelper.applyMasking(detached));
      } else {
        sanitized.add(detached);
      }
    }
    return rawPage.toBuilder().content(sanitized).build();
  }

  /** Builds human-readable narrative explaining interpreted query filters. */
  public static String generateExplanation(
      final Class<?> entityClass, final DynamicQueryRequestDto queryDto) {
    final StringBuilder sb = new StringBuilder();
    sb.append(CommonConstant.STR_NATURAL_LANGUAGE_QUERY_TRANSLATED_FO);
    sb.append(entityClass.getSimpleName());
    sb.append(CommonConstant.STR_WITH_FILTER_COUNT);
    sb.append(queryDto.getFilters().size());
    return sb.toString();
  }
}
