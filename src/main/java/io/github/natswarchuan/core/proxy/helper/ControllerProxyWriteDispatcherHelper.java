package io.github.natswarchuan.core.proxy.helper;

import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.common.constant.StandardHttpStatus;
import io.github.natswarchuan.common.dto.BatchExecutionResultDto;
import io.github.natswarchuan.common.dto.DynamicQueryRequestDto;
import io.github.natswarchuan.common.dto.JsonPatchOperationDto;
import io.github.natswarchuan.common.response.ApiResponse;
import io.github.natswarchuan.common.util.ControllerProxyContextUtil;
import io.github.natswarchuan.common.util.ControllerProxyWriteCoercionUtil;
import io.github.natswarchuan.core.annotation.AutoComponent;
import io.github.natswarchuan.core.proxy.util.ControllerDtoContractUtil;
import io.github.natswarchuan.core.proxy.util.ControllerProxyObjectUtil;
import jakarta.validation.Validator;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import lombok.RequiredArgsConstructor;

/**
 * Helper dispatching all mutative write operations (CREATE, UPDATE, DELETE, UPSERT, BATCH)
 * for dynamic proxy controllers.
 *
 * <p>Enforces record ownership assertions (both RLS and Multi-Tenant IDOR) and strict anti-spoofing
 * tenant injection across every write operation.
 *
 * @author NatswarChuan
 * @version 0.0.3
 * @since 2026-11-06
 */
@AutoComponent
@RequiredArgsConstructor
public final class ControllerProxyWriteDispatcherHelper {

  private final Validator validator;

  /**
   * Dispatches mutative operations to {@code DynamicEntityCrudService}.
   *
   * @param <E> entity type
   * @param entityClass target domain entity class
   * @param methodName invoked controller contract method name
   * @param deps bundled runtime proxy dependencies
   * @return operation response wrapper
   */
  public <E> Object dispatchWrite(
      final Class<E> entityClass,
      final String methodName,
      final ProxyInvocationDependenciesHelper deps) {
    final Object[] args = ControllerProxyObjectUtil.resolveInvocationArgs();
    if (Objects.equals(methodName, CommonConstant.METHOD_CREATE)) {
      return dispatchCreateOperation(entityClass, args, deps);
    }
    if (Objects.equals(methodName, CommonConstant.METHOD_CREATE_BATCH)) {
      final List<E> entities =
          ControllerDtoContractUtil.coerceCreateListPayload(
              args[CommonConstant.ZERO],
              io.github.natswarchuan.core.proxy.dto.DtoCoercionContextDto.builder()
                  .targetClass(entityClass)
                  .validator(validator)
                  .objectMapper(ControllerDtoContractUtil.resolveMapper(deps))
                  .build());
      ControllerProxyContextUtil.injectTenantIdForListIfPresent(deps, entities);
      final List<E> createdBatch = deps.getCrudService().createBatch(entityClass, entities);
      ControllerProxyWriteCoercionUtil.setCurrentHttpResponseStatus(StandardHttpStatus.CREATED.value());
      return ApiResponse.success(createdBatch);
    }
    return dispatchBatchAndImportOperations(entityClass, methodName, deps);
  }

  /** Executes single-entity creation with anti-spoofing tenant injection and HTTP 201 status. */
  public <E, A> Object dispatchCreateOperation(
      final Class<E> entityClass, final A[] args, final ProxyInvocationDependenciesHelper deps) {
    final E entity =
        ControllerDtoContractUtil.coerceCreatePayloadWithContext(
            args[CommonConstant.ZERO],
            io.github.natswarchuan.core.proxy.dto.DtoCoercionContextDto.builder()
                .targetClass(entityClass)
                .validator(validator)
                .objectMapper(ControllerDtoContractUtil.resolveMapper(deps))
                .build());
    injectTenantIdIfPresent(deps, entity);
    final E created = deps.getCrudService().create(entityClass, entity);
    ControllerProxyWriteCoercionUtil.setCurrentHttpResponseStatus(StandardHttpStatus.CREATED.value());
    return ApiResponse.success(created);
  }

  /** Injects active tenant identifier into the entity when multi-tenant security is active. */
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
   * @param entityClass target domain entity class
   * @param methodName invoked controller contract method name
   * @param deps bundled runtime proxy dependencies
   * @return operation response wrapper
   */
  public <E> Object dispatchBatchAndImportOperations(
      final Class<E> entityClass,
      final String methodName,
      final ProxyInvocationDependenciesHelper deps) {
    final Object[] args = ControllerProxyObjectUtil.resolveInvocationArgs();
    if (Objects.equals(methodName, CommonConstant.METHOD_BATCH_CHUNKED)) {
      final List<E> items =
          ControllerProxyWriteCoercionUtil.coerceToEntityList(args[CommonConstant.ZERO], entityClass);
      ControllerProxyContextUtil.injectTenantIdForListIfPresent(deps, items);
      final int chunkSize = (int) args[CommonConstant.ONE];
      return ApiResponse.success(
          deps.getBatchProcessingService().executeChunkedBatch(entityClass, items, chunkSize));
    }
    if (Objects.equals(methodName, CommonConstant.METHOD_IMPORT_CSV)) {
      requireActiveTenantForImport(entityClass, deps);
      return ApiResponse.success(
          deps.getCsvDataImportHelper().importCsv(entityClass, (String) args[CommonConstant.ZERO], deps));
    }
    if (Objects.equals(methodName, CommonConstant.METHOD_IMPORT_JSONL)) {
      requireActiveTenantForImport(entityClass, deps);
      return ApiResponse.success(
          deps.getJsonlDataImportHelper().importJsonl(entityClass, (String) args[CommonConstant.ZERO], deps));
    }
    return dispatchPatchUpsertAndUpdate(entityClass, methodName, deps);
  }

  /**
   * Dispatches RFC-6902 patch, single/batch upsert, and update operations.
   *
   * @param <E> entity type
   * @param entityClass target domain entity class
   * @param methodName invoked controller contract method name
   * @param deps bundled runtime proxy dependencies
   * @return operation response wrapper
   */
  public <E> Object dispatchPatchUpsertAndUpdate(
      final Class<E> entityClass,
      final String methodName,
      final ProxyInvocationDependenciesHelper deps) {
    final Object[] args = ControllerProxyObjectUtil.resolveInvocationArgs();
    if (Objects.equals(methodName, CommonConstant.METHOD_PATCH_RFC6902)) {
      final UUID targetId = (UUID) args[CommonConstant.ZERO];
      assertExistingOwnership(entityClass, targetId, deps);
      final List<JsonPatchOperationDto> operations =
          ControllerProxyWriteCoercionUtil.coerceToJsonPatchOperationList(args[CommonConstant.ONE]);
      return ApiResponse.success(
          deps.getCrudService().applyJsonPatch(entityClass, targetId, operations));
    }
    if (Objects.equals(methodName, CommonConstant.METHOD_UPSERT)) {
      final E entity = ControllerProxyWriteCoercionUtil.coerceToEntity(args[CommonConstant.ZERO], entityClass);
      injectTenantIdIfPresent(deps, entity);
      return ApiResponse.success(deps.getCrudService().upsert(entityClass, entity));
    }
    if (Objects.equals(methodName, CommonConstant.METHOD_UPSERT_BATCH)) {
      final List<E> entities =
          ControllerProxyWriteCoercionUtil.coerceToEntityList(args[CommonConstant.ZERO], entityClass);
      ControllerProxyContextUtil.injectTenantIdForListIfPresent(deps, entities);
      return ApiResponse.success(deps.getCrudService().upsertBatch(entityClass, entities));
    }
    if (ControllerProxyWriteCoercionUtil.isUpdateOrPatchMethod(methodName)) {
      final UUID targetId = (UUID) args[CommonConstant.ZERO];
      assertExistingOwnership(entityClass, targetId, deps);
      final E entity =
          ControllerDtoContractUtil.coerceUpdatePayloadWithContext(
              args[CommonConstant.ONE],
              io.github.natswarchuan.core.proxy.dto.DtoCoercionContextDto.builder()
                  .targetClass(entityClass)
                  .validator(validator)
                  .objectMapper(ControllerDtoContractUtil.resolveMapper(deps))
                  .build());
      injectTenantIdIfPresent(deps, entity);
      return ApiResponse.success(deps.getCrudService().update(entityClass, targetId, entity));
    }
    return dispatchDeletionOrWorkflow(entityClass, methodName, deps);
  }

  /**
   * Dispatches deletions, restore, state transitions, and workflow mutations with ownership checks.
   *
   * @param <E> entity type
   * @param entityClass target domain entity class
   * @param methodName invoked controller contract method name
   * @param deps bundled runtime proxy dependencies
   * @return operation response wrapper
   */
  @SuppressWarnings(CommonConstant.SUPPRESS_UNCHECKED)
  public <E> Object dispatchDeletionOrWorkflow(
      final Class<E> entityClass,
      final String methodName,
      final ProxyInvocationDependenciesHelper deps) {
    final Object[] args = ControllerProxyObjectUtil.resolveInvocationArgs();
    if (Objects.equals(methodName, CommonConstant.METHOD_DELETE_BY_ID)) {
      final UUID targetId = (UUID) args[CommonConstant.ZERO];
      assertExistingOwnership(entityClass, targetId, deps);
      deps.getCrudService().deleteById(entityClass, targetId);
      return ApiResponse.success(null);
    }
    if (Objects.equals(methodName, CommonConstant.METHOD_DELETE_BATCH)) {
      final List<UUID> ids = (List<UUID>) args[CommonConstant.ZERO];
      assertBatchExistingOwnership(entityClass, ids, deps);
      deps.getCrudService().deleteBatch(entityClass, ids);
      return ApiResponse.success(null);
    }
    if (Objects.equals(methodName, CommonConstant.METHOD_RESTORE_BY_ID)) {
      final UUID targetId = (UUID) args[CommonConstant.ZERO];
      ControllerProxyContextUtil.assertDeletedRecordOwnership(entityClass, targetId, deps);
      return ApiResponse.success(deps.getCrudService().restoreById(entityClass, targetId));
    }
    if (Objects.equals(methodName, CommonConstant.METHOD_TRANSITION_STATE)) {
      final UUID targetId = (UUID) args[CommonConstant.ZERO];
      assertExistingOwnership(entityClass, targetId, deps);
      return ApiResponse.success(deps.getAnalyticsWorkflowService()
          .transitionState(entityClass, targetId, (String) args[CommonConstant.ONE]));
    }
    return dispatchWorkflowContinuation(entityClass, methodName, deps);
  }

  /**
   * Dispatches numeric adjustments, batch filters, clone and custom derived queries.
   *
   * @param <E> entity type
   * @param entityClass target domain entity class
   * @param methodName invoked controller contract method name
   * @param deps bundled runtime proxy dependencies
   * @return operation response wrapper
   */
  @SuppressWarnings(CommonConstant.SUPPRESS_UNCHECKED)
  public <E> Object dispatchWorkflowContinuation(
      final Class<E> entityClass,
      final String methodName,
      final ProxyInvocationDependenciesHelper deps) {
    final Object[] args = ControllerProxyObjectUtil.resolveInvocationArgs();
    if (Objects.equals(methodName, CommonConstant.METHOD_ADJUST_NUMERIC_FIELD)) {
      final UUID targetId = (UUID) args[CommonConstant.ZERO];
      assertExistingOwnership(entityClass, targetId, deps);
      return ApiResponse.success(deps.getAnalyticsWorkflowService()
          .adjustNumericField(entityClass, targetId, (Map<String, String>) args[CommonConstant.ONE]));
    }
    if (Objects.equals(methodName, CommonConstant.METHOD_UPDATE_BATCH_BY_FILTER)) {
      final Map<String, String> params = (Map<String, String>) args[CommonConstant.ZERO];
      final DynamicQueryRequestDto queryDto = deps.getQueryParserHelper()
          .parseQueryRequest(CommonConstant.ZERO, CommonConstant.MAX_PAGE_SIZE, params);
      final DynamicQueryRequestDto securedDto =
          ControllerProxyContextUtil.applyRlsAndTenantSecurity(entityClass, queryDto, deps);
      final E patchPayload = ControllerProxyWriteCoercionUtil.coerceToEntity(args[CommonConstant.ONE], entityClass);
      injectTenantIdIfPresent(deps, patchPayload);
      return ApiResponse.success(
          deps.getAnalyticsWorkflowService().updateBatchByFilter(entityClass, securedDto, patchPayload));
    }
    if (Objects.equals(methodName, CommonConstant.METHOD_CLONE_ENTITY)) {
      final UUID sourceId = (UUID) args[CommonConstant.ZERO];
      assertExistingOwnership(entityClass, sourceId, deps);
      final E cloned = deps.getAnalyticsWorkflowService().cloneEntity(entityClass, sourceId);
      ControllerProxyWriteCoercionUtil.setCurrentHttpResponseStatus(StandardHttpStatus.CREATED.value());
      return ApiResponse.success(cloned);
    }
    return ApiResponse.success(
        deps.getAnalyticsWorkflowService().executeDerivedQuery(entityClass, methodName, args));
  }

  /** Verifies row-level and multi-tenant ownership for every ID in a batch deletion list. */
  public <E> void assertBatchExistingOwnership(
      final Class<E> entityClass, final List<UUID> ids, final ProxyInvocationDependenciesHelper deps) {
    if (Objects.isNull(ids)) {
      return;
    }
    if (!ControllerProxyContextUtil.isRecordSecurityCheckRequired(entityClass, deps)) {
      return;
    }
    for (final UUID targetId : ids) {
      if (Objects.nonNull(targetId)) {
        assertExistingOwnership(entityClass, targetId, deps);
      }
    }
  }

  /** Verifies existing record ownership (RLS and Multi-Tenant) prior to mutation or deletion. */
  public <E> void assertExistingOwnership(
      final Class<E> entityClass, final UUID targetId, final ProxyInvocationDependenciesHelper deps) {
    ControllerProxyContextUtil.assertExistingRecordOwnership(entityClass, targetId, deps);
  }

  /** Enforces multi-tenant security pre-flight before bulk imports. */
  public void requireActiveTenantForImport(
      final Class<?> entityClass, final ProxyInvocationDependenciesHelper deps) {
    if (Objects.nonNull(deps.getTenantSecurityFilterHelper())) {
      deps.getTenantSecurityFilterHelper().requireActiveTenantIfMultiTenant(entityClass);
    }
  }
}
