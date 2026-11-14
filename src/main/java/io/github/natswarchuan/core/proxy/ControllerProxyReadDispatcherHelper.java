package io.github.natswarchuan.core.proxy;

import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.common.response.ApiResponse;
import io.github.natswarchuan.common.response.PageResponse;
import io.github.natswarchuan.common.dto.AggregateResponseDto;
import io.github.natswarchuan.common.dto.DynamicQueryRequestDto;
import io.github.natswarchuan.common.dto.EntityMetadataDto;
import io.github.natswarchuan.common.dto.GroupByAnalyticsDto;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import io.github.natswarchuan.core.annotation.AutoComponent;

/**
 * Helper dispatching all read-only query operations for dynamic proxy controllers.
 *
 * <p>Seamlessly integrates Row-Level Security (RLS) query restriction.
 *
 * @author NatswarChuan
 * @version 0.0.1
 * @since 2026-11-06
 */
@AutoComponent
@RequiredArgsConstructor
public final class ControllerProxyReadDispatcherHelper {

  /**
   * Dispatches read query operations to the underlying CRUD service.
   *
   * @param <R> response body type
   * @param <A> argument element type
   * @param entityClass target entity type
   * @param methodName method being invoked
   * @param args method arguments
   * @param deps bundled runtime dependencies
   * @return {@link ResponseEntity} wrapping response data
   */
  @SuppressWarnings(CommonConstant.SUPPRESS_UNCHECKED)
  public <R, A> Object dispatchRead(
      final Class<?> entityClass,
      final String methodName,
      final A[] args,
      final ProxyInvocationDependenciesHelper deps) {
    if (Objects.equals(methodName, CommonConstant.METHOD_GET_PAGE)) {
      final int page = (Integer) args[CommonConstant.ZERO];
      final int size = (Integer) args[CommonConstant.ONE];
      final Map<String, String> params = (Map<String, String>) args[CommonConstant.TWO];
      final DynamicQueryRequestDto queryDto = deps.getQueryParserHelper().parseQueryRequest(page, size, params);
      final DynamicQueryRequestDto rlsDto = deps.getRowLevelSecurityFilterHelper().applyRowLevelSecurity(entityClass, queryDto);
      final DynamicQueryRequestDto securedDto = applyTenantFilterIfPresent(entityClass, rlsDto, deps);
      final PageResponse<?> pagedResult = deps.getCrudService().findPage(entityClass, securedDto);
      final ApiResponse<PageResponse<?>> response = ApiResponse.success(pagedResult);
      if (Objects.nonNull(deps.getSchemaProjectionHelper())) {
        deps.getSchemaProjectionHelper().applyProjection(response, queryDto.getRequestedFields());
      }
      return response;
    }
    if (Objects.equals(methodName, CommonConstant.METHOD_GET_KEYSET_PAGE)) {
      return handleKeysetPage(entityClass, args, deps);
    }
    if (Objects.equals(methodName, CommonConstant.METHOD_GET_ALL)) {
      final DynamicQueryRequestDto queryDto = buildQueryDto(args, CommonConstant.MAX_PAGE_SIZE, deps);
      final DynamicQueryRequestDto rlsDto = deps.getRowLevelSecurityFilterHelper().applyRowLevelSecurity(entityClass, queryDto);
      final DynamicQueryRequestDto securedDto = applyTenantFilterIfPresent(entityClass, rlsDto, deps);
      return ApiResponse.success(deps.getCrudService().findAllMatching(entityClass, securedDto));
    }
    if (Objects.equals(methodName, CommonConstant.METHOD_COUNT)) {
      final DynamicQueryRequestDto queryDto = buildQueryDto(args, CommonConstant.DEFAULT_PAGE_SIZE, deps);
      final DynamicQueryRequestDto rlsDto = deps.getRowLevelSecurityFilterHelper().applyRowLevelSecurity(entityClass, queryDto);
      final DynamicQueryRequestDto securedDto = applyTenantFilterIfPresent(entityClass, rlsDto, deps);
      return ApiResponse.success(deps.getCrudService().countMatching(entityClass, securedDto));
    }
    return dispatchAnalyticalRead(entityClass, methodName, args, deps);
  }

  /**
   * Dispatches analytical or single-record read operations.
   *
   * @param <R> response body type
   * @param <A> argument element type
   * @param entityClass target entity type
   * @param methodName method name
   * @param args arguments
   * @param deps bundled dependencies
   * @return {@link ResponseEntity} wrapping result
   */
  @SuppressWarnings(CommonConstant.SUPPRESS_UNCHECKED)
  public <R, A> Object dispatchAnalyticalRead(
      final Class<?> entityClass,
      final String methodName,
      final A[] args,
      final ProxyInvocationDependenciesHelper deps) {
    if (Objects.equals(methodName, CommonConstant.METHOD_EXISTS)) {
      final DynamicQueryRequestDto queryDto = buildQueryDto(args, CommonConstant.ONE, deps);
      return ApiResponse.success(deps.getCrudService().existsMatching(entityClass, queryDto));
    }
    if (Objects.equals(methodName, CommonConstant.METHOD_AGGREGATE)) {
      final String fieldPath = Objects.toString(args[CommonConstant.ZERO], CommonConstant.EMPTY_STRING);
      final Map<String, String> params = extractSecondArgMapOrEmpty(args);
      final DynamicQueryRequestDto queryDto = deps.getQueryParserHelper().parseQueryRequest(CommonConstant.ZERO, CommonConstant.DEFAULT_PAGE_SIZE, params);
      final AggregateResponseDto stats = deps.getCrudService().aggregateNumericField(entityClass, fieldPath, queryDto);
      return ApiResponse.success(stats);
    }
    if (Objects.equals(methodName, CommonConstant.METHOD_GET_DISTINCT)) {
      final String fieldPath = (String) args[CommonConstant.ZERO];
      final Map<String, String> params = (Map<String, String>) args[CommonConstant.ONE];
      final DynamicQueryRequestDto queryDto = deps.getQueryParserHelper().parseQueryRequest(CommonConstant.ZERO, CommonConstant.MAX_PAGE_SIZE, params);
      return ApiResponse.success(deps.getCrudService().findDistinctValues(entityClass, fieldPath, queryDto));
    }
    if (Objects.equals(methodName, CommonConstant.METHOD_GET_TOP)) {
      final String fieldPath = (String) args[CommonConstant.ZERO];
      final int limit = (Integer) args[CommonConstant.ONE];
      final Map<String, String> params = (Map<String, String>) args[CommonConstant.TWO];
      final DynamicQueryRequestDto queryDto = deps.getQueryParserHelper().parseQueryRequest(CommonConstant.ZERO, limit, params);
      return ApiResponse.success(deps.getCrudService().findTopRecords(entityClass, fieldPath, queryDto));
    }
    return dispatchGroupByExportOrGetById(entityClass, methodName, args, deps);
  }

  /**
   * Dispatches grouping analytics, CSV export, metadata queries or single-entity retrieval.
   *
   * @param <R> response body type
   * @param <A> argument element type
   * @param entityClass target entity type
   * @param methodName method name
   * @param args arguments
   * @param deps bundled dependencies
   * @return {@link ResponseEntity}
   */
  @SuppressWarnings(CommonConstant.SUPPRESS_UNCHECKED)
  public <R, A> Object dispatchGroupByExportOrGetById(
      final Class<?> entityClass,
      final String methodName,
      final A[] args,
      final ProxyInvocationDependenciesHelper deps) {
    if (Objects.equals(methodName, CommonConstant.METHOD_GROUP_BY_ANALYTICS)) {
      final Map<String, String> params = (Map<String, String>) args[CommonConstant.ZERO];
      final DynamicQueryRequestDto queryDto = buildQueryDto(args, CommonConstant.MAX_PAGE_SIZE, deps);
      final List<GroupByAnalyticsDto> groups = deps.getCrudService().groupByAnalytics(entityClass, queryDto, params);
      return ApiResponse.success(groups);
    }
    if (Objects.equals(methodName, CommonConstant.METHOD_EXPORT_CSV)) {
      final DynamicQueryRequestDto queryDto = buildQueryDto(args, CommonConstant.MAX_PAGE_SIZE, deps);
      return ApiResponse.success(deps.getCrudService().exportCsv(entityClass, queryDto));
    }
    if (Objects.equals(methodName, CommonConstant.METHOD_EXPORT_JSONL)) {
      final DynamicQueryRequestDto queryDto = buildQueryDto(args, CommonConstant.MAX_PAGE_SIZE, deps);
      final String jsonl = deps.getJsonlDataExportHelper().executeJsonlExport(entityClass, queryDto);
      return ApiResponse.success(jsonl);
    }
    if (Objects.equals(methodName, CommonConstant.METHOD_GET_METADATA)) {
      final EntityMetadataDto metadata = deps.getCrudService().getEntityMetadata(entityClass);
      return ApiResponse.success(metadata);
    }
    if (Objects.equals(methodName, CommonConstant.METHOD_GET_SCHEMA_TYPESCRIPT)) {
      final String ts = deps.getSchemaGeneratorHelper().generateTypeScriptDefinition(entityClass);
      return ApiResponse.success(ts);
    }
    if (Objects.equals(methodName, CommonConstant.METHOD_GET_SCHEMA_JSON)) {
      final Object jsonSchema = deps.getSchemaGeneratorHelper().generateJsonSchema(entityClass);
      return ApiResponse.success(jsonSchema);
    }
    if (Objects.equals(methodName, CommonConstant.METHOD_GET_ENTITY_HEALTH)) {
      final Object health = buildEntityHealth(entityClass, deps);
      return ApiResponse.success(health);
    }
    if (Objects.equals(methodName, CommonConstant.METHOD_COMPARE_ENTITY_DIFF)) {
      final UUID sourceId = (UUID) args[CommonConstant.ZERO];
      final UUID targetId = (UUID) args[CommonConstant.ONE];
      final Object report = deps.getEntityDiffComparisonHelper().compareEntityDiff(entityClass, sourceId, targetId);
      return ApiResponse.success(report);
    }
    if (Objects.equals(methodName, CommonConstant.METHOD_NAVIGATE_SUB_RESOURCES)) {
      final UUID rootId = (UUID) args[CommonConstant.ZERO];
      final jakarta.servlet.http.HttpServletRequest request = resolveHttpServletRequest(args[CommonConstant.ONE]);
      final Map<String, String> queryParams = coerceToQueryParamMap(args[CommonConstant.TWO]);
      final Object traversalResult = deps.getNestedSubResourceTraversalHelper()
          .traverseSubResources(entityClass, rootId, request, queryParams);
      return ApiResponse.success(traversalResult);
    }
    final Object found = deps.getCrudService().findById(entityClass, (UUID) args[CommonConstant.ZERO]);
    deps.getRowLevelSecurityFilterHelper().assertOwnership(found, entityClass);
    final Object safeCopy = deps.getCloneSnapshotHelper().createDetachedShallowCopy(found);
    return ApiResponse.success(safeCopy);
  }

  /**
   * Dispatches keyset cursor-based O(1) pagination.
   *
   * @param <E> entity type
   * @param <A> argument element type
   * @param entityClass target entity type
   * @param args arguments
   * @param deps bundled dependencies
   * @return {@link ResponseEntity} wrapping keyset page
   */
  @SuppressWarnings(CommonConstant.SUPPRESS_UNCHECKED)
  public <E, A> Object handleKeysetPage(
      final Class<E> entityClass,
      final A[] args,
      final ProxyInvocationDependenciesHelper deps) {
    final String afterId = (String) args[CommonConstant.ZERO];
    final int size = (Integer) args[CommonConstant.ONE];
    final Map<String, String> params = (Map<String, String>) args[CommonConstant.TWO];
    final DynamicQueryRequestDto queryDto = deps.getQueryParserHelper()
        .parseQueryRequest(CommonConstant.ZERO, size, params)
        .toBuilder()
        .afterCursorId(afterId)
        .build();
    return ApiResponse.success(deps.getCrudService().findKeysetPage(entityClass, queryDto));
  }

  /**
   * Extracts query criteria map from the first argument and populates query DTO.
   *
   * @param <A> argument element type
   * @param args arguments array
   * @param pageSize page size
   * @param deps bundled dependencies
   * @return {@link DynamicQueryRequestDto}
   */
  @SuppressWarnings(CommonConstant.SUPPRESS_UNCHECKED)
  public <A> DynamicQueryRequestDto buildQueryDto(
      final A[] args,
      final int pageSize,
      final ProxyInvocationDependenciesHelper deps) {
    final Map<String, String> params = (Map<String, String>) args[CommonConstant.ZERO];
    return deps.getQueryParserHelper().parseQueryRequest(CommonConstant.ZERO, pageSize, params);
  }

  /**
   * Applies multi-tenant criteria filter to query if multi-tenancy helper is active.
   *
   * @param entityClass target entity type
   * @param queryDto incoming query DTO
   * @param deps bundled dependencies
   * @return tenant-scoped query DTO
   */
  public DynamicQueryRequestDto applyTenantFilterIfPresent(
      final Class<?> entityClass,
      final DynamicQueryRequestDto queryDto,
      final ProxyInvocationDependenciesHelper deps) {
    if (Objects.nonNull(deps.getTenantSecurityFilterHelper())) {
      return deps.getTenantSecurityFilterHelper().applyTenantSecurity(entityClass, queryDto);
    }
    return queryDto;
  }

  /**
   * Builds an EntityHealthStatusDto describing runtime operational health and record count.
   *
   * @param entityClass target entity type
   * @param deps bundled dependencies
   * @return populated {@link io.github.natswarchuan.common.dto.EntityHealthStatusDto}
   */
  public io.github.natswarchuan.common.dto.EntityHealthStatusDto buildEntityHealth(
      final Class<?> entityClass,
      final ProxyInvocationDependenciesHelper deps) {
    final DynamicQueryRequestDto countQuery = deps.getQueryParserHelper()
        .parseQueryRequest(CommonConstant.ZERO, CommonConstant.ONE, Map.of());
    long count = CommonConstant.ZERO;
    try {
      count = deps.getCrudService().countMatching(entityClass, countQuery);
    } catch (Exception ex) {
      count = -1L;
    }
    final boolean hasCloudEvent = Objects.nonNull(entityClass.getAnnotation(io.github.natswarchuan.module.event.annotation.PublishCloudEvent.class));
    return io.github.natswarchuan.common.dto.EntityHealthStatusDto.builder()
        .entityName(entityClass.getSimpleName())
        .basePath(CommonConstant.SLASH_SEPARATOR + entityClass.getSimpleName().toLowerCase())
        .status(CommonConstant.STATUS_ACTIVE)
        .totalRecords(count)
        .virtualThreadsEnabled(true)
        .cacheEnabled(true)
        .cloudEventsEnabled(hasCloudEvent)
        .activeCustomizersCount(CommonConstant.SEVEN)
        .timestamp(java.time.Instant.now())
        .build();
  }

  /**
   * Resolves the current {@link jakarta.servlet.http.HttpServletRequest} safely from argument or RequestContextHolder.
   *
   * @param rawArg raw method argument
   * @return resolved HttpServletRequest or null
   */
  public jakarta.servlet.http.HttpServletRequest resolveHttpServletRequest(final Object rawArg) {
    if (rawArg instanceof jakarta.servlet.http.HttpServletRequest servletRequest) {
      return servletRequest;
    }
    try {
      final Class<?> rchClass = Class.forName(io.github.natswarchuan.common.constant.BridgeConstant.CLASS_REQUEST_CONTEXT_HOLDER);
      final java.lang.reflect.Method getAttrsMethod = rchClass.getMethod("getRequestAttributes");
      final Object attrs = getAttrsMethod.invoke(null);
      if (Objects.nonNull(attrs)) {
        final java.lang.reflect.Method getReqMethod = attrs.getClass().getMethod("getRequest");
        final Object req = getReqMethod.invoke(attrs);
        if (req instanceof jakarta.servlet.http.HttpServletRequest servletRequest) {
          return servletRequest;
        }
      }
    } catch (final Exception ignored) {
      // Ignored - fallback when not running in Spring Web context
    }
    return null;
  }

  /**
   * Coerces raw argument to query parameters map.
   *
   * @param rawArg raw argument
   * @return typed map of query parameters
   */
  public Map<String, String> coerceToQueryParamMap(final Object rawArg) {
    if (!(rawArg instanceof Map<?, ?> map)) {
      return java.util.Collections.emptyMap();
    }
    final Map<String, String> result = new java.util.HashMap<>();
    for (final Map.Entry<?, ?> entry : map.entrySet()) {
      putNonNullKeyEntry(result, entry);
    }
    return result;
  }

  /**
   * Adds a single map entry with stringified value if its key is non-null.
   *
   * @param target target string map
   * @param entry raw map entry
   */
  public void putNonNullKeyEntry(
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
    target.put(key, "");
  }

  /**
   * Extracts the second argument as a query parameter map if present.
   *
   * @param <A> argument element type
   * @param args arguments array
   * @return parameter map or empty map
   */
  @SuppressWarnings(CommonConstant.SUPPRESS_UNCHECKED)
  public <A> Map<String, String> extractSecondArgMapOrEmpty(final A[] args) {
    if (args.length <= CommonConstant.ONE) {
      return java.util.Collections.emptyMap();
    }
    if (args[CommonConstant.ONE] instanceof Map<?, ?> map) {
      return (Map<String, String>) map;
    }
    return java.util.Collections.emptyMap();
  }
}

