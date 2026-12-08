package io.github.natswarchuan.core.util;

import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.common.constant.FilterOperatorConstant;
import io.github.natswarchuan.common.dto.DynamicQueryRequestDto;
import io.github.natswarchuan.common.dto.FilterCriteriaDto;
import io.github.natswarchuan.common.util.ChildCollectionSyncUtil;
import io.github.natswarchuan.common.util.PureJavaBeanAccessorUtil;
import io.github.natswarchuan.core.annotation.MultiTenant;
import io.github.natswarchuan.core.helper.DynamicJpaExecutionHelper;
import io.github.natswarchuan.module.security.context.TenantContextHolder;
import java.util.ArrayList;
import jakarta.persistence.EntityManager;
import jakarta.persistence.criteria.CriteriaBuilder;
import jakarta.persistence.criteria.CriteriaQuery;
import jakarta.persistence.criteria.Root;
import java.lang.reflect.Field;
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
   * Appends active {@link MultiTenant} criteria onto {@code @UniqueField} queries so uniqueness
   * checks remain scoped within a single tenant when {@code @MultiTenant} is declared.
   *
   * @param entity target entity instance being validated
   * @param baseQuery base equality query built for the unique attribute
   * @return tenant-scoped query DTO (or {@code baseQuery} when entity is non-tenant)
   */
  public static DynamicQueryRequestDto appendTenantScopeIfPresent(
      final Object entity, final DynamicQueryRequestDto baseQuery) {
    if (Objects.isNull(entity)) {
      return baseQuery;
    }
    final MultiTenant multiTenant = entity.getClass().getAnnotation(MultiTenant.class);
    if (Objects.isNull(multiTenant)) {
      return baseQuery;
    }
    final String tenantField = multiTenant.tenantField();
    final String tenantVal = resolveTenantValueForUniqueScope(entity, tenantField);
    if (Objects.isNull(tenantVal)) {
      return baseQuery;
    }
    final List<FilterCriteriaDto> filters = new ArrayList<>(baseQuery.getFilters());
    filters.add(
        FilterCriteriaDto.builder()
            .fieldPath(tenantField)
            .operator(FilterOperatorConstant.OP_EQ)
            .rawValue(tenantVal)
            .build());
    return baseQuery.toBuilder().filters(filters).build();
  }

  /** Extracts active tenant identifier from entity field or bound {@link TenantContextHolder}. */
  public static String resolveTenantValueForUniqueScope(
      final Object entity, final String tenantField) {
    if (PureJavaBeanAccessorUtil.isReadableProperty(entity, tenantField)) {
      final Object propVal = PureJavaBeanAccessorUtil.getPropertyValue(entity, tenantField);
      if (Objects.nonNull(propVal)) {
        final String text = propVal.toString().trim();
        if (!text.isEmpty()) {
          return text;
        }
      }
    }
    if (TenantContextHolder.isTenantBound()) {
      return TenantContextHolder.getTenantId();
    }
    return null;
  }

  /**
   * Checks unique business attribute availability for {@code entity} scoped by active {@link
   * MultiTenant} discriminator when declared.
   *
   * @param jpaExecutionHelper JPA execution helper
   * @param field candidate unique business field
   * @param entity target entity instance being persisted
   */
  public static void assertUniqueFieldUnusedForEntity(
      final DynamicJpaExecutionHelper jpaExecutionHelper, final Field field, final Object entity) {
    final String val = readFieldStringValue(field, entity);
    if (Objects.isNull(val)) {
      return;
    }
    if (val.isBlank()) {
      return;
    }
    final DynamicQueryRequestDto baseQuery =
        ChildCollectionSyncUtil.buildSingleFieldEqualsQuery(field.getName(), val);
    final DynamicQueryRequestDto scopedQuery =
        appendTenantScopeIfPresent(entity, baseQuery).toBuilder().size(CommonConstant.TWO).build();
    final List<?> matches =
        jpaExecutionHelper.fetchMatchingRecords(entity.getClass(), scopedQuery, false);
    ChildCollectionSyncUtil.assertNoConflictingIdMatch(
        matches, ChildCollectionSyncUtil.extractEntityId(entity), field.getName());
  }

  /** Safely extracts string representation of a declared entity field via reflection. */
  public static String readFieldStringValue(final Field field, final Object entity) {
    if (!PureJavaBeanAccessorUtil.isReadableProperty(entity, field.getName())) {
      return null;
    }
    final Object raw = PureJavaBeanAccessorUtil.getPropertyValue(entity, field.getName());
    if (Objects.isNull(raw)) {
      return null;
    }
    return raw.toString();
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
