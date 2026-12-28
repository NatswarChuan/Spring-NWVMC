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
    if (isPresentOptional(activeMatch)) {
      return activeMatch;
    }
    final Optional<E> rawMatch =
        jpaExecutionHelper.findRawByIdIncludingSoftDeleted(entityClass, explicitId);
    if (Objects.isNull(rawMatch)) {
      return Optional.empty();
    }
    return rawMatch;
  }

  /** Returns {@code true} when optional reference is non-null and holds a value. */
  public static <E> boolean isPresentOptional(final Optional<E> optional) {
    if (Objects.isNull(optional)) {
      return false;
    }
    return optional.isPresent();
  }

  /**
   * Queries persistence storage for another record holding the same unique attribute value.
   *
   * @param ctx unique-field check context descriptor
   */
  public static void assertUniqueFieldValueUnused(
      final io.github.natswarchuan.core.dto.EntityRuleCheckContextDto ctx) {
    final DynamicQueryRequestDto queryDto =
        ChildCollectionSyncUtil.buildSingleFieldEqualsQuery(ctx.getFieldName(), ctx.getValue());
    queryDto.setSize(CommonConstant.TWO);
    final List<?> existingMatches =
        ctx.getJpaExecutionHelper().fetchMatchingRecords(ctx.getEntityClass(), queryDto, false);
    ChildCollectionSyncUtil.assertNoConflictingIdMatch(
        existingMatches, ctx.getCurrentId(), ctx.getFieldName());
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
    final String entityTenant = readNonEmptyTenantProperty(entity, tenantField);
    if (Objects.nonNull(entityTenant)) {
      return entityTenant;
    }
    if (TenantContextHolder.isTenantBound()) {
      return TenantContextHolder.getTenantId();
    }
    return null;
  }

  /** Reads a trimmed non-empty tenant property string from {@code entity}, or {@code null}. */
  public static String readNonEmptyTenantProperty(
      final Object entity, final String tenantField) {
    if (!PureJavaBeanAccessorUtil.isReadableProperty(entity, tenantField)) {
      return null;
    }
    final Object propVal = PureJavaBeanAccessorUtil.getPropertyValue(entity, tenantField);
    if (Objects.isNull(propVal)) {
      return null;
    }
    final String text = propVal.toString().trim();
    if (text.isEmpty()) {
      return null;
    }
    return text;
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

  /** Deduplicates {@code @AutoSlug(unique = true)} fields against active tenant-scoped DB rows. */
  public static <E> void deduplicateUniqueAutoSlugs(
      final DynamicJpaExecutionHelper jpaExecutionHelper,
      final Class<E> entityClass,
      final E payload) {
    for (final Field field :
        io.github.natswarchuan.common.util.ReflectionMetadataCacheUtil.resolveAnnotatedFields(
            entityClass, io.github.natswarchuan.core.annotation.AutoSlug.class)) {
      deduplicateSingleSlugField(
          io.github.natswarchuan.core.dto.EntityRuleCheckContextDto.builder()
              .jpaExecutionHelper(jpaExecutionHelper)
              .entityClass(entityClass)
              .field(field)
              .source(payload)
              .build());
    }
  }

  /** Resolves numeric collision suffix for one {@code @AutoSlug(unique = true)} field. */
  public static void deduplicateSingleSlugField(
      final io.github.natswarchuan.core.dto.EntityRuleCheckContextDto ctx) {
    final Field field = ctx.getField();
    final io.github.natswarchuan.core.annotation.AutoSlug slugAnn =
        field.getAnnotation(io.github.natswarchuan.core.annotation.AutoSlug.class);
    if (Objects.isNull(slugAnn)) {
      return;
    }
    if (!slugAnn.unique()) {
      return;
    }
    final String currentSlug = readFieldStringValue(field, ctx.getSource());
    if (Objects.isNull(currentSlug)) {
      return;
    }
    if (currentSlug.isBlank()) {
      return;
    }
    final String resolved =
        io.github.natswarchuan.common.util.EntityAutoValueFormulaUtil.resolveUniqueSlugCandidate(
            currentSlug, candidate -> hasRecordWithFieldValue(ctx, candidate));
    io.github.natswarchuan.common.util.EntityAutoValueFormulaUtil.writeFieldValue(
        field, ctx.getSource(), resolved);
  }

  /** Checks whether another active record (scoped by tenant) already holds {@code candidate}. */
  public static boolean hasRecordWithFieldValue(
      final io.github.natswarchuan.core.dto.EntityRuleCheckContextDto ctx,
      final String candidate) {
    final DynamicQueryRequestDto base =
        ChildCollectionSyncUtil.buildSingleFieldEqualsQuery(ctx.getField().getName(), candidate);
    final DynamicQueryRequestDto scoped = appendTenantScopeIfPresent(ctx.getSource(), base);
    return !ctx.getJpaExecutionHelper()
        .fetchMatchingRecords(ctx.getEntityClass(), scoped, false)
        .isEmpty();
  }
}
