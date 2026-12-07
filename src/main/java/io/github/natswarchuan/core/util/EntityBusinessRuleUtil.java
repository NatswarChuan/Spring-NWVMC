package io.github.natswarchuan.core.util;

import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.common.dto.DynamicQueryRequestDto;
import io.github.natswarchuan.common.util.ChildCollectionSyncUtil;
import io.github.natswarchuan.core.helper.DynamicJpaExecutionHelper;
import jakarta.persistence.EntityManager;
import jakarta.persistence.criteria.CriteriaBuilder;
import jakarta.persistence.criteria.CriteriaQuery;
import jakarta.persistence.criteria.Root;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

/**
 * Pure Java stateless utility supporting explicit primary-key collision lookups and security guards
 * for {@link io.github.natswarchuan.core.helper.EntityBusinessRuleEngineHelper}.
 *
 * @author NatswarChuan
 * @version 0.1.1
 * @since 2026-12-03
 */
public final class EntityBusinessRuleUtil {

  private EntityBusinessRuleUtil() {
    throw new UnsupportedOperationException(CommonConstant.MSG_UTILITY_CLASS);
  }

  /**
   * Looks up an existing entity by explicit primary key, falling back safely to soft-deleted rows.
   *
   * @param <E> entity type
   * @param jpaExecutionHelper JPA execution helper
   * @param entityClass target entity class
   * @param explicitId candidate primary key UUID
   * @return matching active or soft-deleted entity optional (never {@code null})
   */
  public static <E> Optional<E> findExistingOrSoftDeletedById(
      final DynamicJpaExecutionHelper jpaExecutionHelper,
      final Class<E> entityClass,
      final UUID explicitId) {
    final Optional<E> activeMatch =
        jpaExecutionHelper.findByIdWithEagerRelations(entityClass, explicitId);
    if (Objects.nonNull(activeMatch)) {
      if (activeMatch.isPresent()) {
        return activeMatch;
      }
    }
    final Optional<E> rawMatch =
        jpaExecutionHelper.findRawByIdIncludingSoftDeleted(entityClass, explicitId);
    if (Objects.isNull(rawMatch)) {
      return Optional.empty();
    }
    return rawMatch;
  }

  /**
   * Queries persistence storage for another record holding the same unique attribute value.
   *
   * @param <E> entity type
   * @param jpaExecutionHelper JPA execution helper
   * @param entityClass entity class
   * @param fieldName unique field name
   * @param value normalized field value
   * @param currentId current record primary key (nullable on creation)
   */
  public static <E> void assertUniqueFieldValueUnused(
      final DynamicJpaExecutionHelper jpaExecutionHelper,
      final Class<E> entityClass,
      final String fieldName,
      final String value,
      final UUID currentId) {
    final DynamicQueryRequestDto queryDto =
        ChildCollectionSyncUtil.buildSingleFieldEqualsQuery(fieldName, value);
    queryDto.setSize(CommonConstant.TWO);
    final List<E> existingMatches =
        jpaExecutionHelper.fetchMatchingRecords(entityClass, queryDto, false);
    ChildCollectionSyncUtil.assertNoConflictingIdMatch(existingMatches, currentId, fieldName);
  }

  /**
   * Queries an entity by primary key including soft-deleted rows via JPA criteria without default
   * deleted filter restrictions.
   *
   * @param <E> entity type
   * @param entityManager container JPA EntityManager
   * @param entityClass target entity class
   * @param id UUIDv7 primary key
   * @return optional matching entity
   */
  public static <E> Optional<E> findByIdIncludingDeleted(
      final EntityManager entityManager, final Class<E> entityClass, final UUID id) {
    final CriteriaBuilder cb = entityManager.getCriteriaBuilder();
    final CriteriaQuery<E> cq = cb.createQuery(entityClass);
    final Root<E> root = cq.from(entityClass);
    cq.select(root).distinct(true).where(cb.equal(root.get(CommonConstant.FIELD_ID), id));
    final List<E> results = entityManager.createQuery(cq).getResultList();
    if (results.isEmpty()) {
      return Optional.empty();
    }
    return Optional.of(results.get(CommonConstant.ZERO));
  }
}
