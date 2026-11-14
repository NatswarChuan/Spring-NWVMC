package io.github.natswarchuan.core.proxy;

import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.common.response.ApiResponse;
import io.github.natswarchuan.common.dto.BatchExecutionResultDto;
import io.github.natswarchuan.common.dto.DynamicQueryRequestDto;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import io.github.natswarchuan.common.constant.StandardHttpStatus;
import io.github.natswarchuan.core.annotation.AutoComponent;

/**
 * Helper dispatching all mutative write operations (CREATE, UPDATE, DELETE, UPSERT, BATCH)
 * for dynamic proxy controllers.
 *
 * <p>Enforces record ownership assertions before modifying or deleting existing resources.
 *
 * @author NatswarChuan
 * @version 0.0.1
 * @since 2026-11-06
 */
@AutoComponent
@RequiredArgsConstructor
public final class ControllerProxyWriteDispatcherHelper {

  /**
   * Dispatches mutative write operations to the underlying CRUD service.
   *
   * @param <E> entity type
   * @param <R> response body type
   * @param <A> argument element type
   * @param entityClass target entity type
   * @param methodName method being invoked
   * @param args method arguments
   * @param deps bundled runtime dependencies
   * @return {@link ResponseEntity} with appropriate HTTP status
   */
  @SuppressWarnings(CommonConstant.SUPPRESS_UNCHECKED)
  public <E, R, A> Object dispatchWrite(
      final Class<E> entityClass,
      final String methodName,
      final A[] args,
      final ProxyInvocationDependenciesHelper deps) {
    if (Objects.equals(methodName, CommonConstant.METHOD_CREATE)) {
      final E entity = coerceToEntity(args[CommonConstant.ZERO], entityClass, deps);
      if (Objects.nonNull(deps.getTenantSecurityFilterHelper())) {
        deps.getTenantSecurityFilterHelper().injectTenantId(entity);
      }
      final E created = deps.getCrudService().create(entityClass, entity);
      setHttpResponseStatusIfPresent(201);
      return ApiResponse.success(created);
    }
    if (Objects.equals(methodName, CommonConstant.METHOD_CREATE_BATCH)) {
      final List<E> entities = coerceToEntityList(args[CommonConstant.ZERO], entityClass, deps);
      final List<E> createdBatch = deps.getCrudService().createBatch(entityClass, entities);
      setHttpResponseStatusIfPresent(201);
      return ApiResponse.success(createdBatch);
    }
    if (Objects.equals(methodName, CommonConstant.METHOD_BATCH_CHUNKED)) {
      final List<E> items = coerceToEntityList(args[CommonConstant.ZERO], entityClass, deps);
      final int chunkSize = (int) args[CommonConstant.ONE];
      final BatchExecutionResultDto result = deps.getBatchProcessingService().executeChunkedBatch(entityClass, items, chunkSize);
      return ApiResponse.success(result);
    }
    if (Objects.equals(methodName, CommonConstant.METHOD_IMPORT_CSV)) {
      final String csvContent = (String) args[CommonConstant.ZERO];
      final BatchExecutionResultDto result = deps.getCsvDataImportHelper().importCsv(entityClass, csvContent, deps);
      return ApiResponse.success(result);
    }
    if (Objects.equals(methodName, CommonConstant.METHOD_IMPORT_JSONL)) {
      final String jsonlContent = (String) args[CommonConstant.ZERO];
      final BatchExecutionResultDto result = deps.getJsonlDataImportHelper().importJsonl(entityClass, jsonlContent, deps);
      return ApiResponse.success(result);
    }
    if (Objects.equals(methodName, CommonConstant.METHOD_PATCH_RFC6902)) {
      final UUID targetId = (UUID) args[CommonConstant.ZERO];
      assertExistingOwnership(entityClass, targetId, deps);
      final E existing = deps.getCrudService().findById(entityClass, targetId);
      final List<io.github.natswarchuan.common.dto.JsonPatchOperationDto> operations =
          coerceToJsonPatchOperationList(args[CommonConstant.ONE]);
      final E patched = deps.getJsonPatchEvaluatorHelper().applyPatch(existing, operations);
      final E updated = deps.getCrudService().update(entityClass, targetId, patched);
      return ApiResponse.success(updated);
    }
    if (Objects.equals(methodName, CommonConstant.METHOD_UPSERT)) {
      final E entity = coerceToEntity(args[CommonConstant.ZERO], entityClass, deps);
      return ApiResponse.success(deps.getCrudService().upsert(entityClass, entity));
    }
    if (Objects.equals(methodName, CommonConstant.METHOD_UPSERT_BATCH)) {
      final List<E> entities = coerceToEntityList(args[CommonConstant.ZERO], entityClass, deps);
      return ApiResponse.success(deps.getCrudService().upsertBatch(entityClass, entities));
    }
    if (isUpdateOrPatchMethod(methodName)) {
      final UUID targetId = (UUID) args[CommonConstant.ZERO];
      assertExistingOwnership(entityClass, targetId, deps);
      final E entity = coerceToEntity(args[CommonConstant.ONE], entityClass, deps);
      final E updated = deps.getCrudService().update(entityClass, targetId, entity);
      return ApiResponse.success(updated);
    }
    return dispatchDeletionOrWorkflow(entityClass, methodName, args, deps);
  }

  /**
   * Dispatches deletions or enterprise workflow mutations.
   *
   * @param <E> entity type
   * @param <R> response body type
   * @param <A> argument element type
   * @param entityClass target entity type
   * @param methodName method name
   * @param args arguments
   * @param deps bundled dependencies
   * @return {@link ResponseEntity}
   */
  @SuppressWarnings(CommonConstant.SUPPRESS_UNCHECKED)
  public <E, R, A> Object dispatchDeletionOrWorkflow(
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
      return ApiResponse.success(deps.getCrudService().restoreById(entityClass, (UUID) args[CommonConstant.ZERO]));
    }
    if (Objects.equals(methodName, CommonConstant.METHOD_TRANSITION_STATE)) {
      final E transitioned = deps.getCrudService().transitionState(entityClass, (UUID) args[CommonConstant.ZERO], (String) args[CommonConstant.ONE]);
      return ApiResponse.success(transitioned);
    }
    return dispatchWorkflowContinuation(entityClass, methodName, args, deps);
  }

  /**
   * Dispatches numeric adjustments, batch filters, clone and custom derived queries.
   *
   * @param <E> entity type
   * @param <R> response body type
   * @param <A> argument element type
   * @param entityClass target entity type
   * @param methodName method name
   * @param args arguments
   * @param deps bundled dependencies
   * @return {@link ResponseEntity}
   */
  @SuppressWarnings(CommonConstant.SUPPRESS_UNCHECKED)
  public <E, R, A> Object dispatchWorkflowContinuation(
      final Class<E> entityClass,
      final String methodName,
      final A[] args,
      final ProxyInvocationDependenciesHelper deps) {
    if (Objects.equals(methodName, CommonConstant.METHOD_ADJUST_NUMERIC_FIELD)) {
      final E adjusted = deps.getCrudService().adjustNumericField(entityClass, (UUID) args[CommonConstant.ZERO], (Map<String, String>) args[CommonConstant.ONE]);
      return ApiResponse.success(adjusted);
    }
    if (Objects.equals(methodName, CommonConstant.METHOD_UPDATE_BATCH_BY_FILTER)) {
      final Map<String, String> params = (Map<String, String>) args[CommonConstant.ZERO];
      final DynamicQueryRequestDto queryDto = deps.getQueryParserHelper().parseQueryRequest(CommonConstant.ZERO, CommonConstant.MAX_PAGE_SIZE, params);
      final List<E> updatedBatch = deps.getCrudService().updateBatchByFilter(entityClass, queryDto, (E) args[CommonConstant.ONE]);
      return ApiResponse.success(updatedBatch);
    }
    if (Objects.equals(methodName, CommonConstant.METHOD_CLONE_ENTITY)) {
      final E cloned = deps.getCrudService().cloneEntity(entityClass, (UUID) args[CommonConstant.ZERO]);
      setHttpResponseStatusIfPresent(201);
      return ApiResponse.success(cloned);
    }
    return ApiResponse.success(deps.getCrudService().executeDerivedQuery(entityClass, methodName, args));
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

  /**
   * Determines whether the method is an update or patch operation.
   *
   * @param methodName method name
   * @return {@code true} if update or patch
   */
  public boolean isUpdateOrPatchMethod(final String methodName) {
    if (Objects.equals(methodName, CommonConstant.METHOD_UPDATE)) {
      return true;
    }
    return Objects.equals(methodName, CommonConstant.METHOD_PATCH);
  }

  /**
   * Coerces a raw payload object to the strongly typed entity class.
   *
   * @param <T> entity type
   * @param rawPayload raw payload argument
   * @param entityClass target entity class
   * @param deps runtime dependencies
   * @return typed entity
   */
  @SuppressWarnings(CommonConstant.SUPPRESS_UNCHECKED)
  public <T> T coerceToEntity(
      final Object rawPayload,
      final Class<T> entityClass,
      final ProxyInvocationDependenciesHelper deps) {
    if (Objects.isNull(rawPayload)) {
      return null;
    }
    if (entityClass.isInstance(rawPayload)) {
      return (T) rawPayload;
    }
    if (rawPayload instanceof Map<?, ?> map) {
      final com.fasterxml.jackson.databind.ObjectMapper mapper = new com.fasterxml.jackson.databind.ObjectMapper();
      return mapper.convertValue(map, entityClass);
    }
    return (T) rawPayload;
  }

  /**
   * Coerces a list of raw payloads to a typed list of entities.
   *
   * @param <T> entity type
   * @param rawList raw list argument
   * @param entityClass target entity class
   * @param deps runtime dependencies
   * @return list of typed entities
   */
  @SuppressWarnings(CommonConstant.SUPPRESS_UNCHECKED)
  public <T> List<T> coerceToEntityList(
      final Object rawList,
      final Class<T> entityClass,
      final ProxyInvocationDependenciesHelper deps) {
    if (Objects.isNull(rawList)) {
      return java.util.Collections.emptyList();
    }
    if (rawList instanceof List<?> list) {
      final List<T> result = new java.util.ArrayList<>(list.size());
      for (final Object item : list) {
        result.add(coerceToEntity(item, entityClass, deps));
      }
      return result;
    }
    return (List<T>) rawList;
  }

  /**
   * Coerces a raw payload object to a list of typed JSON patch operations.
   *
   * @param rawPayload raw payload argument
   * @return list of typed JSON patch operations
   */
  @SuppressWarnings(CommonConstant.SUPPRESS_UNCHECKED)
  public List<io.github.natswarchuan.common.dto.JsonPatchOperationDto> coerceToJsonPatchOperationList(
      final Object rawPayload) {
    if (Objects.isNull(rawPayload)) {
      return java.util.Collections.emptyList();
    }
    final com.fasterxml.jackson.databind.ObjectMapper mapper = new com.fasterxml.jackson.databind.ObjectMapper();
    try {
      if (rawPayload instanceof String jsonStr) {
        final com.fasterxml.jackson.databind.type.CollectionType listType =
            mapper.getTypeFactory().constructCollectionType(List.class, io.github.natswarchuan.common.dto.JsonPatchOperationDto.class);
        return mapper.readValue(jsonStr, listType);
      }
      if (rawPayload instanceof List<?> list) {
        final List<io.github.natswarchuan.common.dto.JsonPatchOperationDto> result =
            new java.util.ArrayList<>(list.size());
        for (final Object item : list) {
          if (item instanceof io.github.natswarchuan.common.dto.JsonPatchOperationDto op) {
            result.add(op);
          } else {
            result.add(mapper.convertValue(item, io.github.natswarchuan.common.dto.JsonPatchOperationDto.class));
          }
        }
        return result;
      }
      final com.fasterxml.jackson.databind.type.CollectionType listType =
          mapper.getTypeFactory().constructCollectionType(List.class, io.github.natswarchuan.common.dto.JsonPatchOperationDto.class);
      return mapper.convertValue(rawPayload, listType);
    } catch (final Exception ex) {
      return java.util.Collections.emptyList();
    }
  }

  /**
   * Sets HTTP response status code via RequestContextHolder if running in a Servlet web context.
   *
   * @param statusCode HTTP status code (e.g. 201)
   */
  public static void setHttpResponseStatusIfPresent(final int statusCode) {
    try {
      final Class<?> rchClass = Class.forName(io.github.natswarchuan.common.constant.BridgeConstant.CLASS_REQUEST_CONTEXT_HOLDER);
      final java.lang.reflect.Method getReqAttrsMethod = rchClass.getMethod("getRequestAttributes");
      final Object attrs = getReqAttrsMethod.invoke(null);
      if (Objects.nonNull(attrs)) {
        final java.lang.reflect.Method getRespMethod = attrs.getClass().getMethod("getResponse");
        final Object response = getRespMethod.invoke(attrs);
        if (Objects.nonNull(response)) {
          final java.lang.reflect.Method setStatusMethod = response.getClass().getMethod("setStatus", Integer.TYPE);
          setStatusMethod.invoke(response, statusCode);
        }
      }
    } catch (final Exception ignored) {
      // Standalone execution without Spring RequestContextHolder
    }
  }
}


