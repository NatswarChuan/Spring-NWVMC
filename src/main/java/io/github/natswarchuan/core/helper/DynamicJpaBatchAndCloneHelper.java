package io.github.natswarchuan.core.helper;

import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.common.constant.EnterpriseOperationConstant;
import io.github.natswarchuan.common.constant.LogConstant;
import io.github.natswarchuan.common.entity.BaseAuditEntity;
import io.github.natswarchuan.common.util.EntityCloneFieldUtil;
import io.github.natswarchuan.common.util.EntityPropertyGuardUtil;
import io.github.natswarchuan.common.util.ReflectionMetadataCacheUtil;
import io.github.natswarchuan.common.util.UuidUtil;
import io.github.natswarchuan.common.dto.DynamicQueryRequestDto;
import io.github.natswarchuan.exception.ProxyInvocationException;
import io.github.natswarchuan.exception.ResourceNotFoundException;
import io.github.natswarchuan.module.event.helper.EntityEventPublisherHelper;
import io.github.natswarchuan.core.annotation.AutoCode;
import io.github.natswarchuan.core.annotation.StateMachine;
import jakarta.persistence.EntityManager;
import jakarta.persistence.Id;
import jakarta.persistence.ManyToMany;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Version;
import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import lombok.extern.slf4j.Slf4j;
import io.github.natswarchuan.core.annotation.AutoComponent;
import io.github.natswarchuan.common.util.PureJavaBeanAccessorUtil;

/**
 * Helper executing batch update operations, entity cloning, singular upsert, and bulk upsert.
 *
 * @author NatswarChuan
 */
@Slf4j
@AutoComponent
public final class DynamicJpaBatchAndCloneHelper {

  private final EntityManager entityManager;
  private final DynamicJpaExecutionHelper jpaExecutionHelper;
  private final EntityBusinessRuleEngineHelper businessRuleEngineHelper;
  private final EntityEventPublisherHelper eventPublisherHelper;

  /** Standalone constructor without optional domain event publication wiring. */
  public DynamicJpaBatchAndCloneHelper(
      final EntityManager entityManager,
      final DynamicJpaExecutionHelper jpaExecutionHelper,
      final EntityBusinessRuleEngineHelper businessRuleEngineHelper) {
    this(entityManager, jpaExecutionHelper, businessRuleEngineHelper, null);
  }

  /** Primary DI constructor publishing created/updated events on batch, upsert, and clone writes. */
  public DynamicJpaBatchAndCloneHelper(
      final EntityManager entityManager,
      final DynamicJpaExecutionHelper jpaExecutionHelper,
      final EntityBusinessRuleEngineHelper businessRuleEngineHelper,
      final EntityEventPublisherHelper eventPublisherHelper) {
    this.entityManager = entityManager;
    this.jpaExecutionHelper = jpaExecutionHelper;
    this.businessRuleEngineHelper = businessRuleEngineHelper;
    this.eventPublisherHelper = eventPublisherHelper;
  }

  /** Performs a batch partial update on all entity records matching dynamic filter criteria. */
  public <E> List<E> executeBatchUpdateByFilter(
      final Class<E> entityClass, final DynamicQueryRequestDto queryRequest, final E patchPayload) {
    final List<E> targets =
        jpaExecutionHelper.fetchMatchingRecords(entityClass, queryRequest, false);
    jpaExecutionHelper.resolveSingularEntityReferences(entityClass, patchPayload);
    final List<E> updatedList = new ArrayList<>();
    for (final E entityItem : targets) {
      businessRuleEngineHelper.prepareAndValidateBeforeUpdate(entityClass, entityItem, patchPayload);
      updatedList.add(entityManager.merge(entityItem));
    }
    entityManager.flush();
    if (Objects.nonNull(eventPublisherHelper)) {
      eventPublisherHelper.publishBatchUpdated(updatedList, entityClass);
    }
    return updatedList;
  }

  /** Executes a singular upsert operation creating or updating by unique business keys. */
  public <E> E executeUpsert(final Class<E> entityClass, final E payload) {
    jpaExecutionHelper.resolveSingularEntityReferences(entityClass, payload);
    final Optional<E> existingOpt =
        businessRuleEngineHelper.findExistingByUniqueFields(entityClass, payload);
    if (!existingOpt.isPresent()) {
      businessRuleEngineHelper.prepareAndValidateBeforeCreate(entityClass, payload);
      entityManager.persist(payload);
      entityManager.flush();
      publishCreatedIfWired(payload, entityClass);
      return payload;
    }
    final E existing = existingOpt.get();
    businessRuleEngineHelper.prepareAndValidateBeforeUpdate(entityClass, existing, payload);
    final E saved = entityManager.merge(existing);
    entityManager.flush();
    publishUpdatedIfWired(saved, entityClass);
    return saved;
  }

  /** Publishes a created entity event when {@link EntityEventPublisherHelper} is wired. */
  public <E> void publishCreatedIfWired(final E entity, final Class<E> entityClass) {
    if (Objects.nonNull(eventPublisherHelper)) {
      eventPublisherHelper.publishCreated(entity, entityClass);
    }
  }

  /** Publishes an updated entity event when {@link EntityEventPublisherHelper} is wired. */
  public <E> void publishUpdatedIfWired(final E entity, final Class<E> entityClass) {
    if (Objects.nonNull(eventPublisherHelper)) {
      eventPublisherHelper.publishUpdated(entity, entityClass);
    }
  }

  /** Executes a bulk upsert operation for a list of entities within a single transaction. */
  public <E> List<E> executeUpsertBatch(final Class<E> entityClass, final List<E> payloads) {
    final List<E> results = new ArrayList<>();
    for (final E payload : payloads) {
      results.add(executeUpsert(entityClass, payload));
    }
    return results;
  }

  /** Clones an existing entity with fresh UUIDv7, auto-code, and reset initial state. */
  public <E> E executeCloneEntity(final Class<E> entityClass, final UUID sourceId) {
    final E source = jpaExecutionHelper.findByIdWithEagerRelations(entityClass, sourceId)
        .orElseThrow(
            () -> new ResourceNotFoundException(entityClass.getSimpleName(), sourceId.toString())
        );
    final E clone = instantiateEmptyEntity(entityClass);
    copyCloneableFields(entityClass, source, clone);
    EntityCloneFieldUtil.preserveMultiTenantValue(entityClass, source, clone);
    if (clone instanceof BaseAuditEntity auditClone) {
      auditClone.setId(UuidUtil.generateUuidV7());
      auditClone.setCreatedAt(LocalDateTime.now(java.time.ZoneOffset.UTC));
      auditClone.setUpdatedAt(null);
      auditClone.setCreatedBy(null);
      auditClone.setUpdatedBy(null);
      auditClone.setDeleted(Boolean.FALSE);
      auditClone.setVersion(null);
    }
    businessRuleEngineHelper.prepareAndValidateBeforeCreate(entityClass, clone);
    entityManager.persist(clone);
    entityManager.flush();
    if (Objects.nonNull(eventPublisherHelper)) {
      eventPublisherHelper.publishCreated(clone, entityClass);
    }
    return clone;
  }

  /**
   * Instantiates a new empty instance of the entity class for cloning.
   *
   * @param <E> the entity type
   * @param entityClass the entity class
   * @return the newly instantiated empty entity
   * @throws ProxyInvocationException if instantiation fails
   */
  public <E> E instantiateEmptyEntity(final Class<E> entityClass) {
    try {
      final java.lang.reflect.Constructor<?> ctor =
          ReflectionMetadataCacheUtil.resolveConstructor(entityClass);
      if (Objects.isNull(ctor)) {
        throw new ProxyInvocationException(
            entityClass.getSimpleName(), CommonConstant.METHOD_CLONE_ENTITY);
      }
      @SuppressWarnings(CommonConstant.SUPPRESS_UNCHECKED)
      final E instance = (E) ctor.newInstance();
      return instance;
    } catch (final ReflectiveOperationException ex) {
      log.error(LogConstant.LOG_UNEXPECTED_EXCEPTION, ex.getMessage(), ex);
      throw new ProxyInvocationException(
          entityClass.getSimpleName(),
          CommonConstant.METHOD_CLONE_ENTITY
      );
    }
  }

  /**
   * Copies cloneable scalar attributes from the source entity to the clone instance.
   *
   * @param <E> the entity type
   * @param entityClass the entity class
   * @param source the source entity
   * @param clone the target clone entity
   */
  public <E> void copyCloneableFields(
      final Class<E> entityClass,
      final E source,
      final E clone) {
    final String shortSuffix = EntityCloneFieldUtil.generateRandomCloneSuffix();
    for (final Field field : ReflectionMetadataCacheUtil.resolveAllHierarchyFields(entityClass)) {
      copySingleFieldForClone(field, source, clone);
      adjustClonedFieldForUniquenessAndState(field, clone, shortSuffix);
    }
  }

  /**
   * Copies an individual property value from source to clone if readable and writable.
   *
   * @param <E> the entity type
   * @param field the field to copy
   * @param source the source entity
   * @param clone the target clone entity
   */
  public <E> void copySingleFieldForClone(
      final Field field,
      final E source,
      final E clone) {
    if (Modifier.isStatic(field.getModifiers())) {
      return;
    }
    if (Modifier.isFinal(field.getModifiers())) {
      return;
    }
    if (field.isAnnotationPresent(Id.class)) {
      return;
    }
    if (field.isAnnotationPresent(Version.class)) {
      return;
    }
    if (field.isAnnotationPresent(OneToMany.class)) {
      return;
    }
    if (field.isAnnotationPresent(ManyToMany.class)) {
      return;
    }
    final String propName = field.getName();
    if (EntityPropertyGuardUtil.isImmutableSystemProperty(propName)) {
      return;
    }
    if (!PureJavaBeanAccessorUtil.isReadableProperty(source, propName)) {
      return;
    }
    if (PureJavaBeanAccessorUtil.isWritableProperty(clone, propName)) {
      PureJavaBeanAccessorUtil.setPropertyValue(
          clone,
          propName,
          PureJavaBeanAccessorUtil.getPropertyValue(source, propName)
      );
    }
  }

  /**
   * Resets auto-code, state machine, and unique key attributes on the cloned entity.
   *
   * @param <E> the entity type
   * @param field the entity field
   * @param clone the target clone entity
   * @param shortSuffix the short unique suffix
   */
  public <E> void adjustClonedFieldForUniquenessAndState(
      final Field field,
      final E clone,
      final String shortSuffix) {
    if (field.isAnnotationPresent(AutoCode.class)) {
      businessRuleEngineHelper.writeFieldValue(field, clone, null);
      return;
    }
    final StateMachine stateMachine = field.getAnnotation(StateMachine.class);
    if (Objects.nonNull(stateMachine)) {
      businessRuleEngineHelper.writeFieldValue(field, clone, stateMachine.initial());
      return;
    }
    if (!businessRuleEngineHelper.isUniqueBusinessField(field)) {
      return;
    }
    final String currentVal = businessRuleEngineHelper.readFieldAsString(field, clone);
    if (businessRuleEngineHelper.isNotBlankString(currentVal)) {
      businessRuleEngineHelper.writeFieldValue(
          field,
          clone,
          currentVal + EnterpriseOperationConstant.CLONE_SUFFIX + shortSuffix
      );
    }
  }
}
