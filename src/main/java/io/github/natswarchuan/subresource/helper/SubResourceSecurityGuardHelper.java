package io.github.natswarchuan.subresource.helper;

import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.common.entity.BaseAuditEntity;
import io.github.natswarchuan.core.annotation.AutoComponent;
import io.github.natswarchuan.core.annotation.EntitySecurity;
import io.github.natswarchuan.core.annotation.MultiTenant;
import io.github.natswarchuan.core.bridge.RuntimeContext;
import io.github.natswarchuan.core.bridge.TransactionCallback;
import io.github.natswarchuan.core.bridge.TransactionRuntimeBridge;
import io.github.natswarchuan.exception.ProxyInvocationException;
import io.github.natswarchuan.exception.ResourceNotFoundException;
import io.github.natswarchuan.exception.SubResourceNotFoundException;
import io.github.natswarchuan.module.security.helper.EntitySecurityEvaluatorHelper;
import io.github.natswarchuan.module.security.helper.FieldSecurityMaskingHelper;
import io.github.natswarchuan.module.security.helper.RowLevelSecurityFilterHelper;
import io.github.natswarchuan.module.security.helper.TenantSecurityFilterHelper;
import io.github.natswarchuan.subresource.util.SubResourceSecurityGuardUtil;
import jakarta.persistence.Entity;
import java.util.Collection;
import java.util.Objects;
import lombok.RequiredArgsConstructor;

/**
 * Security and transaction coordinator for {@link NestedSubResourceTraversalHelper}, enforcing
 * active JPA transaction boundaries, root/child RBAC, {@code @MultiTenant} &amp; Row-Level Security
 * isolation, soft-delete hiding, and detached {@code @FieldSecurity} response masking.
 *
 * @author NatswarChuan
 * @version 0.1.2
 * @since 2026-12-08
 */
@AutoComponent
@RequiredArgsConstructor
public final class SubResourceSecurityGuardHelper {

  private final RuntimeContext runtimeContext;
  private final EntitySecurityEvaluatorHelper entitySecurityEvaluatorHelper;
  private final TenantSecurityFilterHelper tenantSecurityFilterHelper;
  private final RowLevelSecurityFilterHelper rowLevelSecurityFilterHelper;
  private final FieldSecurityMaskingHelper fieldSecurityMaskingHelper;

  /**
   * Executes sub-resource traversal inside a container transaction when available so lazy
   * associations initialize cleanly under {@code spring.jpa.open-in-view=false}.
   *
   * @param <T> result type
   * @param callback transactional execution callback
   * @return resolved result
   */
  public <T> T executeInsideTransaction(final TransactionCallback<T> callback) {
    try {
      return TransactionRuntimeBridge.executeInTransaction(runtimeContext, callback);
    } catch (final RuntimeException runtimeEx) {
      throw runtimeEx;
    } catch (final Throwable ex) {
      throw new ProxyInvocationException(CommonConstant.METHOD_NAVIGATE_SUB_RESOURCES, ex);
    }
  }

  /** Enforces soft-delete, RBAC, tenancy, and RLS ownership checks on the root entity. */
  public void assertRootEntityAccess(
      final Class<?> rootClass, final Object rootEntity, final String rootIdText) {
    if (SubResourceSecurityGuardUtil.isSoftDeletedEntity(rootEntity)) {
      throw new ResourceNotFoundException(rootClass.getSimpleName(), rootIdText);
    }
    enforceEntityIsolation(rootClass, rootEntity);
  }

  /** Enforces soft-delete and entity security checks on each intermediate/final child node. */
  public void assertChildAccessIfApplicable(final Object candidate, final String segment) {
    if (Objects.isNull(candidate)) {
      return;
    }
    if (candidate instanceof Collection<?>) {
      return;
    }
    final Class<?> candidateClass = candidate.getClass();
    if (!isSecuredDomainObject(candidateClass, candidate)) {
      return;
    }
    if (SubResourceSecurityGuardUtil.isSoftDeletedEntity(candidate)) {
      throw new SubResourceNotFoundException(candidateClass.getSimpleName(), segment);
    }
    enforceEntityIsolation(candidateClass, candidate);
  }

  /** Returns {@code true} when {@code candidate} carries entity or declarative security semantics. */
  public boolean isSecuredDomainObject(final Class<?> candidateClass, final Object candidate) {
    if (candidate instanceof BaseAuditEntity) {
      return true;
    }
    if (candidateClass.isAnnotationPresent(Entity.class)) {
      return true;
    }
    if (candidateClass.isAnnotationPresent(EntitySecurity.class)) {
      return true;
    }
    return candidateClass.isAnnotationPresent(MultiTenant.class);
  }

  /** Evaluates RBAC, tenant isolation, and row ownership on a single entity node. */
  public void enforceEntityIsolation(final Class<?> entityClass, final Object entity) {
    if (Objects.nonNull(entitySecurityEvaluatorHelper)) {
      entitySecurityEvaluatorHelper.evaluateSecurity(
          entityClass, CommonConstant.METHOD_NAVIGATE_SUB_RESOURCES);
    }
    if (Objects.nonNull(tenantSecurityFilterHelper)) {
      tenantSecurityFilterHelper.assertTenantOwnership(entity, entityClass);
    }
    if (Objects.nonNull(rowLevelSecurityFilterHelper)) {
      rowLevelSecurityFilterHelper.assertOwnership(entity, entityClass);
    }
  }

  /** Produces a detached masked copy of sub-resource response payloads prior to serialization. */
  public Object applyDetachedMasking(final Object payload) {
    if (Objects.isNull(fieldSecurityMaskingHelper)) {
      return payload;
    }
    if (Objects.isNull(payload)) {
      return null;
    }
    return fieldSecurityMaskingHelper.maskDetachedCopy(payload);
  }
}
