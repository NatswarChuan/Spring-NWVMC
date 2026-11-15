package io.github.natswarchuan.core.proxy.helper;

import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.common.constant.StandardHttpStatus;
import io.github.natswarchuan.common.dto.BatchExecutionResultDto;
import io.github.natswarchuan.common.dto.DynamicQueryRequestDto;
import io.github.natswarchuan.common.dto.JsonPatchOperationDto;
import io.github.natswarchuan.common.response.ApiResponse;
import io.github.natswarchuan.common.util.ControllerProxyWriteCoercionUtil;
import io.github.natswarchuan.core.annotation.AutoComponent;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import lombok.RequiredArgsConstructor;

/**
 * Helper dispatching all mutative write operations (CREATE, UPDATE, DELETE, UPSERT, BATCH)
 * for dynamic proxy controllers.
 *
 * <p>Enforces record ownership assertions and multi-tenant injection on write operations.
 *
 * @author NatswarChuan
 * @version 0.0.1
 * @since 2026-11-06
 */
@AutoComponent
@RequiredArgsConstructor
public final class ControllerProxyWriteDispatcherHelper {

  /**
   * Dispatches mutative operations to {@link DynamicEntityCrudService}.
   *
   * @param <E> entity type
   * @param <R> response body type
   * @param <A> argument element type
   * @param entityClass target entity type
   * @param methodName method name
   * @param args invocation arguments
   * @param deps bundled runtime dependencies
   * @return wrapped {@link ApiResponse}
   */
  public <E, R, A> Object dispatchWrite(
      final Class<E> entityClass,
      final String methodName,
      final A[] args,
      final ProxyInvocationDependenciesHelper deps) {
    if (Objects.equals(methodName, CommonConstant.METHOD_CREATE)) {
      return dispatchCreateOperation(entityClass, args, deps);
    }
    if (Objects.equals(methodName, CommonConstant.METHOD_CREATE_BATCH)) {
      final List<E> entities =
          ControllerProxyWriteCoercionUtil.coerceToEntityList(args[CommonConstant.ZERO], entityClass);
      final List<E> createdBatch = deps.getCrudService().createBatch(entityClass, entities);
      ControllerProxyWriteCoercionUtil.setCurrentHttpResponseStatus(StandardHttpStatus.CREATED.value());
      return ApiResponse.success(createdBatch);
    }
    return dispatchBatchAndImportOperations(entityClass, methodName, args, deps);
  }

  /**
   * Executes single-entity creation with optional tenant injection and HTTP 201 status assignment.
   *
   * @param <E> entity type
   * @param <A> argument element type
   * @param entityClass target entity type
   * @param args invocation arguments
   * @param deps bundled runtime dependencies
   * @return wrapped {@link ApiResponse} containing the created entity
   */
  public <E, A> Object dispatchCreateOperation(
      final Class<E> entityClass,
      final A[] args,
      final ProxyInvocationDependenciesHelper deps) {
    final E entity =
        ControllerProxyWriteCoercionUtil.coerceToEntity(args[CommonConstant.ZERO], entityClass);
    injectTenantIdIfPresent(deps, entity);
    final E created = deps.getCrudService().create(entityClass, entity);
    ControllerProxyWriteCoercionUtil.setCurrentHttpResponseStatus(StandardHttpStatus.CREATED.value());
    return ApiResponse.success(created);
  }

  /**
   * Injects active tenant identifier into the entity when multi-tenant security is active.
   *
   * @param <E> entity type
   * @param deps bundled runtime dependencies
   * @param entity entity payload to enrich
   */
  public <E> void injectTenantIdIfPresent(
      final ProxyInvocationDependenciesHelper deps, final E entity) {
    if (Objects.nonNull(deps.getTenantSecurityFilterHelper())) {
      deps.getTenantSecurityFilterHelper().injectTenantId(entity);
    }
  }

  /**
   * Dispatches chunked batch processing and CSV/JSONL bulk imports, or delegates further.
   *
   * @param <E> entity type
   * @param <A> argument element type
   * @param entityClass target entity type
   * @param methodName method name
   * @param args invocation arguments
   * @param deps bundled runtime dependencies
   * @return wrapped {@link ApiResponse}
   */
  public <E, A> Object dispatchBatchAndImportOperations(
      final Class<E> entityClass,
      final String methodName,
      final A[] args,
      final ProxyInvocationDependenciesHelper deps) {
    if (Objects.equals(methodName, CommonConstant.METHOD_BATCH_CHUNKED)) {
      final List<E> items =
          ControllerProxyWriteCoercionUtil.coerceToEntityList(args[CommonConstant.ZERO], entityClass);
      final int chunkSize = (int) args[CommonConstant.ONE];
      final BatchExecutionResultDto result =
          deps.getBatchProcessingService().executeChunkedBatch(entityClass, items, chunkSize);
      return ApiResponse.success(result);
    }
    if (Objects.equals(methodName, CommonConstant.METHOD_IMPORT_CSV)) {
      final String csvContent = (String) args[CommonConstant.ZERO];
      final BatchExecutionResultDto result =
          deps.getCsvDataImportHelper().importCsv(entityClass, csvContent, deps);
      return ApiResponse.success(result);
    }
    if (Objects.equals(methodName, CommonConstant.METHOD_IMPORT_JSONL)) {
      final String jsonlContent = (String) args[CommonConstant.ZERO];
      final BatchExecutionResultDto result =
          deps.getJsonlDataImportHelper().importJsonl(entityClass, jsonlContent, deps);
      return ApiResponse.success(result);
    }
    return dispatchPatchUpsertAndUpdate(entityClass, methodName, args, deps);
  }

  /**
   * Dispatches RFC-6902 patch, single/batch upsert, and update operations.
   *
   * @param <E> entity type
   * @param <A> argument element type
   * @param entityClass target entity type
   * @param methodName method name
   * @param args invocation arguments
   * @param deps bundled runtime dependencies
   * @return wrapped {@link ApiResponse}
   */
  public <E, A> Object dispatchPatchUpsertAndUpdate(
      final Class<E> entityClass,
      final String methodName,
      final A[] args,
      final ProxyInvocationDependenciesHelper deps) {
    if (Objects.equals(methodName, CommonConstant.METHOD_PATCH_RFC6902)) {
      final UUID targetId = (UUID) args[CommonConstant.ZERO];
      assertExistingOwnership(entityClass, targetId, deps);
      final E existing = deps.getCrudService().findById(entityClass, targetId);
      final List<JsonPatchOperationDto> operations =
          ControllerProxyWriteCoercionUtil.coerceToJsonPatchOperationList(args[CommonConstant.ONE]);
      final E patched = deps.getJsonPatchEvaluatorHelper().applyPatch(existing, operations);
      return ApiResponse.success(deps.getCrudService().update(entityClass, targetId, patched));
    }
    if (Objects.equals(methodName, CommonConstant.METHOD_UPSERT)) {
      final E entity =
          ControllerProxyWriteCoercionUtil.coerceToEntity(args[CommonConstant.ZERO], entityClass);
      return ApiResponse.success(deps.getCrudService().upsert(entityClass, entity));
    }
    if (Objects.equals(methodName, CommonConstant.METHOD_UPSERT_BATCH)) {
      final List<E> entities =
          ControllerProxyWriteCoercionUtil.coerceToEntityList(args[CommonConstant.ZERO], entityClass);
      return ApiResponse.success(deps.getCrudService().upsertBatch(entityClass, entities));
    }
    if (ControllerProxyWriteCoercionUtil.isUpdateOrPatchMethod(methodName)) {
      final UUID targetId = (UUID) args[CommonConstant.ZERO];
      assertExistingOwnership(entityClass, targetId, deps);
      final E entity =
          ControllerProxyWriteCoercionUtil.coerceToEntity(args[CommonConstant.ONE], entityClass);
      return ApiResponse.success(deps.getCrudService().update(entityClass, targetId, entity));
    }
    return dispatchDeletionOrWorkflow(entityClass, methodName, args, deps);
  }

  /**
   * Dispatches deletions or enterprise workflow mutations.
   *
   * @param <E> entity type
   * @param <A> argument element type
   * @param entityClass target entity type
   * @param methodName method name
   * @param args arguments
   * @param deps bundled dependencies
   * @return wrapped {@link ApiResponse}
   */
  @SuppressWarnings(CommonConstant.SUPPRESS_UNCHECKED)
  public <E, A> Object dispatchDeletionOrWorkflow(
      final Class<E> entityClass,
      final String methodName,
      final A[] args,
      final ProxyInvocationDependenciesHelper deps) {
    if (Objects.equals(methodName, CommonConstant.METHOD_DELETE_BY_ID)) {
      final UUID targetId = (UUID) args[CommonConstant.ZERO];
      assertExistingOwnership(entityClass, targetId, deps);
      deps.getCrudService().deleteById(entityClass, targetId);
      return ApiResponse.success(null);
    }
    if (Objects.equals(methodName, CommonConstant.METHOD_DELETE_BATCH)) {
      deps.getCrudService().deleteBatch(entityClass, (List<UUID>) args[CommonConstant.ZERO]);
      return ApiResponse.success(null);
    }
    if (Objects.equals(methodName, CommonConstant.METHOD_RESTORE_BY_ID)) {
      return ApiResponse.success(
          deps.getCrudService().restoreById(entityClass, (UUID) args[CommonConstant.ZERO]));
    }
    if (Objects.equals(methodName, CommonConstant.METHOD_TRANSITION_STATE)) {
      final E transitioned = deps.getAnalyticsWorkflowService().transitionState(
          entityClass, (UUID) args[CommonConstant.ZERO], (String) args[CommonConstant.ONE]);
      return ApiResponse.success(transitioned);
    }
    return dispatchWorkflowContinuation(entityClass, methodName, args, deps);
  }

  /**
   * Dispatches numeric adjustments, batch filters, clone and custom derived queries.
   *
   * @param <E> entity type
   * @param <A> argument element type
   * @param entityClass target entity type
   * @param methodName method name
   * @param args arguments
   * @param deps bundled dependencies
   * @return wrapped {@link ApiResponse}
   */
  @SuppressWarnings(CommonConstant.SUPPRESS_UNCHECKED)
  public <E, A> Object dispatchWorkflowContinuation(
      final Class<E> entityClass,
      final String methodName,
      final A[] args,
      final ProxyInvocationDependenciesHelper deps) {
    if (Objects.equals(methodName, CommonConstant.METHOD_ADJUST_NUMERIC_FIELD)) {
      final E adjusted = deps.getAnalyticsWorkflowService().adjustNumericField(
          entityClass, (UUID) args[CommonConstant.ZERO], (Map<String, String>) args[CommonConstant.ONE]);
      return ApiResponse.success(adjusted);
    }
    if (Objects.equals(methodName, CommonConstant.METHOD_UPDATE_BATCH_BY_FILTER)) {
      final Map<String, String> params = (Map<String, String>) args[CommonConstant.ZERO];
      final DynamicQueryRequestDto queryDto = deps.getQueryParserHelper()
          .parseQueryRequest(CommonConstant.ZERO, CommonConstant.MAX_PAGE_SIZE, params);
      final List<E> updatedBatch = deps.getAnalyticsWorkflowService()
          .updateBatchByFilter(entityClass, queryDto, (E) args[CommonConstant.ONE]);
      return ApiResponse.success(updatedBatch);
    }
    if (Objects.equals(methodName, CommonConstant.METHOD_CLONE_ENTITY)) {
      final E cloned =
          deps.getAnalyticsWorkflowService().cloneEntity(entityClass, (UUID) args[CommonConstant.ZERO]);
      ControllerProxyWriteCoercionUtil.setCurrentHttpResponseStatus(StandardHttpStatus.CREATED.value());
      return ApiResponse.success(cloned);
    }
    return ApiResponse.success(
        deps.getAnalyticsWorkflowService().executeDerivedQuery(entityClass, methodName, args));
  }

  /**
   * Verifies existing record ownership prior to mutation or deletion.
   *
   * @param <E> entity type
   * @param entityClass target entity type
   * @param targetId primary key UUID
   * @param deps bundled dependencies
   */
  public <E> void assertExistingOwnership(
      final Class<E> entityClass,
      final UUID targetId,
      final ProxyInvocationDependenciesHelper deps) {
    if (deps.getRowLevelSecurityFilterHelper().isRowLevelSecurityActive()) {
      final Object existing = deps.getCrudService().findById(entityClass, targetId);
      deps.getRowLevelSecurityFilterHelper().assertOwnership(existing, entityClass);
    }
  }
}
