package io.github.natswarchuan.core.helper;

import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.common.constant.LogConstant;
import io.github.natswarchuan.common.dto.EntityDiffReportDto;
import io.github.natswarchuan.common.dto.EntityFieldDiffDto;
import io.github.natswarchuan.common.util.ReflectionMetadataCacheUtil;
import io.github.natswarchuan.core.annotation.AutoComponent;
import io.github.natswarchuan.core.service.DynamicEntityCrudService;
import io.github.natswarchuan.exception.ResourceNotFoundException;
import io.github.natswarchuan.module.security.helper.FieldSecurityMaskingHelper;
import jakarta.persistence.ManyToMany;
import jakarta.persistence.OneToMany;
import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.UUID;
import lombok.extern.slf4j.Slf4j;

/**
 * Enterprise state comparison helper providing reflective attribute diffing, difference
 * classification (MODIFIED, ADDED, REMOVED), and state change diagnostics, accelerated by {@link
 * ReflectionMetadataCacheUtil}.
 *
 * <p>Strictly conforms to Zero Hard-Code, Zero Private Method, and Flat Guard Clause rules.
 *
 * @author NatswarChuan
 * @version 0.0.1
 * @since 2026-11-07
 */
@Slf4j
@AutoComponent
public final class EntityDiffComparisonHelper {

  private final DynamicEntityCrudService crudService;
  private final FieldSecurityMaskingHelper fieldSecurityMaskingHelper;

  /**
   * Backward-compatible constructor for tests without field-security filtering.
   *
   * @param crudService dynamic CRUD service
   */
  public EntityDiffComparisonHelper(final DynamicEntityCrudService crudService) {
    this(crudService, null);
  }

  /**
   * Primary DI constructor suppressing confidential diff fields from unauthorized callers.
   *
   * @param crudService dynamic CRUD service
   * @param fieldSecurityMaskingHelper field-level security masking helper
   */
  public EntityDiffComparisonHelper(
      final DynamicEntityCrudService crudService,
      final FieldSecurityMaskingHelper fieldSecurityMaskingHelper) {
    this.crudService = crudService;
    this.fieldSecurityMaskingHelper = fieldSecurityMaskingHelper;
  }

  /**
   * Evaluates differences between source entity and target entity by their UUIDv7 identifiers.
   *
   * @param <E> entity type
   * @param entityClass target entity class
   * @param sourceId source entity identifier
   * @param targetId target entity identifier to compare against
   * @return {@link EntityDiffReportDto} encapsulating all differing fields
   */
  public <E> EntityDiffReportDto compareEntityDiff(
      final Class<E> entityClass, final UUID sourceId, final UUID targetId) {
    Objects.requireNonNull(entityClass);
    Objects.requireNonNull(sourceId);
    Objects.requireNonNull(targetId);
    log.info(
        LogConstant.START_ENTITY_OPERATION,
        LogConstant.OP_COMPARE_ENTITY_DIFF,
        entityClass.getSimpleName(),
        sourceId);

    final E sourceEntity = crudService.findById(entityClass, sourceId);
    validateSourceEntityPresent(entityClass.getSimpleName(), sourceEntity, sourceId);

    final E targetEntity = crudService.findById(entityClass, targetId);
    validateTargetEntityPresent(entityClass.getSimpleName(), targetEntity, targetId);

    final List<EntityFieldDiffDto> diffs =
        computeEntityFieldDiffs(entityClass, sourceEntity, targetEntity);

    final EntityDiffReportDto report =
        EntityDiffReportDto.builder()
            .sourceId(sourceId)
            .targetId(targetId)
            .entityName(entityClass.getSimpleName())
            .totalDifferences(diffs.size())
            .differences(diffs)
            .evaluatedAt(Instant.now())
            .build();

    log.info(
        LogConstant.FINISH_ENTITY_OPERATION,
        LogConstant.OP_COMPARE_ENTITY_DIFF,
        entityClass.getSimpleName());
    return report;
  }

  /**
   * Validates that the source entity instance is present in database.
   *
   * @param entityName entity class name
   * @param entity entity instance
   * @param id identifier
   */
  public void validateSourceEntityPresent(
      final String entityName, final Object entity, final UUID id) {
    if (Objects.isNull(entity)) {
      throw new ResourceNotFoundException(entityName, String.valueOf(id));
    }
  }

  /**
   * Validates that the target entity instance is present in database.
   *
   * @param entityName entity class name
   * @param entity entity instance
   * @param id identifier
   */
  public void validateTargetEntityPresent(
      final String entityName, final Object entity, final UUID id) {
    if (Objects.isNull(entity)) {
      throw new ResourceNotFoundException(entityName, String.valueOf(id));
    }
  }

  /**
   * Iterates through entity declared fields using O(1) cached hierarchy metadata and detects scalar
   * value discrepancies.
   *
   * @param <E> entity type
   * @param entityClass entity class
   * @param source source entity instance
   * @param target target entity instance
   * @return list of {@link EntityFieldDiffDto}
   */
  public <E> List<EntityFieldDiffDto> computeEntityFieldDiffs(
      final Class<E> entityClass, final E source, final E target) {
    final List<EntityFieldDiffDto> diffs = new ArrayList<>();
    final io.github.natswarchuan.core.dto.EntityRuleCheckContextDto pairCtx =
        io.github.natswarchuan.core.dto.EntityRuleCheckContextDto.builder()
            .source(source).target(target).diffs(diffs).build();
    for (final Field field : ReflectionMetadataCacheUtil.resolveAllHierarchyFields(entityClass)) {
      evaluateSingleFieldDiff(field, pairCtx);
    }
    return diffs;
  }

  /**
   * Evaluates a single reflective field for equality between source and target instances.
   *
   * @param field reflection field
   * @param ctx snapshot pair and destination difference list descriptor
   */
  public void evaluateSingleFieldDiff(
      final Field field, final io.github.natswarchuan.core.dto.EntityRuleCheckContextDto ctx) {
    if (!isComparableScalarField(field)) {
      return;
    }
    if (!canExposeDiffField(ctx.getSource().getClass(), field.getName())) {
      return;
    }
    field.trySetAccessible();
    final Object sourceVal = readFieldValueSafely(field, ctx.getSource());
    final Object targetVal = readFieldValueSafely(field, ctx.getTarget());

    if (Objects.equals(sourceVal, targetVal)) {
      return;
    }

    final String changeType = resolveChangeType(sourceVal, targetVal);
    ctx.getDiffs().add(
        EntityFieldDiffDto.builder()
            .fieldName(field.getName())
            .oldValue(Objects.toString(sourceVal, CommonConstant.EMPTY_STRING))
            .newValue(Objects.toString(targetVal, CommonConstant.EMPTY_STRING))
            .changeType(changeType)
            .build());
  }

  /**
   * Resolves difference change type based on presence of source and target values.
   *
   * @param sourceVal source value
   * @param targetVal target value
   * @return MODIFIED, ADDED, or REMOVED
   */
  public String resolveChangeType(final Object sourceVal, final Object targetVal) {
    if (Objects.isNull(sourceVal)) {
      return CommonConstant.DIFF_TYPE_ADDED;
    }
    if (Objects.isNull(targetVal)) {
      return CommonConstant.DIFF_TYPE_REMOVED;
    }
    return CommonConstant.DIFF_TYPE_MODIFIED;
  }

  /**
   * Checks whether field is a comparable scalar attribute (excluding static, one-to-many,
   * many-to-many).
   *
   * @param field reflection field
   * @return {@code true} if field is safe for comparison
   */
  public boolean isComparableScalarField(final Field field) {
    if (Modifier.isStatic(field.getModifiers())) {
      return false;
    }
    if (field.isAnnotationPresent(OneToMany.class)) {
      return false;
    }
    return !field.isAnnotationPresent(ManyToMany.class);
  }

  /** Checks whether caller holds field-level visibility for comparing a given attribute. */
  public boolean canExposeDiffField(final Class<?> entityClass, final String fieldName) {
    if (Objects.isNull(fieldSecurityMaskingHelper)) {
      return true;
    }
    return fieldSecurityMaskingHelper.canCallerViewField(entityClass, fieldName);
  }

  /**
   * Safely reads reflective field value handling IllegalAccessException.
   *
   * @param field target field
   * @param targetInstance instance
   * @return field value or null
   */
  public Object readFieldValueSafely(final Field field, final Object targetInstance) {
    try {
      return field.get(targetInstance);
    } catch (final IllegalAccessException ex) {
      log.warn(
          CommonConstant.STR_CANNOT_ACCESS_FIELD_DURING_ENTITY_DI,
          field.getName(),
          ex.getMessage(),
          ex);
      return null;
    }
  }
}
