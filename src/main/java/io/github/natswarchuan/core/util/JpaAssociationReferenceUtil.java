package io.github.natswarchuan.core.util;

import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.common.entity.BaseAuditEntity;
import io.github.natswarchuan.common.util.PureJavaBeanAccessorUtil;
import io.github.natswarchuan.common.util.ReflectionMetadataCacheUtil;
import io.github.natswarchuan.core.annotation.MultiTenant;
import io.github.natswarchuan.exception.AccessDeniedBusinessException;
import io.github.natswarchuan.exception.ResourceNotFoundException;
import io.github.natswarchuan.module.security.context.TenantContextHolder;
import jakarta.persistence.EntityManager;
import jakarta.persistence.ManyToMany;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToOne;
import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import org.hibernate.Hibernate;
import org.hibernate.proxy.HibernateProxy;

/**
 * Pure JPA utility resolving detached {@code @ManyToOne}, {@code @OneToOne}, and
 * {@code @ManyToMany} foreign-key stub payloads ({@code id != null && version == null}) into
 * managed proxies via {@link EntityManager#getReference}, eliminating false {@code
 * TransientPropertyValueException} errors when optimistic locking {@code @Version} is enabled on
 * {@link BaseAuditEntity}.
 *
 * @author NatswarChuan
 * @version 0.0.3
 * @since 2026-11-20
 */
public final class JpaAssociationReferenceUtil {

  private JpaAssociationReferenceUtil() {
    throw new UnsupportedOperationException(CommonConstant.MSG_UTILITY_CLASS);
  }

  /**
   * Binds detached singular and many-to-many association FK stubs on {@code payload} to managed
   * Hibernate proxies.
   *
   * @param <E> entity type
   * @param entityManager active JPA {@link EntityManager}
   * @param entityClass domain entity class
   * @param payload target entity instance prior to merge
   */
  public static <E> void resolveSingularEntityReferences(
      final EntityManager entityManager, final Class<E> entityClass, final E payload) {
    if (Objects.isNull(entityManager)) {
      return;
    }
    if (Objects.isNull(entityClass)) {
      return;
    }
    if (Objects.isNull(payload)) {
      return;
    }
    for (final Field field : ReflectionMetadataCacheUtil.resolveAllHierarchyFields(entityClass)) {
      if (isSingularAssociationField(field)) {
        bindAssociationReferenceIfNeeded(entityManager, field, payload);
      }
      if (field.isAnnotationPresent(ManyToMany.class)) {
        bindCollectionReferencesIfNeeded(entityManager, field, payload);
      }
    }
  }

  /**
   * Checks whether a field represents a singular JPA to-one entity association.
   *
   * @param field candidate field
   * @return {@code true} if annotated with {@link ManyToOne} or {@link OneToOne}
   */
  public static boolean isSingularAssociationField(final Field field) {
    if (field.isAnnotationPresent(ManyToOne.class)) {
      return true;
    }
    return field.isAnnotationPresent(OneToOne.class);
  }

  /**
   * Replaces a detached stub FK entity reference ({@code id != null && version == null}) with an
   * active Hibernate reference proxy.
   *
   * @param <E> owner entity type
   * @param entityManager active JPA {@link EntityManager}
   * @param field singular association field
   * @param payload owning entity instance
   */
  public static <E> void bindAssociationReferenceIfNeeded(
      final EntityManager entityManager, final Field field, final E payload) {
    final String fieldName = field.getName();
    if (!PureJavaBeanAccessorUtil.isReadableProperty(payload, fieldName)) {
      return;
    }
    if (!PureJavaBeanAccessorUtil.isWritableProperty(payload, fieldName)) {
      return;
    }
    final Object assoc = PureJavaBeanAccessorUtil.getPropertyValue(payload, fieldName);
    if (isDetachedStubReference(assoc)) {
      final BaseAuditEntity auditAssoc = (BaseAuditEntity) assoc;
      final Object managedRef = entityManager.getReference(field.getType(), auditAssoc.getId());
      initializeProxySafely(managedRef);
      validateManagedAssociationTarget(field.getType(), managedRef, auditAssoc.getId());
      PureJavaBeanAccessorUtil.setPropertyValue(payload, fieldName, managedRef);
    }
  }

  /**
   * Resolves stub {@link BaseAuditEntity} entries inside {@code @ManyToMany} collections to
   * managed JPA reference proxies.
   *
   * @param <E> owner entity type
   * @param entityManager active JPA {@link EntityManager}
   * @param field many-to-many collection field
   * @param payload owning entity instance
   */
  public static <E> void bindCollectionReferencesIfNeeded(
      final EntityManager entityManager, final Field field, final E payload) {
    final String fieldName = field.getName();
    if (!PureJavaBeanAccessorUtil.isReadableProperty(payload, fieldName)) {
      return;
    }
    if (!PureJavaBeanAccessorUtil.isWritableProperty(payload, fieldName)) {
      return;
    }
    final Object rawValue = PureJavaBeanAccessorUtil.getPropertyValue(payload, fieldName);
    if (!(rawValue instanceof Collection<?> collection)) {
      return;
    }
    if (collection.isEmpty()) {
      return;
    }
    final Collection<Object> resolved = allocateMatchingCollection(collection);
    boolean changed = false;
    for (final Object element : collection) {
      if (isDetachedStubReference(element)) {
        final BaseAuditEntity auditElem = (BaseAuditEntity) element;
        final Object managedElem =
            entityManager.getReference(element.getClass(), auditElem.getId());
        initializeProxySafely(managedElem);
        validateManagedAssociationTarget(element.getClass(), managedElem, auditElem.getId());
        resolved.add(managedElem);
        changed = true;
      } else {
        resolved.add(element);
      }
    }
    if (changed) {
      PureJavaBeanAccessorUtil.setPropertyValue(payload, fieldName, resolved);
    }
  }

  /**
   * Initializes a real {@link HibernateProxy} while the transactional session is still active so
   * serialized JSON responses do not fail with {@code LazyInitializationException} under {@code
   * open-in-view: false}.
   *
   * @param reference resolved entity reference or test stub
   */
  public static void initializeProxySafely(final Object reference) {
    if (reference instanceof HibernateProxy) {
      Hibernate.initialize(reference);
    }
  }

  /**
   * Verifies that a referenced association target is neither soft-deleted nor owned by another
   * active multi-tenant workspace.
   *
   * @param targetClass declared association entity class
   * @param managedRef resolved managed proxy or entity instance
   * @param targetId association identifier
   */
  public static void validateManagedAssociationTarget(
      final Class<?> targetClass, final Object managedRef, final Object targetId) {
    if (Objects.isNull(managedRef)) {
      return;
    }
    assertNotSoftDeletedReference(targetClass, managedRef, targetId);
    assertAssociationTenantAlignment(targetClass, managedRef);
  }

  /** Rejects soft-deleted {@link BaseAuditEntity} association references. */
  public static void assertNotSoftDeletedReference(
      final Class<?> targetClass, final Object managedRef, final Object targetId) {
    if (!(managedRef instanceof BaseAuditEntity managedAudit)) {
      return;
    }
    if (Boolean.TRUE.equals(managedAudit.getDeleted())) {
      throw new ResourceNotFoundException(targetClass.getSimpleName(), String.valueOf(targetId));
    }
  }

  /** Enforces {@link MultiTenant} boundaries when linking a managed FK association target. */
  public static void assertAssociationTenantAlignment(
      final Class<?> targetClass, final Object managedRef) {
    final MultiTenant multiTenant = targetClass.getAnnotation(MultiTenant.class);
    if (Objects.isNull(multiTenant)) {
      return;
    }
    if (!TenantContextHolder.isTenantBound()) {
      return;
    }
    final String tenantField = multiTenant.tenantField();
    if (!PureJavaBeanAccessorUtil.isReadableProperty(managedRef, tenantField)) {
      return;
    }
    final Object assocTenant = PureJavaBeanAccessorUtil.getPropertyValue(managedRef, tenantField);
    if (Objects.isNull(assocTenant)) {
      return;
    }
    final String activeTenant = TenantContextHolder.getTenantId();
    if (!Objects.equals(String.valueOf(assocTenant), activeTenant)) {
      throw new AccessDeniedBusinessException(targetClass.getSimpleName(), tenantField);
    }
  }

  /**
   * Checks whether an entity reference represents a stub carrying a non-null primary key and null
   * optimistic-lock version.
   *
   * @param candidate association element object
   * @return {@code true} if stub should be resolved via {@link EntityManager#getReference}
   */
  public static boolean isDetachedStubReference(final Object candidate) {
    if (!(candidate instanceof BaseAuditEntity auditEntity)) {
      return false;
    }
    if (Objects.isNull(auditEntity.getId())) {
      return false;
    }
    return Objects.isNull(auditEntity.getVersion());
  }

  /**
   * Allocates an empty mutable collection preserving {@link Set} vs {@link List} contract.
   *
   * @param source original collection instance
   * @return newly allocated {@link LinkedHashSet} or {@link ArrayList}
   */
  public static Collection<Object> allocateMatchingCollection(final Collection<?> source) {
    if (source instanceof Set<?>) {
      return new LinkedHashSet<>();
    }
    return new ArrayList<>(source.size());
  }
}
