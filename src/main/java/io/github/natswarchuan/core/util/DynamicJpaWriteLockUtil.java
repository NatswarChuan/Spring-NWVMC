package io.github.natswarchuan.core.util;

import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.common.entity.BaseAuditEntity;
import io.github.natswarchuan.exception.ConflictBusinessException;
import io.github.natswarchuan.exception.ResourceNotFoundException;
import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;
import jakarta.persistence.LockTimeoutException;
import jakarta.persistence.PessimisticLockException;
import jakarta.persistence.criteria.CriteriaBuilder;
import jakarta.persistence.criteria.CriteriaQuery;
import jakarta.persistence.criteria.Predicate;
import jakarta.persistence.criteria.Root;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * Pure Java utility executing pessimistic write-lock criteria lookups filtered by active
 * non-deleted rows and mapping lock contention to HTTP 409 conflicts.
 *
 * @author NatswarChuan
 * @version 0.1.4
 * @since 2026-12-21
 */
public final class DynamicJpaWriteLockUtil {

  private DynamicJpaWriteLockUtil() {
    throw new UnsupportedOperationException(CommonConstant.MSG_UTILITY_CLASS);
  }

  /** Executes pessimistic-write criteria lookup filtered by {@code id} and {@code deleted=false}. */
  public static <E> E queryLockedActiveEntity(
      final EntityManager entityManager, final Class<E> entityClass, final UUID id) {
    final CriteriaBuilder cb = entityManager.getCriteriaBuilder();
    try {
      final CriteriaQuery<E> cq = cb.createQuery(entityClass);
      final Root<E> root = cq.from(entityClass);
      final List<Predicate> predicates = new ArrayList<>();
      predicates.add(cb.equal(root.get(CommonConstant.FIELD_ID), id));
      if (BaseAuditEntity.class.isAssignableFrom(entityClass)) {
        predicates.add(cb.isFalse(root.get(CommonConstant.FIELD_DELETED)));
      }
      cq.select(root).where(predicates.toArray(new Predicate[CommonConstant.ZERO]));
      final List<E> results =
          entityManager.createQuery(cq).setLockMode(LockModeType.PESSIMISTIC_WRITE).getResultList();
      if (results.isEmpty()) {
        throw new ResourceNotFoundException(entityClass.getSimpleName(), id.toString());
      }
      return results.get(CommonConstant.ZERO);
    } catch (final PessimisticLockException | LockTimeoutException lockEx) {
      throw new ConflictBusinessException(entityClass.getSimpleName(), lockEx.getMessage());
    }
  }

  /** Rejects soft-deleted entities loaded during write-lock transitions. */
  public static <E> void assertNotSoftDeleted(
      final Class<E> entityClass, final UUID id, final E entity) {
    if (!(entity instanceof BaseAuditEntity auditEntity)) {
      return;
    }
    if (Boolean.TRUE.equals(auditEntity.getDeleted())) {
      throw new ResourceNotFoundException(entityClass.getSimpleName(), id.toString());
    }
  }
}
