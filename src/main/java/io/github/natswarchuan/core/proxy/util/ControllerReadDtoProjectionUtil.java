package io.github.natswarchuan.core.proxy.util;

import com.fasterxml.jackson.databind.ObjectMapper;
import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.common.entity.BaseAuditEntity;
import io.github.natswarchuan.common.response.ApiResponse;
import io.github.natswarchuan.common.response.PageResponse;
import io.github.natswarchuan.common.util.ObjectMapperFactoryUtil;
import io.github.natswarchuan.core.proxy.helper.ProxyInvocationDependenciesHelper;
import jakarta.persistence.Entity;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;

/**
 * Pure Java utility handling outbound {@code readDto} projection across {@link ApiResponse},
 * {@link PageResponse}, and {@link List} payloads while preserving scalars and framework metadata.
 *
 * @author NatswarChuan
 * @version 0.0.3
 * @since 2026-11-20
 */
public final class ControllerReadDtoProjectionUtil {

  private ControllerReadDtoProjectionUtil() {
    throw new UnsupportedOperationException(CommonConstant.MSG_UTILITY_CLASS);
  }

  /**
   * Converts {@link PageResponse}, {@link List}, or singular entity payloads to {@code readDtoClass}.
   *
   * @param apiResponse API envelope wrapping response data
   * @param readDtoClass configured outbound DTO class
   * @param mapper Jackson mapper instance
   */
  @SuppressWarnings(CommonConstant.SUPPRESS_UNCHECKED)
  public static void assignMappedReadPayload(
      final ApiResponse<?> apiResponse, final Class<?> readDtoClass, final ObjectMapper mapper) {
    final Object data = apiResponse.getData();
    if (data instanceof PageResponse<?> pageResponse) {
      final List<?> mappedList = convertListToDto(pageResponse.getContent(), readDtoClass, mapper);
      ((PageResponse<Object>) pageResponse).setContent((List<Object>) mappedList);
      return;
    }
    if (data instanceof List<?> listData) {
      ((ApiResponse<Object>) apiResponse).setData(convertListToDto(listData, readDtoClass, mapper));
      return;
    }
    if (!isProjectableEntityPayload(data)) {
      return;
    }
    ((ApiResponse<Object>) apiResponse).setData(mapper.convertValue(data, readDtoClass));
  }

  /**
   * Converts projectable entity items in a list into {@code readDtoClass}, leaving scalars intact.
   *
   * @param sourceList source list payload
   * @param readDtoClass configured outbound DTO class
   * @param mapper Jackson mapper instance
   * @return mapped list preserving scalar or non-entity elements
   */
  public static List<Object> convertListToDto(
      final List<?> sourceList, final Class<?> readDtoClass, final ObjectMapper mapper) {
    if (Objects.isNull(sourceList)) {
      return new ArrayList<>();
    }
    final List<Object> converted = new ArrayList<>(sourceList.size());
    for (final Object item : sourceList) {
      if (!isProjectableEntityPayload(item)) {
        converted.add(item);
        continue;
      }
      converted.add(mapper.convertValue(item, readDtoClass));
    }
    return converted;
  }

  /**
   * Determines whether {@code candidate} is a projectable domain entity rather than a scalar or
   * framework metadata DTO.
   *
   * @param <T> candidate payload type
   * @param candidate candidate response element
   * @return {@code true} if {@code candidate} represents an entity to map to {@code readDto}
   */
  public static <T> boolean isProjectableEntityPayload(final T candidate) {
    if (Objects.isNull(candidate)) {
      return false;
    }
    if (candidate instanceof BaseAuditEntity) {
      return true;
    }
    if (candidate.getClass().isAnnotationPresent(Entity.class)) {
      return true;
    }
    if (isScalarPayload(candidate)) {
      return false;
    }
    return !candidate.getClass().getPackageName().startsWith(CommonConstant.BASE_SCAN_PACKAGE);
  }

  /**
   * Identifies JDK scalars and containers that must never be coerced into a {@code readDto}.
   *
   * @param <T> candidate payload type
   * @param candidate candidate payload object
   * @return {@code true} for scalars, UUIDs, collections, and maps
   */
  public static <T> boolean isScalarPayload(final T candidate) {
    if (candidate instanceof CharSequence) {
      return true;
    }
    if (candidate instanceof Number) {
      return true;
    }
    if (candidate instanceof Boolean) {
      return true;
    }
    if (candidate instanceof UUID) {
      return true;
    }
    if (candidate instanceof Collection<?>) {
      return true;
    }
    return candidate instanceof Map<?, ?>;
  }

  /**
   * Resolves Jackson mapper from proxy dependencies or ISO-8601 fallback mapper.
   *
   * @param deps proxy runtime dependencies or {@code null}
   * @return active configured {@link ObjectMapper}
   */
  public static ObjectMapper resolveMapper(final ProxyInvocationDependenciesHelper deps) {
    if (Objects.isNull(deps)) {
      return ObjectMapperFactoryUtil.resolveOrDefault(null);
    }
    if (Objects.isNull(deps.getSchemaProjectionHelper())) {
      return ObjectMapperFactoryUtil.resolveOrDefault(null);
    }
    return deps.getSchemaProjectionHelper().getObjectMapper();
  }
}
