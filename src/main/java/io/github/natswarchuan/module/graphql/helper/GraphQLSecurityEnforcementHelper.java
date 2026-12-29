package io.github.natswarchuan.module.graphql.helper;

import io.github.natswarchuan.common.constant.LogConstant;
import io.github.natswarchuan.common.dto.DynamicQueryRequestDto;
import io.github.natswarchuan.core.annotation.AutoComponent;
import io.github.natswarchuan.core.helper.EntityCloneSnapshotHelper;
import io.github.natswarchuan.module.security.helper.EntitySecurityEvaluatorHelper;
import io.github.natswarchuan.module.security.helper.FieldSecurityMaskingHelper;
import io.github.natswarchuan.module.security.helper.RowLevelSecurityFilterHelper;
import io.github.natswarchuan.module.security.helper.TenantSecurityFilterHelper;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;
import lombok.extern.slf4j.Slf4j;

/**
 * Helper component enforcing RBAC entity security, multi-tenant isolation, Row-Level Security
 * (RLS), non-mutating snapshot isolation, and field-level data masking across GraphQL queries.
 *
 * @author NatswarChuan
 * @version 0.1.1
 * @since 2026-11-20
 */
@Slf4j
@AutoComponent
public final class GraphQLSecurityEnforcementHelper {

  private final TenantSecurityFilterHelper tenantSecurityFilterHelper;
  private final RowLevelSecurityFilterHelper rowLevelSecurityFilterHelper;
  private final FieldSecurityMaskingHelper fieldSecurityMaskingHelper;
  private final EntitySecurityEvaluatorHelper entitySecurityEvaluatorHelper;

  /** Backward-compatible constructor for tests without RBAC entity security evaluator wiring. */
  public GraphQLSecurityEnforcementHelper(
      final TenantSecurityFilterHelper tenantSecurityFilterHelper,
      final RowLevelSecurityFilterHelper rowLevelSecurityFilterHelper,
      final FieldSecurityMaskingHelper fieldSecurityMaskingHelper) {
    this(
        tenantSecurityFilterHelper,
        rowLevelSecurityFilterHelper,
        fieldSecurityMaskingHelper,
        null);
  }

  /** Primary DI constructor enforcing RBAC, tenant, RLS, and field-level masking. */
  public GraphQLSecurityEnforcementHelper(
      final TenantSecurityFilterHelper tenantSecurityFilterHelper,
      final RowLevelSecurityFilterHelper rowLevelSecurityFilterHelper,
      final FieldSecurityMaskingHelper fieldSecurityMaskingHelper,
      final EntitySecurityEvaluatorHelper entitySecurityEvaluatorHelper) {
    this.tenantSecurityFilterHelper = tenantSecurityFilterHelper;
    this.rowLevelSecurityFilterHelper = rowLevelSecurityFilterHelper;
    this.fieldSecurityMaskingHelper = fieldSecurityMaskingHelper;
    this.entitySecurityEvaluatorHelper = entitySecurityEvaluatorHelper;
  }

  /**
   * Evaluates RBAC and database policy access permissions before executing a GraphQL read operation.
   *
   * @param entityClass target domain entity class
   * @param operationName mapped controller read operation name
   */
  public void evaluateReadAccess(final Class<?> entityClass, final String operationName) {
    if (Objects.isNull(entityClass)) {
      return;
    }
    if (Objects.isNull(entitySecurityEvaluatorHelper)) {
      return;
    }
    entitySecurityEvaluatorHelper.evaluateSecurity(entityClass, operationName);
  }

  /**
   * Evaluates RBAC and database policy permissions before executing a GraphQL write mutation.
   *
   * @param entityClass target domain entity class
   * @param operationName mapped controller write operation name
   */
  public void evaluateWriteAccess(final Class<?> entityClass, final String operationName) {
    evaluateReadAccess(entityClass, operationName);
  }

  /**
   * Injects Row-Level Security and Multi-Tenant criteria filters into GraphQL queries.
   *
   * @param entityClass target domain entity class
   * @param queryDto incoming GraphQL query specification
   * @return security-constrained query DTO
   */
  public DynamicQueryRequestDto secureQueryRequest(
      final Class<?> entityClass, final DynamicQueryRequestDto queryDto) {
    log.debug(LogConstant.START_METHOD, LogConstant.OP_GRAPHQL_SECURITY);
    DynamicQueryRequestDto secured = queryDto;
    if (Objects.nonNull(rowLevelSecurityFilterHelper)) {
      secured = rowLevelSecurityFilterHelper.applyRowLevelSecurity(entityClass, secured);
    }
    if (Objects.nonNull(tenantSecurityFilterHelper)) {
      secured = tenantSecurityFilterHelper.applyTenantSecurity(entityClass, secured);
    }
    log.debug(LogConstant.FINISH_METHOD, LogConstant.OP_GRAPHQL_SECURITY);
    return secured;
  }

  /**
   * Enforces tenant and row-level ownership on a resolved single record before cloning onto a
   * detached snapshot and applying field-level security masking.
   *
   * @param entity retrieved domain entity instance
   * @param entityClass target entity class
   * @param cloneHelper entity snapshot clone helper
   * @return detached, field-masked entity snapshot or {@code null}
   */
  public Object assertAndSanitizeSingleEntity(
      final Object entity,
      final Class<?> entityClass,
      final EntityCloneSnapshotHelper cloneHelper) {
    if (Objects.isNull(entity)) {
      return null;
    }
    log.debug(LogConstant.START_METHOD, LogConstant.OP_GRAPHQL_SECURITY);
    if (Objects.nonNull(tenantSecurityFilterHelper)) {
      tenantSecurityFilterHelper.assertTenantOwnership(entity, entityClass);
    }
    if (Objects.nonNull(rowLevelSecurityFilterHelper)) {
      rowLevelSecurityFilterHelper.assertOwnership(entity, entityClass);
    }
    final Object detached = cloneIfPresent(entity, cloneHelper);
    final Object masked = maskIfPresent(detached);
    log.debug(LogConstant.FINISH_METHOD, LogConstant.OP_GRAPHQL_SECURITY);
    return masked;
  }

  /**
   * Clones loaded GraphQL list entities onto detached snapshots and applies field-level masking.
   *
   * @param <T> entity element type
   * @param entities raw query result list
   * @param cloneHelper entity snapshot clone helper
   * @return detached, field-masked list
   */
  public <T> List<T> sanitizeEntityList(
      final List<T> entities, final EntityCloneSnapshotHelper cloneHelper) {
    if (Objects.isNull(entities)) {
      return Collections.emptyList();
    }
    log.debug(LogConstant.START_METHOD, LogConstant.OP_GRAPHQL_SECURITY);
    final List<T> detachedList = new ArrayList<>(entities.size());
    for (final T item : entities) {
      detachedList.add(cloneIfPresent(item, cloneHelper));
    }
    final List<T> maskedList = maskListIfPresent(detachedList);
    log.debug(LogConstant.FINISH_METHOD, LogConstant.OP_GRAPHQL_SECURITY);
    return maskedList;
  }

  /**
   * Clones an entity onto a detached shallow copy when a clone helper is configured.
   *
   * @param <T> entity type
   * @param entity source entity
   * @param cloneHelper clone helper instance
   * @return detached entity snapshot
   */
  public <T> T cloneIfPresent(final T entity, final EntityCloneSnapshotHelper cloneHelper) {
    if (Objects.isNull(entity)) {
      return null;
    }
    if (Objects.isNull(cloneHelper)) {
      return entity;
    }
    return cloneHelper.createDetachedShallowCopy(entity);
  }

  /**
   * Applies field-level masking to a singular entity instance when masking is active.
   *
   * @param <T> entity type
   * @param entity detached entity instance
   * @return masked entity instance
   */
  public <T> T maskIfPresent(final T entity) {
    if (Objects.isNull(fieldSecurityMaskingHelper)) {
      return entity;
    }
    return fieldSecurityMaskingHelper.applyMasking(entity);
  }

  /** Exposes optional field-security masking helper for caller-scoped introspection queries. */
  public FieldSecurityMaskingHelper getFieldSecurityMaskingHelper() {
    return fieldSecurityMaskingHelper;
  }

  /**
   * Applies field-level masking across a detached entity list when masking is active.
   *
   * @param <T> entity type
   * @param entities detached entity list
   * @return masked entity list
   */
  public <T> List<T> maskListIfPresent(final List<T> entities) {
    if (Objects.isNull(fieldSecurityMaskingHelper)) {
      return entities;
    }
    return fieldSecurityMaskingHelper.applyMasking(entities);
  }
}
