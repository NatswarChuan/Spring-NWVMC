package io.github.natswarchuan.common.util;

import io.github.natswarchuan.common.constant.ApiEndpointConstant;
import io.github.natswarchuan.common.constant.BridgeConstant;
import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.common.constant.FilterOperatorConstant;
import io.github.natswarchuan.common.constant.LogConstant;
import io.github.natswarchuan.common.dto.DynamicQueryRequestDto;
import io.github.natswarchuan.common.dto.EntityHealthStatusDto;
import io.github.natswarchuan.common.dto.FilterCriteriaDto;
import io.github.natswarchuan.common.response.ApiResponse;
import io.github.natswarchuan.core.annotation.MultiTenant;
import io.github.natswarchuan.core.proxy.helper.ProxyInvocationDependenciesHelper;
import io.github.natswarchuan.exception.AccessDeniedBusinessException;
import io.github.natswarchuan.module.event.annotation.PublishCloudEvent;
import jakarta.servlet.http.HttpServletRequest;
import java.lang.reflect.Method;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;

/**
 * Pure Java utility handling context resolution, health reporting, projection, tenant/RLS security
 * enforcement, and parameter map coercion for dynamic controller dispatchers.
 *
 * @author NatswarChuan
 * @version 0.0.3
 * @since 2026-11-14
 */
public final class ControllerProxyContextUtil {

  private ControllerProxyContextUtil() {
    throw new UnsupportedOperationException(CommonConstant.MSG_UTILITY_CLASS);
  }

  /**
   * Applies GraphQL-style field projection to paged, list, or single-entity responses when
   * projection helper is configured.
   *
   * @param deps bundled dependencies
   * @param response target API response envelope
   * @param requestedFields requested field paths
   */
  public static void applyProjectionIfPresent(
      final ProxyInvocationDependenciesHelper deps,
      final ApiResponse<?> response,
      final List<String> requestedFields) {
    if (Objects.isNull(deps.getSchemaProjectionHelper())) {
      return;
    }
    deps.getSchemaProjectionHelper().applyProjection(response, requestedFields);
  }

  /** Extracts requested {@code ?expand=} relation names from the current servlet request. */
  public static List<String> extractRequestedExpandFromRequest(
      final ProxyInvocationDependenciesHelper deps) {
    return extractCommaSeparatedQueryParam(deps, ApiEndpointConstant.PARAM_EXPAND);
  }

  /** Applies sparse field projection on single-entity GET responses when {@code ?fields=} is passed. */
  public static void applySingleEntityProjectionFromRequest(
      final ProxyInvocationDependenciesHelper deps, final ApiResponse<?> response) {
    final List<String> fields = extractCommaSeparatedQueryParam(deps, ApiEndpointConstant.PARAM_FIELDS);
    if (!fields.isEmpty()) {
      applyProjectionIfPresent(deps, response, fields);
    }
  }

  /** Extracts and splits a comma-separated query parameter from the active HTTP request. */
  public static List<String> extractCommaSeparatedQueryParam(
      final ProxyInvocationDependenciesHelper deps, final String paramName) {
    final HttpServletRequest request = resolveHttpServletRequest(null);
    if (Objects.isNull(request)) {
      return Collections.emptyList();
    }
    final String rawValue = request.getParameter(paramName);
    if (Objects.isNull(rawValue)) {
      return Collections.emptyList();
    }
    if (rawValue.isBlank()) {
      return Collections.emptyList();
    }
    return deps.getQueryParserHelper().parseCommaSeparatedList(rawValue);
  }

  /** Applies both Row-Level Security and Multi-Tenant criteria filters to a dynamic query request. */
  public static DynamicQueryRequestDto applyRlsAndTenantSecurity(
      final Class<?> entityClass,
      final DynamicQueryRequestDto queryDto,
      final ProxyInvocationDependenciesHelper deps) {
    DynamicQueryRequestDto secured = queryDto;
    if (Objects.nonNull(deps.getRowLevelSecurityFilterHelper())) {
      secured = deps.getRowLevelSecurityFilterHelper().applyRowLevelSecurity(entityClass, secured);
    }
    return applyTenantFilterIfPresent(entityClass, secured, deps);
  }

  /** Applies multi-tenant criteria filter to query if multi-tenancy helper is active. */
  public static DynamicQueryRequestDto applyTenantFilterIfPresent(
      final Class<?> entityClass,
      final DynamicQueryRequestDto queryDto,
      final ProxyInvocationDependenciesHelper deps) {
    if (Objects.nonNull(deps.getTenantSecurityFilterHelper())) {
      return deps.getTenantSecurityFilterHelper().applyTenantSecurity(entityClass, queryDto);
    }
    return queryDto;
  }

  /** Enforces row ownership and multi-tenant ownership assertions on an already loaded entity. */
  public static <E> void assertRecordSecurityIfPresent(
      final E entity, final Class<?> entityClass, final ProxyInvocationDependenciesHelper deps) {
    if (Objects.nonNull(deps.getRowLevelSecurityFilterHelper())) {
      deps.getRowLevelSecurityFilterHelper().assertOwnership(entity, entityClass);
    }
    if (Objects.nonNull(deps.getTenantSecurityFilterHelper())) {
      deps.getTenantSecurityFilterHelper().assertTenantOwnership(entity, entityClass);
    }
  }

  /**
   * Determines whether {@code entityClass} carries the {@link MultiTenant} isolation annotation.
   *
   * @param entityClass domain entity class
   * @return {@code true} when annotated with {@link MultiTenant}
   */
  public static boolean isMultiTenantEntity(final Class<?> entityClass) {
    if (Objects.isNull(entityClass)) {
      return false;
    }
    return entityClass.isAnnotationPresent(MultiTenant.class);
  }

  /**
   * Verifies whether RLS or {@link MultiTenant} segregation requires pre-mutation checks.
   *
   * @param entityClass domain entity class
   * @param deps proxy runtime dependencies
   * @return {@code true} when record security checks apply
   */
  public static boolean isRecordSecurityCheckRequired(
      final Class<?> entityClass, final ProxyInvocationDependenciesHelper deps) {
    if (isMultiTenantEntity(entityClass)) {
      return true;
    }
    if (Objects.isNull(deps.getRowLevelSecurityFilterHelper())) {
      return false;
    }
    return deps.getRowLevelSecurityFilterHelper().isRowLevelSecurityActive();
  }

  /** Verifies ownership for an ID-targeted active record before mutating it. */
  public static <E> void assertExistingRecordOwnership(
      final Class<E> entityClass, final UUID targetId, final ProxyInvocationDependenciesHelper deps) {
    if (!isRecordSecurityCheckRequired(entityClass, deps)) {
      return;
    }
    final E existing = deps.getCrudService().findById(entityClass, targetId);
    assertRecordSecurityIfPresent(existing, entityClass, deps);
  }

  /** Verifies tenant and row-level ownership of a soft-deleted record before restoration. */
  public static <E> void assertDeletedRecordOwnership(
      final Class<E> entityClass, final UUID targetId, final ProxyInvocationDependenciesHelper deps) {
    if (!isRecordSecurityCheckRequired(entityClass, deps)) {
      return;
    }
    final List<FilterCriteriaDto> baseFilters = new ArrayList<>();
    baseFilters.add(FilterCriteriaDto.builder()
        .fieldPath(CommonConstant.FIELD_ID).operator(FilterOperatorConstant.OP_EQ)
        .rawValue(targetId.toString()).build());
    baseFilters.add(FilterCriteriaDto.builder()
        .fieldPath(CommonConstant.FIELD_DELETED).operator(FilterOperatorConstant.OP_EQ)
        .rawValue(Boolean.TRUE.toString()).build());
    final DynamicQueryRequestDto unscopedQuery =
        DynamicQueryRequestDto.builder().filters(baseFilters).size(CommonConstant.ONE).build();
    final long unscopedCount = deps.getCrudService().countMatching(entityClass, unscopedQuery);
    if (unscopedCount <= CommonConstant.ZERO_LONG) {
      return;
    }
    final DynamicQueryRequestDto scopedQuery =
        applyRlsAndTenantSecurity(entityClass, unscopedQuery, deps);
    final long scopedCount = deps.getCrudService().countMatching(entityClass, scopedQuery);
    if (scopedCount <= CommonConstant.ZERO_LONG) {
      throw new AccessDeniedBusinessException(
          entityClass.getSimpleName(), LogConstant.OP_ASSERT_TENANT_OWNERSHIP);
    }
  }

  /** Enforces active tenant injection on every entity in a batch payload when multi-tenancy applies. */
  public static <E> void injectTenantIdForListIfPresent(
      final ProxyInvocationDependenciesHelper deps, final List<E> entities) {
    if (Objects.isNull(deps.getTenantSecurityFilterHelper())) {
      return;
    }
    if (Objects.isNull(entities)) {
      return;
    }
    for (final E entity : entities) {
      deps.getTenantSecurityFilterHelper().injectTenantId(entity);
    }
  }

  /** Builds an {@link EntityHealthStatusDto} describing runtime operational health and count. */
  public static EntityHealthStatusDto buildEntityHealth(
      final Class<?> entityClass, final ProxyInvocationDependenciesHelper deps) {
    final DynamicQueryRequestDto countQuery = deps.getQueryParserHelper()
        .parseQueryRequest(CommonConstant.ZERO, CommonConstant.ONE, Map.of());
    long count = CommonConstant.ZERO;
    try {
      count = deps.getCrudService().countMatching(entityClass, countQuery);
    } catch (final Exception ex) {
      count = -1L;
    }
    final boolean hasCloudEvent = Objects.nonNull(entityClass.getAnnotation(PublishCloudEvent.class));
    return EntityHealthStatusDto.builder()
        .entityName(entityClass.getSimpleName())
        .basePath(CommonConstant.SLASH_SEPARATOR + entityClass.getSimpleName().toLowerCase())
        .status(CommonConstant.STATUS_ACTIVE).totalRecords(count)
        .virtualThreadsEnabled(true).cacheEnabled(true).cloudEventsEnabled(hasCloudEvent)
        .activeCustomizersCount(CommonConstant.SEVEN).timestamp(Instant.now()).build();
  }

  /** Resolves the current {@link HttpServletRequest} safely from argument or cached reflection. */
  public static HttpServletRequest resolveHttpServletRequest(final Object rawArg) {
    if (rawArg instanceof HttpServletRequest servletRequest) {
      return servletRequest;
    }
    try {
      final Class<?> rchClass =
          ReflectionMetadataCacheUtil.resolveClass(BridgeConstant.CLASS_REQUEST_CONTEXT_HOLDER);
      final Method getAttrsMethod = ReflectionMetadataCacheUtil.resolveMethod(
          rchClass, CommonConstant.STR_GET_REQUEST_ATTRIBUTES);
      if (Objects.isNull(getAttrsMethod)) {
        return null;
      }
      final Object attrs = getAttrsMethod.invoke(null);
      if (Objects.isNull(attrs)) {
        return null;
      }
      final Method getReqMethod = ReflectionMetadataCacheUtil.resolveMethod(
          attrs.getClass(), CommonConstant.STR_GET_REQUEST);
      if (Objects.isNull(getReqMethod)) {
        return null;
      }
      final Object req = getReqMethod.invoke(attrs);
      if (req instanceof HttpServletRequest servletRequest) {
        return servletRequest;
      }
    } catch (final Exception ignored) {
      return null;
    }
    return null;
  }

  /** Coerces raw argument to query parameters map. */
  public static Map<String, String> coerceToQueryParamMap(final Object rawArg) {
    if (!(rawArg instanceof Map<?, ?> map)) {
      return Collections.emptyMap();
    }
    final Map<String, String> result = new HashMap<>();
    for (final Map.Entry<?, ?> entry : map.entrySet()) {
      putNonNullKeyEntry(result, entry);
    }
    return result;
  }

  /** Adds a single map entry with stringified value when key is non-null. */
  public static void putNonNullKeyEntry(
      final Map<String, String> target, final Map.Entry<?, ?> entry) {
    if (Objects.isNull(entry.getKey())) {
      return;
    }
    final String key = String.valueOf(entry.getKey());
    final Object val = entry.getValue();
    if (Objects.nonNull(val)) {
      target.put(key, String.valueOf(val));
      return;
    }
    target.put(key, CommonConstant.EMPTY_STRING);
  }

  /** Extracts the second argument as a query parameter map if present. */
  @SuppressWarnings(CommonConstant.SUPPRESS_UNCHECKED)
  public static <A> Map<String, String> extractSecondArgMapOrEmpty(final A[] args) {
    if (args.length <= CommonConstant.ONE) {
      return Collections.emptyMap();
    }
    if (args[CommonConstant.ONE] instanceof Map<?, ?> map) {
      return (Map<String, String>) map;
    }
    return Collections.emptyMap();
  }
}
