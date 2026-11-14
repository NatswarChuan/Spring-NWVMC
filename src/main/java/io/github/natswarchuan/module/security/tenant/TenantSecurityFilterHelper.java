package io.github.natswarchuan.module.security.tenant;

import io.github.natswarchuan.common.constant.FilterOperatorConstant;
import io.github.natswarchuan.common.dto.DynamicQueryRequestDto;
import io.github.natswarchuan.common.dto.FilterCriteriaDto;
import io.github.natswarchuan.core.annotation.MultiTenant;
import io.github.natswarchuan.module.security.helper.FieldSecurityMaskingHelper;
import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import io.github.natswarchuan.core.annotation.AutoComponent;
import io.github.natswarchuan.core.bridge.SecurityRuntimeBridge;

/**
 * Helper enforcing tenant-level data segregation across dynamic controller proxies.
 *
 * <p>Injects tenant criteria filters into dynamic queries and injects active tenant
 * identifiers into newly created or updated entities automatically.
 *
 * @author NatswarChuan
 * @version 0.0.1
 * @since 2026-11-07
 */
@Slf4j
@AutoComponent
@RequiredArgsConstructor
public final class TenantSecurityFilterHelper {

  private final FieldSecurityMaskingHelper maskingHelper;

  /**
   * Applies tenant-level criteria to a dynamic query request if the entity is {@link MultiTenant}.
   *
   * @param entityClass target entity class
   * @param queryDto query criteria DTO
   * @return modified query DTO scoped to the active tenant
   */
  public DynamicQueryRequestDto applyTenantSecurity(
      final Class<?> entityClass,
      final DynamicQueryRequestDto queryDto) {
    if (Objects.isNull(entityClass)) {
      return queryDto;
    }
    final MultiTenant multiTenant = entityClass.getAnnotation(MultiTenant.class);
    if (Objects.isNull(multiTenant)) {
      return queryDto;
    }

    // resolved via SecurityRuntimeBridge
    final Set<String> roles = maskingHelper.extractUserRoles();
    if (maskingHelper.hasAnyRole(roles, multiTenant.bypassTenantRoles())) {
      return queryDto;
    }

    final String activeTenant = TenantContextHolder.getTenantId();
    final FilterCriteriaDto tenantFilter = FilterCriteriaDto.builder()
        .fieldPath(multiTenant.tenantField())
        .operator(FilterOperatorConstant.OP_EQ)
        .rawValue(activeTenant)
        .build();

    final DynamicQueryRequestDto targetDto = ensureQueryDto(queryDto);
    final List<FilterCriteriaDto> filters = new ArrayList<>(targetDto.getFilters());
    filters.add(tenantFilter);

    return targetDto.toBuilder()
        .filters(filters)
        .build();
  }

  /**
   * Automatically sets active tenantId on a target entity instance if annotated with {@link MultiTenant}.
   *
   * @param entity target entity instance
   */
  public void injectTenantId(final Object entity) {
    if (Objects.isNull(entity)) {
      return;
    }
    final MultiTenant multiTenant = entity.getClass().getAnnotation(MultiTenant.class);
    if (Objects.isNull(multiTenant)) {
      return;
    }

    try {
      final Field field = findTenantField(entity.getClass(), multiTenant.tenantField());
      if (Objects.nonNull(field)) {
        field.setAccessible(true);
        final Object existingVal = field.get(entity);
        if (Objects.isNull(existingVal)) {
          field.set(entity, TenantContextHolder.getTenantId());
        }
      }
    } catch (final Exception ex) {
      log.warn("Failed to inject tenantId on entity {}: {}", entity.getClass().getSimpleName(), ex.getMessage());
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
    Class<?> current = clazz;
    while (Objects.nonNull(current)) {
      if (Objects.equals(current, Object.class)) {
        break;
      }
      try {
        return current.getDeclaredField(fieldName);
      } catch (final NoSuchFieldException ex) {
        current = current.getSuperclass();
      }
    }
    return null;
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
    return DynamicQueryRequestDto.builder()
        .filters(new ArrayList<>())
        .build();
  }
}

