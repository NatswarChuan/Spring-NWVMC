package io.github.natswarchuan.core.helper;

import com.fasterxml.jackson.databind.ObjectMapper;
import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.common.constant.LogConstant;
import io.github.natswarchuan.common.response.ApiResponse;
import io.github.natswarchuan.common.response.PageResponse;
import io.github.natswarchuan.common.util.ReflectionMetadataCacheUtil;
import io.github.natswarchuan.core.annotation.AutoComponent;
import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import lombok.Getter;
import lombok.extern.slf4j.Slf4j;

/**
 * Helper applying non-mutating Sparse Fieldsets Projection to outgoing API response objects,
 * accelerated by {@link ReflectionMetadataCacheUtil}.
 *
 * <p>Clones entities onto detached shallow copies before stripping unrequested fields so L1/L2
 * caches and managed Hibernate persistence contexts remain completely uncorrupted.
 *
 * @author NatswarChuan
 * @version 0.0.3
 * @since 2026-11-07
 */
@Slf4j
@Getter
@AutoComponent
@lombok.RequiredArgsConstructor
public final class DynamicSchemaProjectionHelper {

  private final ObjectMapper objectMapper;
  private final EntityCloneSnapshotHelper cloneSnapshotHelper;

  /**
   * Applies requested sparse field projection to an {@link ApiResponse} payload without mutating
   * cached or persistence-managed entity instances.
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
    log.debug(LogConstant.START_METHOD_WITH_PARAM, LogConstant.OP_APPLY_PROJECTION, allowedFields);
    dispatchProjectedPayload(apiResponse, data, allowedFields);
    log.debug(LogConstant.FINISH_METHOD, LogConstant.OP_APPLY_PROJECTION);
  }

  /**
   * Routes projection logic across {@link PageResponse}, {@link List}, or singular entity payloads.
   *
   * @param apiResponse outgoing response envelope
   * @param data unwrapped response payload
   * @param allowedFields allowed field names including identity key
   */
  @SuppressWarnings(CommonConstant.SUPPRESS_UNCHECKED)
  public void dispatchProjectedPayload(
      final ApiResponse<?> apiResponse, final Object data, final Set<String> allowedFields) {
    if (data instanceof PageResponse<?> pageResponse) {
      projectPageResponse(pageResponse, allowedFields);
      return;
    }
    if (data instanceof List<?> items) {
      final List<?> projectedList = projectListResponse(items, allowedFields);
      assignProjectedData((ApiResponse<Object>) apiResponse, (Object) projectedList);
      return;
    }
    final Object projectedEntity = createProjectedCopy(data, allowedFields);
    assignProjectedData((ApiResponse<Object>) apiResponse, projectedEntity);
  }

  /**
   * Assigns projected data onto an {@link ApiResponse} envelope.
   *
   * @param <T> response data type
   * @param apiResponse target envelope
   * @param projectedData projected payload replacement
   */
  public <T> void assignProjectedData(
      final ApiResponse<T> apiResponse, final T projectedData) {
    apiResponse.setData(projectedData);
  }

  /**
   * Replaces {@link PageResponse} content with detached, field-filtered copies of each element so
   * original cached entities stay untouched.
   *
   * @param <T> page item type
   * @param pageResponse paged response
   * @param allowedFields set of allowed field names
   */
  public <T> void projectPageResponse(
      final PageResponse<T> pageResponse, final Set<String> allowedFields) {
    final List<T> content = pageResponse.getContent();
    if (Objects.isNull(content)) {
      return;
    }
    pageResponse.setContent(projectListResponse(content, allowedFields));
  }

  /**
   * Produces a new {@link List} containing detached sparse-projected copies for every item.
   *
   * @param <T> item element type
   * @param items source entity list
   * @param allowedFields allowed property names
   * @return projected list of detached item copies
   */
  public <T> List<T> projectListResponse(
      final List<T> items, final Set<String> allowedFields) {
    final List<T> projectedItems = new ArrayList<>();
    for (final T item : items) {
      projectedItems.add(createProjectedCopy(item, allowedFields));
    }
    return projectedItems;
  }

  /**
   * Creates a detached copy of {@code source} and removes unrequested non-primitive fields from the
   * copy while preserving the original instance untouched.
   *
   * @param <T> entity or DTO type
   * @param source original entity instance
   * @param allowedFields allowed property names
   * @return projected detached copy, or {@code null} when source is {@code null}
   */
  public <T> T createProjectedCopy(final T source, final Set<String> allowedFields) {
    if (Objects.isNull(source)) {
      return null;
    }
    if (Objects.isNull(allowedFields)) {
      return source;
    }
    log.debug(LogConstant.START_METHOD, LogConstant.OP_APPLY_PROJECTION);
    final T copy = safelyCloneEntity(source);
    filterObjectFields(copy, allowedFields);
    log.debug(LogConstant.FINISH_METHOD, LogConstant.OP_APPLY_PROJECTION);
    return copy;
  }

  /**
   * Safely clones POJO/entity objects via {@link EntityCloneSnapshotHelper}, returning immutable
   * scalar values unchanged.
   *
   * @param <T> target object type
   * @param source candidate object
   * @return detached copy or scalar instance
   */
  public <T> T safelyCloneEntity(final T source) {
    if (source instanceof String) {
      return source;
    }
    if (source instanceof Number) {
      return source;
    }
    if (source instanceof Boolean) {
      return source;
    }
    return cloneSnapshotHelper.createDetachedShallowCopy(source);
  }

  /**
   * Clears unrequested non-identity fields on the supplied target instance using O(1) cached
   * hierarchy metadata.
   *
   * @param item detached entity or DTO instance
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

  /**
   * Exposes bound Jackson {@link ObjectMapper} reference for diagnostic inspection.
   *
   * @return configured {@link ObjectMapper}
   */
  public ObjectMapper getObjectMapper() {
    return objectMapper;
  }
}
