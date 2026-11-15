package io.github.natswarchuan.core.proxy.helper;

import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.common.response.ApiResponse;
import io.github.natswarchuan.common.response.PageResponse;
import io.github.natswarchuan.common.util.ControllerProxyContextUtil;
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
      ControllerProxyContextUtil.applyProjectionIfPresent(
          deps, response, queryDto.getRequestedFields());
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
      final AggregateResponseDto stats =
          deps.getAnalyticsWorkflowService().aggregateNumericField(entityClass, fieldPath, queryDto);
      return ApiResponse.success(stats);
    }
    if (Objects.equals(methodName, CommonConstant.METHOD_GET_DISTINCT)) {
      final String fieldPath = (String) args[CommonConstant.ZERO];
      final Map<String, String> params = (Map<String, String>) args[CommonConstant.ONE];
      final DynamicQueryRequestDto queryDto = deps.getQueryParserHelper().parseQueryRequest(CommonConstant.ZERO, CommonConstant.MAX_PAGE_SIZE, params);
      return ApiResponse.success(
          deps.getAnalyticsWorkflowService().findDistinctValues(entityClass, fieldPath, queryDto));
    }
    if (Objects.equals(methodName, CommonConstant.METHOD_GET_TOP)) {
      final String fieldPath = (String) args[CommonConstant.ZERO];
      final int limit = (Integer) args[CommonConstant.ONE];
      final Map<String, String> params = (Map<String, String>) args[CommonConstant.TWO];
      final DynamicQueryRequestDto queryDto = deps.getQueryParserHelper().parseQueryRequest(CommonConstant.ZERO, limit, params);
      return ApiResponse.success(
          deps.getAnalyticsWorkflowService().findTopRecords(entityClass, fieldPath, queryDto));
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
      final List<GroupByAnalyticsDto> groups =
          deps.getAnalyticsWorkflowService().groupByAnalytics(entityClass, queryDto, params);
      return ApiResponse.success(groups);
    }
    if (Objects.equals(methodName, CommonConstant.METHOD_EXPORT_CSV)) {
      final DynamicQueryRequestDto queryDto = buildQueryDto(args, CommonConstant.MAX_PAGE_SIZE, deps);
      return ApiResponse.success(
          deps.getAnalyticsWorkflowService().exportCsv(entityClass, queryDto));
    }
    if (Objects.equals(methodName, CommonConstant.METHOD_EXPORT_JSONL)) {
      final DynamicQueryRequestDto queryDto = buildQueryDto(args, CommonConstant.MAX_PAGE_SIZE, deps);
      final String jsonl = deps.getJsonlDataExportHelper().executeJsonlExport(entityClass, queryDto);
      return ApiResponse.success(jsonl);
    }
    if (Objects.equals(methodName, CommonConstant.METHOD_GET_METADATA)) {
      final EntityMetadataDto metadata =
          deps.getAnalyticsWorkflowService().getEntityMetadata(entityClass);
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
    return ControllerProxyContextUtil.applyTenantFilterIfPresent(entityClass, queryDto, deps);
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
    return ControllerProxyContextUtil.buildEntityHealth(entityClass, deps);
  }

  /**
   * Resolves the current {@link jakarta.servlet.http.HttpServletRequest} safely from argument or RequestContextHolder.
   *
   * @param rawArg raw method argument
   * @return resolved HttpServletRequest or null
   */
  public jakarta.servlet.http.HttpServletRequest resolveHttpServletRequest(final Object rawArg) {
    return ControllerProxyContextUtil.resolveHttpServletRequest(rawArg);
  }

  /**
   * Coerces raw argument to query parameters map.
   *
   * @param rawArg raw argument
   * @return typed map of query parameters
   */
  public Map<String, String> coerceToQueryParamMap(final Object rawArg) {
    return ControllerProxyContextUtil.coerceToQueryParamMap(rawArg);
  }

  /**
   * Extracts the second argument as a query parameter map if present.
   *
   * @param <A> argument element type
   * @param args arguments array
   * @return parameter map or empty map
   */
  public <A> Map<String, String> extractSecondArgMapOrEmpty(final A[] args) {
    return ControllerProxyContextUtil.extractSecondArgMapOrEmpty(args);
  }
}

