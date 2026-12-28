package io.github.natswarchuan.module.security.helper;

import io.github.natswarchuan.common.constant.BridgeConstant;
import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.common.constant.FilterOperatorConstant;
import io.github.natswarchuan.common.constant.LogConstant;
import io.github.natswarchuan.common.constant.SecurityConstant;
import io.github.natswarchuan.common.util.JpaProxyUnwrapUtil;
import io.github.natswarchuan.common.util.ReflectionMetadataCacheUtil;
import io.github.natswarchuan.config.properties.ControllerToApiProperties;
import io.github.natswarchuan.common.dto.DynamicQueryRequestDto;
import io.github.natswarchuan.common.dto.FilterCriteriaDto;
import io.github.natswarchuan.exception.AccessDeniedBusinessException;
import io.github.natswarchuan.exception.UnauthorizedBusinessException;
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

    if (isBypassCallerPresent(annotation.bypassOwnerRoles())) {
      return queryDto;
    }

    final String currentUsername = SecurityRuntimeBridge.getCurrentPrincipal();
    assertCallerPrincipalPresent(currentUsername);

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
    final Class<?> effectiveClass = resolveEffectiveRlsClass(entityClass, entity);
    if (Objects.isNull(effectiveClass)) {
      return;
    }
    if (!isRowLevelSecurityActive()) {
      return;
    }

    final EntitySecurity annotation = effectiveClass.getAnnotation(EntitySecurity.class);
    if (Objects.isNull(annotation)) {
      return;
    }
    if (annotation.ownerField().isBlank()) {
      return;
    }

    if (isBypassCallerPresent(annotation.bypassOwnerRoles())) {
      return;
    }

    final Object unwrapped = JpaProxyUnwrapUtil.unwrapIfProxy(entity);
    final String currentUsername = SecurityRuntimeBridge.getCurrentPrincipal();
    assertCallerPrincipalPresent(currentUsername);
    final String recordOwner = extractFieldValue(unwrapped, annotation.ownerField());
    if (recordOwner.isBlank()) {
      throw new AccessDeniedBusinessException(
          SecurityConstant.ERR_ROW_LEVEL_ACCESS_DENIED,
          SecurityConstant.MSG_ROW_LEVEL_ACCESS_DENIED);
    }

    if (!Objects.equals(currentUsername, recordOwner)) {
      throw new AccessDeniedBusinessException(
          SecurityConstant.ERR_ROW_LEVEL_ACCESS_DENIED,
          SecurityConstant.MSG_ROW_LEVEL_ACCESS_DENIED);
    }
  }

  /** Resolves real persistent class behind a Hibernate proxy without initializing it. */
  public Class<?> resolveEffectiveRlsClass(final Class<?> rawClass, final Object rawEntity) {
    if (JpaProxyUnwrapUtil.isProxyClass(rawClass)) {
      return JpaProxyUnwrapUtil.resolveRealEntityClass(rawEntity);
    }
    if (Objects.nonNull(rawClass)) {
      return rawClass;
    }
    return JpaProxyUnwrapUtil.resolveRealEntityClass(rawEntity);
  }

  /**
   * Checks safely without throwing NPE whether the active security principal holds any bypass role.
   *
   * @param bypassRoles configured bypass roles declared on {@link EntitySecurity}
   * @return {@code true} when caller holds an explicit bypass role
   */
  public boolean isBypassCallerPresent(final String[] bypassRoles) {
    if (Objects.isNull(bypassRoles)) {
      return false;
    }
    if (bypassRoles.length == CommonConstant.ZERO) {
      return false;
    }
    if (Objects.nonNull(this.maskingHelper)) {
      final Set<String> roles = this.maskingHelper.extractUserRoles();
      return this.maskingHelper.hasAnyBypassRole(roles, bypassRoles);
    }
    final List<String> fallbackRoles = SecurityRuntimeBridge.getCurrentAuthorities();
    for (final String bypassRole : bypassRoles) {
      if (fallbackRoles.contains(bypassRole)) {
        return true;
      }
    }
    return false;
  }

  /**
   * Fails closed when an unauthenticated or empty-principal caller triggers Row-Level Security.
   *
   * @param currentUsername resolved active security principal name
   */
  public void assertCallerPrincipalPresent(final String currentUsername) {
    if (!SecurityRuntimeBridge.isAuthenticated()) {
      throw new UnauthorizedBusinessException(SecurityConstant.MSG_UNAUTHORIZED);
    }
    if (Objects.isNull(currentUsername)) {
      throw new AccessDeniedBusinessException(
          SecurityConstant.ERR_ROW_LEVEL_ACCESS_DENIED,
          SecurityConstant.MSG_ROW_LEVEL_ACCESS_DENIED);
    }
    if (currentUsername.isBlank()) {
      throw new AccessDeniedBusinessException(
          SecurityConstant.ERR_ROW_LEVEL_ACCESS_DENIED,
          SecurityConstant.MSG_ROW_LEVEL_ACCESS_DENIED);
    }
    if (BridgeConstant.ANONYMOUS_PRINCIPAL.equalsIgnoreCase(currentUsername)) {
      throw new AccessDeniedBusinessException(
          SecurityConstant.ERR_ROW_LEVEL_ACCESS_DENIED,
          SecurityConstant.MSG_ROW_LEVEL_ACCESS_DENIED);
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
    return ReflectionMetadataCacheUtil.resolveFieldByName(clazz, fieldName);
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
    final String name = io.github.natswarchuan.common.util.PureJavaBeanAccessorUtil.readStringProperty(auth, CommonConstant.STR_NAME);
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
