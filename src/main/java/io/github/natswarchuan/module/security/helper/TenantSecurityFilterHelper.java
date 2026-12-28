package io.github.natswarchuan.module.security.helper;

import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.common.constant.FilterOperatorConstant;
import io.github.natswarchuan.common.constant.LogConstant;
import io.github.natswarchuan.common.dto.DynamicQueryRequestDto;
import io.github.natswarchuan.common.dto.FilterCriteriaDto;
import io.github.natswarchuan.common.util.JpaProxyUnwrapUtil;
import io.github.natswarchuan.common.util.ReflectionMetadataCacheUtil;
import io.github.natswarchuan.core.annotation.AutoComponent;
import io.github.natswarchuan.core.annotation.MultiTenant;
import io.github.natswarchuan.exception.AccessDeniedBusinessException;
import io.github.natswarchuan.module.security.context.TenantContextHolder;
import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

/**
 * Helper enforcing tenant-level data segregation across dynamic controller proxies.
 *
 * <p>Enforces fail-closed tenant verification ({@code HTTP 403}) when {@link TenantContextHolder} is
 * unbound, overwrites tenant fields on writes to prevent spoofing, appends query tenant filters,
 * and asserts tenant ownership on ID-targeted operations against {@link MultiTenant} entities.
 *
 * @author NatswarChuan
 * @version 0.0.3
 * @since 2026-11-07
 */
@Slf4j
@AutoComponent
@RequiredArgsConstructor
public final class TenantSecurityFilterHelper {

  private final FieldSecurityMaskingHelper maskingHelper;

  /**
   * Checks whether the current security principal holds a role allowed to bypass tenant
   * segregation for the given {@link MultiTenant} metadata.
   *
   * @param multiTenant multi-tenant annotation metadata
   * @return {@code true} when active roles match configured bypass roles
   */
  public boolean isBypassTenantAllowed(final MultiTenant multiTenant) {
    final Set<String> roles = maskingHelper.extractUserRoles();
    return maskingHelper.hasAnyBypassRole(roles, multiTenant.bypassTenantRoles());
  }

  /**
   * Fails closed when the supplied entity class carries {@link MultiTenant} segregation, no bypass
   * role matches the current principal, and no tenant identifier is bound in context.
   *
   * @param entityClass target domain entity class
   */
  public void requireActiveTenantIfMultiTenant(final Class<?> entityClass) {
    if (Objects.isNull(entityClass)) {
      return;
    }
    final MultiTenant multiTenant = entityClass.getAnnotation(MultiTenant.class);
    if (Objects.isNull(multiTenant)) {
      return;
    }
    if (isBypassTenantAllowed(multiTenant)) {
      return;
    }
    requireActiveTenantOrThrow(entityClass);
  }

  /**
   * Resolves the bound tenant identifier or fails closed with {@link AccessDeniedBusinessException}
   * when no tenant context is active.
   *
   * @param entityClass target {@link MultiTenant} entity class
   * @return non-blank active tenant identifier
   * @throws AccessDeniedBusinessException if {@link TenantContextHolder} has no active tenant
   */
  public String requireActiveTenantOrThrow(final Class<?> entityClass) {
    if (!TenantContextHolder.isTenantBound()) {
      throw new AccessDeniedBusinessException(
          entityClass.getSimpleName(), LogConstant.OP_ASSERT_TENANT_OWNERSHIP);
    }
    return TenantContextHolder.getTenantId();
  }

  /**
   * Applies tenant-level criteria to a dynamic query request if the entity is {@link MultiTenant}.
   *
   * @param entityClass target entity class
   * @param queryDto query criteria DTO
   * @return modified query DTO scoped to the active tenant
   */
  public DynamicQueryRequestDto applyTenantSecurity(
      final Class<?> entityClass, final DynamicQueryRequestDto queryDto) {
    if (Objects.isNull(entityClass)) {
      return queryDto;
    }
    final MultiTenant multiTenant = entityClass.getAnnotation(MultiTenant.class);
    if (Objects.isNull(multiTenant)) {
      return queryDto;
    }
    if (isBypassTenantAllowed(multiTenant)) {
      return queryDto;
    }
    log.debug(LogConstant.START_METHOD, LogConstant.OP_TENANT_SECURITY);
    final String activeTenant = requireActiveTenantOrThrow(entityClass);
    final FilterCriteriaDto tenantFilter = FilterCriteriaDto.builder()
        .fieldPath(multiTenant.tenantField())
        .operator(FilterOperatorConstant.OP_EQ)
        .rawValue(activeTenant)
        .build();
    final DynamicQueryRequestDto targetDto = ensureQueryDto(queryDto);
    final List<FilterCriteriaDto> filters = new ArrayList<>(targetDto.getFilters());
    filters.add(tenantFilter);
    log.debug(LogConstant.FINISH_METHOD, LogConstant.OP_TENANT_SECURITY);
    return targetDto.toBuilder().filters(filters).build();
  }

  /**
   * Enforces active tenant assignment on a target entity instance if annotated with {@link
   * MultiTenant}, blocking client-supplied tenant spoofing when caller lacks bypass roles.
   *
   * @param <E> entity type
   * @param entity target entity instance
   */
  public <E> void injectTenantId(final E entity) {
    if (Objects.isNull(entity)) {
      return;
    }
    final Class<?> entityClass = JpaProxyUnwrapUtil.resolveRealEntityClass(entity);
    final MultiTenant multiTenant = entityClass.getAnnotation(MultiTenant.class);
    if (Objects.isNull(multiTenant)) {
      return;
    }
    final Field field = findTenantField(entityClass, multiTenant.tenantField());
    if (Objects.isNull(field)) {
      return;
    }
    final Object targetEntity = JpaProxyUnwrapUtil.unwrapIfProxy(entity);
    if (isBypassTenantAllowed(multiTenant)) {
      injectTenantForBypassPrincipal(targetEntity, field);
      return;
    }
    final String activeTenant = requireActiveTenantOrThrow(entityClass);
    writeTenantFieldSafely(targetEntity, field, activeTenant);
  }

  /**
   * Injects bound tenant identifier for bypass principals only when entity tenant field is unset.
   *
   * @param <E> entity type
   * @param entity target entity instance
   * @param field reflected tenant field
   */
  public <E> void injectTenantForBypassPrincipal(final E entity, final Field field) {
    if (!TenantContextHolder.isTenantBound()) {
      return;
    }
    final String existingVal = readTenantFieldValue(entity, field);
    if (existingVal.isEmpty()) {
      writeTenantFieldSafely(entity, field, TenantContextHolder.getTenantId());
    }
  }

  /**
   * Verifies that an existing entity record belongs to the caller's active tenant unless the
   * caller holds a configured bypass role.
   *
   * @param <E> entity type
   * @param rawEntity retrieved entity instance
   * @param rawEntityClass managed domain entity class
   * @throws AccessDeniedBusinessException on missing tenant context or cross-tenant IDOR mismatch
   */
  public <E> void assertTenantOwnership(final E rawEntity, final Class<?> rawEntityClass) {
    if (Objects.isNull(rawEntity)) {
      return;
    }
    final Class<?> entityClass = resolveEffectiveClass(rawEntityClass, rawEntity);
    if (Objects.isNull(entityClass)) {
      return;
    }
    final Object entity = JpaProxyUnwrapUtil.unwrapIfProxy(rawEntity);
    final MultiTenant multiTenant = entityClass.getAnnotation(MultiTenant.class);
    if (Objects.isNull(multiTenant)) {
      return;
    }
    if (isBypassTenantAllowed(multiTenant)) {
      return;
    }
    log.debug(LogConstant.START_METHOD, LogConstant.OP_ASSERT_TENANT_OWNERSHIP);
    final String activeTenant = requireActiveTenantOrThrow(entityClass);
    final Field field = findTenantField(entityClass, multiTenant.tenantField());
    if (Objects.isNull(field)) {
      throw new AccessDeniedBusinessException(
          entityClass.getSimpleName(), LogConstant.OP_ASSERT_TENANT_OWNERSHIP);
    }
    final String recordTenant = readTenantFieldValue(entity, field);
    if (!Objects.equals(recordTenant, activeTenant)) {
      throw new AccessDeniedBusinessException(
          entityClass.getSimpleName(), LogConstant.OP_ASSERT_TENANT_OWNERSHIP);
    }
    log.debug(LogConstant.FINISH_METHOD, LogConstant.OP_ASSERT_TENANT_OWNERSHIP);
  }

  /** Resolves the real persistent class behind a Hibernate proxy. */
  public Class<?> resolveEffectiveClass(final Class<?> rawClass, final Object rawEntity) {
    if (JpaProxyUnwrapUtil.isProxyClass(rawClass)) {
      return JpaProxyUnwrapUtil.resolveRealEntityClass(rawEntity);
    }
    if (Objects.nonNull(rawClass)) {
      return rawClass;
    }
    return JpaProxyUnwrapUtil.resolveRealEntityClass(rawEntity);
  }

  /**
   * Reads tenant attribute value as string from entity instance safely.
   *
   * @param <E> entity type
   * @param entity target entity
   * @param field reflected tenant field
   * @return stringified tenant value or empty string
   */
  public <E> String readTenantFieldValue(final E entity, final Field field) {
    try {
      field.trySetAccessible();
      return Objects.toString(field.get(entity), CommonConstant.EMPTY_STRING);
    } catch (final Exception ex) {
      log.warn(
          CommonConstant.STR_FAILED_TO_INJECT_TENANT_ID_ON_ENTITY,
          entity.getClass().getSimpleName(),
          ex.getMessage(),
          ex);
      return CommonConstant.EMPTY_STRING;
    }
  }

  /**
   * Writes the tenant value into the entity field, failing closed on reflection/type mismatch so
   * attacker-supplied tenant identifiers can never remain intact silently.
   *
   * @param <E> entity type
   * @param entity target entity instance
   * @param field reflected tenant field
   * @param tenantId resolved tenant identifier
   */
  public <E> void writeTenantFieldSafely(
      final E entity, final Field field, final String tenantId) {
    try {
      field.trySetAccessible();
      field.set(entity, tenantId);
    } catch (final Exception ex) {
      log.warn(
          CommonConstant.STR_FAILED_TO_INJECT_TENANT_ID_ON_ENTITY,
          entity.getClass().getSimpleName(),
          ex.getMessage(),
          ex);
      throw new AccessDeniedBusinessException(
          entity.getClass().getSimpleName(), LogConstant.OP_TENANT_SECURITY);
    }
  }

  /**
   * Safely discovers field by name including inherited fields.
   *
   * @param clazz class type
   * @param fieldName property name
   * @return field reflection object, or {@code null}
   */
  public Field findTenantField(final Class<?> clazz, final String fieldName) {
    return ReflectionMetadataCacheUtil.resolveFieldByName(clazz, fieldName);
  }

  /**
   * Ensures query DTO is non-null.
   *
   * @param queryDto incoming query DTO
   * @return non-null query DTO
   */
  public DynamicQueryRequestDto ensureQueryDto(final DynamicQueryRequestDto queryDto) {
    if (Objects.nonNull(queryDto)) {
      return queryDto;
    }
    return DynamicQueryRequestDto.builder().filters(new ArrayList<>()).build();
  }
}
