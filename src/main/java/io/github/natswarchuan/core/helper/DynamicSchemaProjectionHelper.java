package io.github.natswarchuan.core.helper;


import io.github.natswarchuan.common.constant.CommonConstant;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.github.natswarchuan.common.response.ApiResponse;
import io.github.natswarchuan.common.response.PageResponse;
import io.github.natswarchuan.common.util.ReflectionMetadataCacheUtil;
import io.github.natswarchuan.core.annotation.AutoComponent;
import java.lang.reflect.Field;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

/**
 * Helper applying Sparse Fieldsets Projection to outgoing API response objects, accelerated by
 * {@link ReflectionMetadataCacheUtil}.
 *
 * <p>Enables REST clients and frontend agents to request specific JSON fields dynamically via
 * {@code ?fields=id,name,price}, dramatically reducing payload size and network serialization
 * overhead without requiring GraphQL.
 *
 * @author NatswarChuan
 * @version 0.0.1
 * @since 2026-11-07
 */
@Slf4j
@AutoComponent
@RequiredArgsConstructor
public final class DynamicSchemaProjectionHelper {

  private final ObjectMapper objectMapper;

  /**
   * Applies requested field projection to an {@link ApiResponse} data payload.
   *
   * @param apiResponse response wrapper
   * @param requestedFields list of requested JSON field names
   */
  public void applyProjection(
      final ApiResponse<?> apiResponse, final List<String> requestedFields) {
    if (Objects.isNull(apiResponse)) {
      return;
    }
    if (Objects.isNull(requestedFields)) {
      return;
    }
    if (requestedFields.isEmpty()) {
      return;
    }

    final Object data = apiResponse.getData();
    if (Objects.isNull(data)) {
      return;
    }

    final Set<String> allowedFields = new HashSet<>(requestedFields);
    allowedFields.add(CommonConstant.FIELD_ID);

    if (data instanceof PageResponse<?> pageResponse) {
      projectPageResponse(pageResponse, allowedFields);
    }
  }

  /**
   * Projects each item in a {@link PageResponse} content list to allowed fields.
   *
   * @param pageResponse paged response
   * @param allowedFields set of allowed field names
   */
  public void projectPageResponse(
      final PageResponse<?> pageResponse, final Set<String> allowedFields) {
    final List<?> content = pageResponse.getContent();
    if (Objects.isNull(content)) {
      return;
    }
    for (final Object item : content) {
      filterObjectFields(item, allowedFields);
    }
  }

  /**
   * Clears unrequested non-identity fields using O(1) cached hierarchy fields.
   *
   * @param item entity or DTO instance
   * @param allowedFields allowed property names
   */
  public void filterObjectFields(final Object item, final Set<String> allowedFields) {
    if (Objects.isNull(item)) {
      return;
    }
    for (final Field field :
        ReflectionMetadataCacheUtil.resolveAllHierarchyFields(item.getClass())) {
      if (!allowedFields.contains(field.getName())) {
        nullifyField(item, field);
      }
    }
  }

  /**
   * Sets field to null if accessible and non-primitive.
   *
   * @param target target object
   * @param field field descriptor
   */
  public void nullifyField(final Object target, final Field field) {
    if (field.getType().isPrimitive()) {
      return;
    }
    try {
      field.trySetAccessible();
      field.set(target, null);
    } catch (final Exception ex) {
      log.debug(CommonConstant.STR_UNABLE_TO_NULLIFY_PROJECTED_FIELD, field.getName());
    }
  }
}
