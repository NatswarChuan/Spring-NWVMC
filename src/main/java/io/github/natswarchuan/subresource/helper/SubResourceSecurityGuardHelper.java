package io.github.natswarchuan.subresource.helper;

import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.common.dto.DynamicQueryRequestDto;
import io.github.natswarchuan.common.dto.FilterCriteriaDto;
import io.github.natswarchuan.common.entity.BaseAuditEntity;
import io.github.natswarchuan.common.util.JpaProxyUnwrapUtil;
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
import io.github.natswarchuan.module.security.util.FieldSecurityQueryGuardUtil;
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

  /** Enforces soft-delete and entity security checks on single or collection child nodes. */
  public void assertChildAccessIfApplicable(final Object candidate, final String segment) {
    if (Objects.isNull(candidate)) {
      return;
    }
    if (candidate instanceof Collection<?> collection) {
      for (final Object element : collection) {
        assertSingleChildAccess(element, segment);
      }
      return;
    }
    assertSingleChildAccess(candidate, segment);
  }

  /** Enforces soft-delete and RBAC/tenancy/RLS checks on a single unwrapped child entity. */
  public void assertSingleChildAccess(final Object rawCandidate, final String segment) {
    if (Objects.isNull(rawCandidate)) {
      return;
    }
    final Class<?> candidateClass = JpaProxyUnwrapUtil.resolveRealEntityClass(rawCandidate);
    final Object candidate = JpaProxyUnwrapUtil.unwrapIfProxy(rawCandidate);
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

  /** Evaluates RBAC, tenant isolation, and row ownership on a single unwrapped entity node. */
  public void enforceEntityIsolation(final Class<?> rawEntityClass, final Object rawEntity) {
    final Class<?> entityClass = resolveEffectiveEntityClass(rawEntityClass, rawEntity);
    final Object entity = JpaProxyUnwrapUtil.unwrapIfProxy(rawEntity);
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

  /** Resolves real persistent class behind a proxy, favoring explicit class when non-proxy. */
  public Class<?> resolveEffectiveEntityClass(
      final Class<?> rawEntityClass, final Object rawEntity) {
    if (JpaProxyUnwrapUtil.isProxyClass(rawEntityClass)) {
      return JpaProxyUnwrapUtil.resolveRealEntityClass(rawEntity);
    }
    if (Objects.nonNull(rawEntityClass)) {
      return rawEntityClass;
    }
    return JpaProxyUnwrapUtil.resolveRealEntityClass(rawEntity);
  }

  /** Verifies filter and sort paths on a sub-resource collection are readable by the caller. */
  public void assertCollectionQueryReadable(
      final Collection<?> collection, final DynamicQueryRequestDto queryDto) {
    if (Objects.isNull(fieldSecurityMaskingHelper)) {
      return;
    }
    if (Objects.isNull(queryDto)) {
      return;
    }
    final Class<?> elementClass = resolveFirstElementEntityClass(collection);
    if (Objects.isNull(elementClass)) {
      return;
    }
    if (Objects.nonNull(queryDto.getFilters())) {
      for (final FilterCriteriaDto criteria : queryDto.getFilters()) {
        FieldSecurityQueryGuardUtil.assertFieldPathReadable(
            fieldSecurityMaskingHelper, elementClass, criteria.getFieldPath());
      }
    }
    FieldSecurityQueryGuardUtil.assertFieldPathReadable(
        fieldSecurityMaskingHelper, elementClass, queryDto.getSortField());
  }

  /** Resolves real entity class of the first non-null element inside a sub-resource collection. */
  public Class<?> resolveFirstElementEntityClass(final Collection<?> collection) {
    if (Objects.isNull(collection)) {
      return null;
    }
    for (final Object element : collection) {
      if (Objects.nonNull(element)) {
        return JpaProxyUnwrapUtil.resolveRealEntityClass(element);
      }
    }
    return null;
  }

  /** Verifies caller read access against generic element type even when a collection is empty. */
  public void assertEmptyCollectionReadable(final Object parent, final String propertyName) {
    if (Objects.isNull(parent)) {
      return;
    }
    if (Objects.isNull(entitySecurityEvaluatorHelper)) {
      return;
    }
    final Class<?> parentClass = JpaProxyUnwrapUtil.resolveRealEntityClass(parent);
    final java.lang.reflect.Field field =
        io.github.natswarchuan.common.util.ReflectionMetadataCacheUtil.resolveFieldByName(
            parentClass, propertyName);
    if (Objects.isNull(field)) {
      return;
    }
    if (!(field.getGenericType() instanceof java.lang.reflect.ParameterizedType pt)) {
      return;
    }
    final java.lang.reflect.Type[] args = pt.getActualTypeArguments();
    if (args.length == CommonConstant.ZERO) {
      return;
    }
    if (!(args[CommonConstant.ZERO] instanceof Class<?> elementClass)) {
      return;
    }
    if (elementClass.isAnnotationPresent(Entity.class)) {
      entitySecurityEvaluatorHelper.evaluateSecurity(
          elementClass, CommonConstant.METHOD_NAVIGATE_SUB_RESOURCES);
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
