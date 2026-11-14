package io.github.natswarchuan.module.security.helper;

import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.common.constant.FilterOperatorConstant;
import io.github.natswarchuan.common.constant.LogConstant;
import io.github.natswarchuan.common.constant.SecurityConstant;
import io.github.natswarchuan.config.properties.ControllerToApiProperties;
import io.github.natswarchuan.common.dto.DynamicQueryRequestDto;
import io.github.natswarchuan.common.dto.FilterCriteriaDto;
import io.github.natswarchuan.exception.custom.AccessDeniedBusinessException;
import io.github.natswarchuan.core.annotation.EntitySecurity;
import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import io.github.natswarchuan.core.annotation.AutoComponent;
import io.github.natswarchuan.core.bridge.SecurityRuntimeBridge;

/**
 * Helper responsible for enforcing Row-Level Security (RLS) policies by injecting
 * owner-based query restrictions and verifying resource ownership on mutative operations.
 *
 * @author NatswarChuan
 * @version 0.0.1
 * @since 2026-11-06
 */
@Slf4j
@AutoComponent
@RequiredArgsConstructor
public final class RowLevelSecurityFilterHelper {

  private final ControllerToApiProperties frameworkProperties;
  private final FieldSecurityMaskingHelper maskingHelper;

  /**
   * Augments a dynamic query request with owner-based row-level filtering criteria.
   *
   * @param entityClass target entity class
   * @param queryDto incoming query parameters DTO
   * @return modified query DTO restricted to owned records if applicable
   */
  public DynamicQueryRequestDto applyRowLevelSecurity(
      final Class<?> entityClass,
      final DynamicQueryRequestDto queryDto) {
    if (Objects.isNull(entityClass)) {
      return queryDto;
    }
    if (!isRowLevelSecurityActive()) {
      return queryDto;
    }

    final EntitySecurity annotation = entityClass.getAnnotation(EntitySecurity.class);
    if (Objects.isNull(annotation)) {
      return queryDto;
    }
    if (annotation.ownerField().isBlank()) {
      return queryDto;
    }

    // resolved via SecurityRuntimeBridge
    final Set<String> roles = maskingHelper.extractUserRoles();
    if (maskingHelper.hasAnyRole(roles, annotation.bypassOwnerRoles())) {
      return queryDto;
    }

    final String currentUsername = SecurityRuntimeBridge.getCurrentPrincipal();
    if (currentUsername.isBlank()) {
      return queryDto;
    }

    final FilterCriteriaDto ownerFilter = FilterCriteriaDto.builder()
        .fieldPath(annotation.ownerField())
        .operator(FilterOperatorConstant.OP_EQ)
        .rawValue(currentUsername)
        .build();

    final DynamicQueryRequestDto targetDto = ensureQueryDto(queryDto);
    final List<FilterCriteriaDto> updatedFilters = new ArrayList<>(targetDto.getFilters());
    updatedFilters.add(ownerFilter);

    return targetDto.toBuilder().filters(updatedFilters).build();
  }

  /**
   * Asserts that the caller is the owner of the target entity instance, or holds an administrative bypass role.
   *
   * @param entity target entity instance
   * @param entityClass entity type
   * @throws AccessDeniedBusinessException if ownership verification fails
   */
  public void assertOwnership(final Object entity, final Class<?> entityClass) {
    if (Objects.isNull(entity)) {
      return;
    }
    if (Objects.isNull(entityClass)) {
      return;
    }
    if (!isRowLevelSecurityActive()) {
      return;
    }

    final EntitySecurity annotation = entityClass.getAnnotation(EntitySecurity.class);
    if (Objects.isNull(annotation)) {
      return;
    }
    if (annotation.ownerField().isBlank()) {
      return;
    }

    // resolved via SecurityRuntimeBridge
    final Set<String> roles = maskingHelper.extractUserRoles();
    if (maskingHelper.hasAnyRole(roles, annotation.bypassOwnerRoles())) {
      return;
    }

    final String currentUsername = SecurityRuntimeBridge.getCurrentPrincipal();
    final String recordOwner = extractFieldValue(entity, annotation.ownerField());

    if (!Objects.equals(currentUsername, recordOwner)) {
      throw new AccessDeniedBusinessException(
          SecurityConstant.ERR_ROW_LEVEL_ACCESS_DENIED,
          SecurityConstant.MSG_ROW_LEVEL_ACCESS_DENIED
      );
    }
  }

  /**
   * Extracts field value string from entity instance using reflection.
   *
   * @param entity target entity instance
   * @param fieldName attribute name
   * @return string representation of field value, or empty string if unreadable
   */
  public String extractFieldValue(final Object entity, final String fieldName) {
    try {
      final Field field = findDeclaredField(entity.getClass(), fieldName);
      if (Objects.isNull(field)) {
        return CommonConstant.EMPTY_STRING;
      }
      field.setAccessible(true);
      final Object val = field.get(entity);
      if (Objects.isNull(val)) {
        return CommonConstant.EMPTY_STRING;
      }
      return val.toString();
    } catch (final Exception ex) {
      log.warn(LogConstant.LOG_UNEXPECTED_EXCEPTION, ex.getMessage(), ex);
      return CommonConstant.EMPTY_STRING;
    }
  }

  /**
   * Recursively traverses class hierarchy to find a declared field by name.
   *
   * @param clazz class to inspect
   * @param fieldName target field name
   * @return {@link Field} if found, otherwise {@code null}
   */
  public Field findDeclaredField(final Class<?> clazz, final String fieldName) {
    if (Objects.isNull(clazz)) {
      return null;
    }
    try {
      return clazz.getDeclaredField(fieldName);
    } catch (final NoSuchFieldException ex) {
      return findDeclaredField(clazz.getSuperclass(), fieldName);
    }
  }

  /**
   * Checks whether Row-Level Security feature is enabled globally.
   *
   * @return {@code true} if enabled
   */
  public boolean isRowLevelSecurityActive() {
    if (Objects.isNull(frameworkProperties)) {
      return false;
    }
    if (Objects.isNull(frameworkProperties.getSecurity())) {
      return false;
    }
    return frameworkProperties.getSecurity().isRowLevelSecurityEnabled();
  }

  /**
   * Safely extracts username from active authentication.
   *
   * @param auth active authentication token
   * @return username string or empty string
   */
  public String extractUsername(final Object auth) {
    if (Objects.isNull(auth)) {
      return io.github.natswarchuan.core.bridge.SecurityRuntimeBridge.getCurrentPrincipal();
    }
    final String name = io.github.natswarchuan.common.util.PureJavaBeanAccessorHelper.readStringProperty(auth, "name");
    if (Objects.isNull(name)) {
      return CommonConstant.EMPTY_STRING;
    }
    return name;
  }

  /**
   * Guarantees a non-null {@link DynamicQueryRequestDto} with initialized filters list.
   *
   * @param queryDto incoming query DTO
   * @return valid query DTO
   */
  public DynamicQueryRequestDto ensureQueryDto(final DynamicQueryRequestDto queryDto) {
    if (Objects.isNull(queryDto)) {
      return DynamicQueryRequestDto.builder().filters(new ArrayList<>()).build();
    }
    if (Objects.isNull(queryDto.getFilters())) {
      return queryDto.toBuilder().filters(new ArrayList<>()).build();
    }
    return queryDto;
  }
}
