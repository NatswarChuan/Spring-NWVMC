package io.github.natswarchuan.core.proxy.helper;

import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.common.constant.ProxyDispatchConstant;
import io.github.natswarchuan.common.dto.AggregateResponseDto;
import io.github.natswarchuan.common.dto.DynamicQueryRequestDto;
import io.github.natswarchuan.common.dto.EntityMetadataDto;
import io.github.natswarchuan.common.dto.GroupByAnalyticsDto;
import io.github.natswarchuan.common.response.ApiResponse;
import io.github.natswarchuan.common.response.PageResponse;
import io.github.natswarchuan.common.util.ControllerProxyContextUtil;
import io.github.natswarchuan.core.annotation.AutoComponent;
import io.github.natswarchuan.core.proxy.util.ControllerProxyObjectUtil;
import jakarta.servlet.http.HttpServletRequest;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import lombok.RequiredArgsConstructor;

/**
 * Helper dispatching all read-only query operations for dynamic proxy controllers.
 *
 * <p>Enforces Row-Level Security (RLS), Multi-Tenant segregation, and non-mutating sparse field
 * projection uniformly across paged, cursor, unpaged, analytical, export, and detail endpoints.
 *
 * @author NatswarChuan
 * @version 0.0.3
 * @since 2026-11-06
 */
@AutoComponent
@RequiredArgsConstructor
public final class ControllerProxyReadDispatcherHelper {

  /**
   * Dispatches read query operations to the underlying CRUD service.
   *
   * @param entityClass target domain entity class
   * @param methodName controller contract method name
   * @param deps bundled runtime proxy dependencies
   * @return response wrapper or exported payload
   */
  @SuppressWarnings(CommonConstant.SUPPRESS_UNCHECKED)
  public Object dispatchRead(
      final Class<?> entityClass,
      final String methodName,
      final ProxyInvocationDependenciesHelper deps) {
    final Object[] args = ControllerProxyObjectUtil.resolveInvocationArgs();
    if (Objects.equals(methodName, CommonConstant.METHOD_GET_PAGE)) {
      final int page = (Integer) args[CommonConstant.ZERO];
      final int size = (Integer) args[CommonConstant.ONE];
      final Map<String, String> params = (Map<String, String>) args[CommonConstant.TWO];
      final DynamicQueryRequestDto queryDto = deps.getQueryParserHelper().parseQueryRequest(page, size, params);
      final DynamicQueryRequestDto securedDto =
          ControllerProxyContextUtil.applyRlsAndTenantSecurity(entityClass, queryDto, deps);
      final ApiResponse<PageResponse<?>> response =
          ApiResponse.success(deps.getCrudService().findPage(entityClass, securedDto));
      ControllerProxyContextUtil.applyProjectionIfPresent(deps, response, securedDto.getRequestedFields());
      return response;
    }
    if (Objects.equals(methodName, CommonConstant.METHOD_GET_KEYSET_PAGE)) {
      return handleKeysetPage(entityClass, args, deps);
    }
    if (Objects.equals(methodName, CommonConstant.METHOD_GET_ALL)) {
      final DynamicQueryRequestDto securedDto = ControllerProxyContextUtil.applyRlsAndTenantSecurity(
          entityClass, buildQueryDto(args, CommonConstant.MAX_PAGE_SIZE, deps), deps);
      final ApiResponse<List<?>> response =
          ApiResponse.success(deps.getCrudService().findAllMatching(entityClass, securedDto));
      ControllerProxyContextUtil.applyProjectionIfPresent(deps, response, securedDto.getRequestedFields());
      return response;
    }
    if (Objects.equals(methodName, CommonConstant.METHOD_COUNT)) {
      final DynamicQueryRequestDto securedDto = ControllerProxyContextUtil.applyRlsAndTenantSecurity(
          entityClass, buildQueryDto(args, CommonConstant.DEFAULT_PAGE_SIZE, deps), deps);
      return ApiResponse.success(deps.getCrudService().countMatching(entityClass, securedDto));
    }
    return dispatchAnalyticalRead(entityClass, methodName, deps);
  }

  /**
   * Dispatches analytical or aggregate read operations with tenant and RLS isolation.
   *
   * @param entityClass target domain entity class
   * @param methodName controller contract method name
   * @param deps bundled runtime proxy dependencies
   * @return analytical API response
   */
  @SuppressWarnings(CommonConstant.SUPPRESS_UNCHECKED)
  public Object dispatchAnalyticalRead(
      final Class<?> entityClass,
      final String methodName,
      final ProxyInvocationDependenciesHelper deps) {
    final Object[] args = ControllerProxyObjectUtil.resolveInvocationArgs();
    if (Objects.equals(methodName, CommonConstant.METHOD_EXISTS)) {
      final DynamicQueryRequestDto securedDto = ControllerProxyContextUtil.applyRlsAndTenantSecurity(
          entityClass, buildQueryDto(args, CommonConstant.ONE, deps), deps);
      return ApiResponse.success(deps.getCrudService().existsMatching(entityClass, securedDto));
    }
    if (Objects.equals(methodName, CommonConstant.METHOD_AGGREGATE)) {
      final String fieldPath = Objects.toString(args[CommonConstant.ZERO], CommonConstant.EMPTY_STRING);
      final DynamicQueryRequestDto queryDto = deps.getQueryParserHelper().parseQueryRequest(
          CommonConstant.ZERO, CommonConstant.DEFAULT_PAGE_SIZE, extractSecondArgMapOrEmpty(args));
      final DynamicQueryRequestDto securedDto =
          ControllerProxyContextUtil.applyRlsAndTenantSecurity(entityClass, queryDto, deps);
      return ApiResponse.success(
          deps.getAnalyticsWorkflowService().aggregateNumericField(entityClass, fieldPath, securedDto));
    }
    if (Objects.equals(methodName, CommonConstant.METHOD_GET_DISTINCT)) {
      final String fieldPath = (String) args[CommonConstant.ZERO];
      final DynamicQueryRequestDto queryDto = deps.getQueryParserHelper().parseQueryRequest(
          CommonConstant.ZERO, CommonConstant.MAX_PAGE_SIZE, (Map<String, String>) args[CommonConstant.ONE]);
      final DynamicQueryRequestDto securedDto =
          ControllerProxyContextUtil.applyRlsAndTenantSecurity(entityClass, queryDto, deps);
      return ApiResponse.success(
          deps.getAnalyticsWorkflowService().findDistinctValues(entityClass, fieldPath, securedDto));
    }
    if (Objects.equals(methodName, CommonConstant.METHOD_GET_TOP)) {
      return handleTopRecordsQuery(entityClass, args, deps);
    }
    return dispatchGroupByExportOrGetById(entityClass, methodName, deps);
  }

  /**
   * Executes top-N record queries with security scoping and optional sparse projection.
   *
   * @param entityClass target domain entity class
   * @param args invocation arguments
   * @param deps bundled runtime proxy dependencies
   * @return projected API response containing top-N entities
   */
  @SuppressWarnings(CommonConstant.SUPPRESS_UNCHECKED)
  public Object handleTopRecordsQuery(
      final Class<?> entityClass, final Object[] args, final ProxyInvocationDependenciesHelper deps) {
    final String fieldPath = (String) args[CommonConstant.ZERO];
    final int limit = (Integer) args[CommonConstant.ONE];
    final Map<String, String> params = (Map<String, String>) args[CommonConstant.TWO];
    final DynamicQueryRequestDto queryDto =
        deps.getQueryParserHelper().parseQueryRequest(CommonConstant.ZERO, limit, params);
    final DynamicQueryRequestDto securedDto =
        ControllerProxyContextUtil.applyRlsAndTenantSecurity(entityClass, queryDto, deps);
    final ApiResponse<List<?>> response =
        ApiResponse.success(deps.getAnalyticsWorkflowService().findTopRecords(entityClass, fieldPath, securedDto));
    ControllerProxyContextUtil.applyProjectionIfPresent(deps, response, securedDto.getRequestedFields());
    return response;
  }

  /**
   * Dispatches grouping analytics, CSV/JSONL export, metadata queries, diff, or getById retrieval.
   *
   * @param entityClass target domain entity class
   * @param methodName controller contract method name
   * @param deps bundled runtime proxy dependencies
   * @return response object
   */
  @SuppressWarnings(CommonConstant.SUPPRESS_UNCHECKED)
  public Object dispatchGroupByExportOrGetById(
      final Class<?> entityClass,
      final String methodName,
      final ProxyInvocationDependenciesHelper deps) {
    final Object[] args = ControllerProxyObjectUtil.resolveInvocationArgs();
    if (Objects.equals(methodName, CommonConstant.METHOD_GROUP_BY_ANALYTICS)) {
      final Map<String, String> params = (Map<String, String>) args[CommonConstant.ZERO];
      final DynamicQueryRequestDto securedDto = ControllerProxyContextUtil.applyRlsAndTenantSecurity(
          entityClass, buildQueryDto(args, CommonConstant.MAX_PAGE_SIZE, deps), deps);
      return ApiResponse.success(
          deps.getAnalyticsWorkflowService().groupByAnalytics(entityClass, securedDto, params));
    }
    if (Objects.equals(methodName, CommonConstant.METHOD_EXPORT_CSV)) {
      final DynamicQueryRequestDto securedDto = ControllerProxyContextUtil.applyRlsAndTenantSecurity(
          entityClass, buildQueryDto(args, CommonConstant.MAX_PAGE_SIZE, deps), deps);
      return io.github.natswarchuan.core.proxy.util.ExportStreamingBridgeUtil
          .createCsvStreamingBody(entityClass, securedDto, deps);
    }
    if (Objects.equals(methodName, CommonConstant.METHOD_EXPORT_JSONL)) {
      final DynamicQueryRequestDto securedDto = ControllerProxyContextUtil.applyRlsAndTenantSecurity(
          entityClass, buildQueryDto(args, CommonConstant.MAX_PAGE_SIZE, deps), deps);
      return io.github.natswarchuan.core.proxy.util.ExportStreamingBridgeUtil
          .createJsonlStreamingBody(entityClass, securedDto, deps);
    }
    if (Objects.equals(methodName, CommonConstant.METHOD_GET_METADATA)) {
      return ApiResponse.success(deps.getAnalyticsWorkflowService().getEntityMetadata(entityClass));
    }
    if (ProxyDispatchConstant.SCHEMA_METHODS.contains(methodName)) {
      return deps.getSchemaGeneratorHelper().generateSchemaResponse(methodName, entityClass);
    }
    return dispatchDetailOrTraversal(entityClass, methodName, deps);
  }

  /**
   * Dispatches health, entity diff comparison, nested sub-resource traversal, and getById.
   *
   * @param entityClass target domain entity class
   * @param methodName controller contract method name
   * @param deps bundled runtime proxy dependencies
   * @return response wrapper
   */
  public <E> Object dispatchDetailOrTraversal(
      final Class<E> entityClass,
      final String methodName,
      final ProxyInvocationDependenciesHelper deps) {
    final Object[] args = ControllerProxyObjectUtil.resolveInvocationArgs();
    if (Objects.equals(methodName, CommonConstant.METHOD_GET_ENTITY_HEALTH)) {
      return ApiResponse.success(buildEntityHealth(entityClass, deps));
    }
    if (Objects.equals(methodName, CommonConstant.METHOD_COMPARE_ENTITY_DIFF)) {
      final UUID sourceId = (UUID) args[CommonConstant.ZERO];
      final UUID targetId = (UUID) args[CommonConstant.ONE];
      ControllerProxyContextUtil.assertExistingRecordOwnership(entityClass, sourceId, deps);
      ControllerProxyContextUtil.assertExistingRecordOwnership(entityClass, targetId, deps);
      return ApiResponse.success(
          deps.getEntityDiffComparisonHelper().compareEntityDiff(entityClass, sourceId, targetId));
    }
    if (Objects.equals(methodName, CommonConstant.METHOD_NAVIGATE_SUB_RESOURCES)) {
      final UUID rootId = (UUID) args[CommonConstant.ZERO];
      ControllerProxyContextUtil.assertExistingRecordOwnership(entityClass, rootId, deps);
      final HttpServletRequest request = resolveHttpServletRequest(args[CommonConstant.ONE]);
      final Map<String, String> queryParams = coerceToQueryParamMap(args[CommonConstant.TWO]);
      return ApiResponse.success(
          deps.getNestedSubResourceTraversalHelper()
              .traverseSubResources(
                  io.github.natswarchuan.subresource.dto.SubResourceTraversalRequestDto.<E>builder()
                      .rootEntityClass(entityClass)
                      .rootId(rootId)
                      .request(request)
                      .queryParams(queryParams)
                      .build()));
    }
    final UUID targetId = (UUID) args[CommonConstant.ZERO];
    final Object found = fetchByIdWithOptionalExpand(entityClass, targetId, deps);
    ControllerProxyContextUtil.assertRecordSecurityIfPresent(found, entityClass, deps);
    final Object safeCopy = deps.getCloneSnapshotHelper().createDetachedShallowCopy(found);
    final ApiResponse<Object> response = ApiResponse.success(safeCopy);
    ControllerProxyContextUtil.applySingleEntityProjectionFromRequest(deps, response);
    return response;
  }

  /** Routes {@code GET /{id}} through expanded or standard L1-cached service lookup. */
  public <E> E fetchByIdWithOptionalExpand(
      final Class<E> entityClass, final UUID targetId, final ProxyInvocationDependenciesHelper deps) {
    final List<String> expandRelations =
        ControllerProxyContextUtil.extractRequestedExpandFromRequest(deps);
    if (expandRelations.isEmpty()) {
      return deps.getCrudService().findById(entityClass, targetId);
    }
    return deps.getCrudService().findById(entityClass, targetId, expandRelations);
  }

  /** Dispatches keyset cursor-based O(1) pagination with security scoping and sparse projection. */
  @SuppressWarnings(CommonConstant.SUPPRESS_UNCHECKED)
  public <E, A> Object handleKeysetPage(
      final Class<E> entityClass, final A[] args, final ProxyInvocationDependenciesHelper deps) {
    final String afterId = (String) args[CommonConstant.ZERO];
    final int size = (Integer) args[CommonConstant.ONE];
    final Map<String, String> params = (Map<String, String>) args[CommonConstant.TWO];
    final DynamicQueryRequestDto queryDto = deps.getQueryParserHelper()
        .parseQueryRequest(CommonConstant.ZERO, size, params).toBuilder().afterCursorId(afterId).build();
    final DynamicQueryRequestDto securedDto =
        ControllerProxyContextUtil.applyRlsAndTenantSecurity(entityClass, queryDto, deps);
    final ApiResponse<PageResponse<E>> response =
        ApiResponse.success(deps.getCrudService().findKeysetPage(entityClass, securedDto));
    ControllerProxyContextUtil.applyProjectionIfPresent(deps, response, securedDto.getRequestedFields());
    return response;
  }

  /** Extracts query criteria map from the first argument and populates query DTO. */
  @SuppressWarnings(CommonConstant.SUPPRESS_UNCHECKED)
  public <A> DynamicQueryRequestDto buildQueryDto(
      final A[] args, final int pageSize, final ProxyInvocationDependenciesHelper deps) {
    final Map<String, String> params = (Map<String, String>) args[CommonConstant.ZERO];
    return deps.getQueryParserHelper().parseQueryRequest(CommonConstant.ZERO, pageSize, params);
  }

  /** Applies multi-tenant criteria filter to query if multi-tenancy helper is active. */
  public DynamicQueryRequestDto applyTenantFilterIfPresent(
      final Class<?> entityClass, final DynamicQueryRequestDto queryDto,
      final ProxyInvocationDependenciesHelper deps) {
    return ControllerProxyContextUtil.applyTenantFilterIfPresent(entityClass, queryDto, deps);
  }

  /** Builds an EntityHealthStatusDto describing runtime operational health and record count. */
  public io.github.natswarchuan.common.dto.EntityHealthStatusDto buildEntityHealth(
      final Class<?> entityClass, final ProxyInvocationDependenciesHelper deps) {
    return ControllerProxyContextUtil.buildEntityHealth(entityClass, deps);
  }

  /** Resolves the current {@link HttpServletRequest} safely from argument or RequestContextHolder. */
  public HttpServletRequest resolveHttpServletRequest(final Object rawArg) {
    return ControllerProxyContextUtil.resolveHttpServletRequest(rawArg);
  }

  /** Coerces raw argument to query parameters map. */
  public Map<String, String> coerceToQueryParamMap(final Object rawArg) {
    return ControllerProxyContextUtil.coerceToQueryParamMap(rawArg);
  }

  /** Extracts the second argument as a query parameter map if present. */
  public <A> Map<String, String> extractSecondArgMapOrEmpty(final A[] args) {
    return ControllerProxyContextUtil.extractSecondArgMapOrEmpty(args);
  }
}
