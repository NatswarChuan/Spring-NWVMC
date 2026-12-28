package io.github.natswarchuan.core.helper;

import io.github.natswarchuan.common.constant.ApiEndpointConstant;
import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.common.constant.EnterpriseOperationConstant;
import io.github.natswarchuan.common.entity.EntityBusinessLifecycle;
import io.github.natswarchuan.common.entity.BaseAuditEntity;
import io.github.natswarchuan.common.util.EntityBeanMergeUtil;
import io.github.natswarchuan.common.util.EntityNumericWorkflowUtil;
import io.github.natswarchuan.common.util.EntityStateMachineUtil;
import io.github.natswarchuan.common.util.PureJavaBeanAccessorUtil;
import io.github.natswarchuan.common.util.ReflectionMetadataCacheUtil;
import io.github.natswarchuan.core.annotation.AutoComponent;
import io.github.natswarchuan.core.annotation.BusinessAction;
import io.github.natswarchuan.core.annotation.StateMachine;
import io.github.natswarchuan.core.util.DynamicJpaWriteLockUtil;
import io.github.natswarchuan.exception.BusinessRuleViolationException;
import io.github.natswarchuan.exception.InvalidParameterException;
import io.github.natswarchuan.exception.ResourceNotFoundException;
import io.github.natswarchuan.module.event.helper.EntityEventPublisherHelper;
import jakarta.persistence.EntityManager;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.math.BigDecimal;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;

/**
 * Helper executing state transitions, atomic numeric adjustments, and declarative business actions.
 *
 * <p>Handles finite state machine workflows ({@code POST /{id}/transition}),
 * atomic balance/inventory increments ({@code PATCH /{id}/increment}), and
 * declarative business actions annotated with {@link BusinessAction}.
 *
 * @author NatswarChuan
 */
@AutoComponent
public final class DynamicJpaWorkflowHelper {

  private final EntityManager entityManager;
  private final DynamicJpaExecutionHelper jpaExecutionHelper;
  private final EntityBusinessRuleEngineHelper businessRuleEngineHelper;
  private final EntityEventPublisherHelper eventPublisherHelper;

  /** Standalone constructor without optional event publisher wiring. */
  public DynamicJpaWorkflowHelper(
      final EntityManager entityManager,
      final DynamicJpaExecutionHelper jpaExecutionHelper,
      final EntityBusinessRuleEngineHelper businessRuleEngineHelper) {
    this(entityManager, jpaExecutionHelper, businessRuleEngineHelper, null);
  }

  /** Full Spring DI constructor wiring event publication on workflow transitions. */
  public DynamicJpaWorkflowHelper(
      final EntityManager entityManager,
      final DynamicJpaExecutionHelper jpaExecutionHelper,
      final EntityBusinessRuleEngineHelper businessRuleEngineHelper,
      final EntityEventPublisherHelper eventPublisherHelper) {
    this.entityManager = entityManager;
    this.jpaExecutionHelper = jpaExecutionHelper;
    this.businessRuleEngineHelper = businessRuleEngineHelper;
    this.eventPublisherHelper = eventPublisherHelper;
  }

  /**
   * Executes a state transition on an entity according to configured {@link StateMachine} rules.
   *
   * @param <E> the entity type
   * @param entityClass the entity class
   * @param id the UUIDv7 primary key
   * @param targetState the destination state name
   * @return the entity after state transition
   * @throws ResourceNotFoundException if the entity is not found
   * @throws BusinessRuleViolationException if the transition is illegal
   */
  public <E> E executeStateTransition(
      final Class<E> entityClass,
      final UUID id,
      final String targetState) {
    assertNonNullEntityId(id);
    final E existing = loadEntityWithWriteLock(entityClass, id);
    final Field stateField = findStateMachineField(entityClass);
    final StateMachine stateMachine = stateField.getAnnotation(StateMachine.class);
    final String currentState = businessRuleEngineHelper.readFieldAsString(stateField, existing);
    if (!businessRuleEngineHelper.isTransitionAllowed(
        extractTransitionRules(stateMachine),
        currentState,
        targetState
    )) {
      throw new BusinessRuleViolationException(
          stateField.getName(),
          currentState + EnterpriseOperationConstant.COLON_SEPARATOR + targetState
      );
    }
    businessRuleEngineHelper.verifyHumanPolicyStateTransition(
        io.github.natswarchuan.core.dto.EntityRuleCheckContextDto.builder()
            .field(stateField).source(existing).oldState(currentState).newState(targetState).build());
    businessRuleEngineHelper.writeFieldValue(stateField, existing, targetState);
    final E saved = triggerBeforeUpdateAndMerge(existing);
    if (Objects.nonNull(eventPublisherHelper)) {
      eventPublisherHelper.publishStateChanged(
          io.github.natswarchuan.module.event.dto.StateChangeEventContextDto.<E>builder()
              .entity(saved).entityClass(entityClass).fromState(currentState).toState(targetState).build());
    }
    return saved;
  }

  /** Extracts transition rule specifications safely handling null annotations. */
  public String[] extractTransitionRules(final StateMachine stateMachine) {
    return EntityNumericWorkflowUtil.extractTransitionRules(stateMachine);
  }

  /** Locates the field annotated with {@link StateMachine} on the entity. */
  public Field findStateMachineField(final Class<?> entityClass) {
    for (final Field field : ReflectionMetadataCacheUtil.resolveAllHierarchyFields(entityClass)) {
      if (field.isAnnotationPresent(StateMachine.class)) {
        return field;
      }
    }
    throw new InvalidParameterException(
        ApiEndpointConstant.PARAM_TARGET_STATE, entityClass.getSimpleName());
  }

  /** Adjusts a numeric attribute atomically under pessimistic write lock. */
  public <E> E executeNumericAdjustment(
      final Class<E> entityClass,
      final UUID id,
      final Map<String, String> queryParams) {
    assertNonNullEntityId(id);
    if (Objects.isNull(queryParams)) {
      throw new InvalidParameterException(
          ApiEndpointConstant.PARAM_FIELD,
          CommonConstant.MSG_QUERY_PARAMS_REQUIRED
      );
    }
    final String fieldName = queryParams.get(ApiEndpointConstant.PARAM_FIELD);
    if (!businessRuleEngineHelper.isNotBlankString(fieldName)) {
      throw new InvalidParameterException(
          ApiEndpointConstant.PARAM_FIELD,
          CommonConstant.MSG_FIELD_NAME_REQUIRED
      );
    }
    final BigDecimal delta = parseDeltaBigDecimal(queryParams.get(ApiEndpointConstant.PARAM_DELTA));
    final E existing = loadEntityWithWriteLock(entityClass, id);
    final Field targetField = PureJavaBeanAccessorUtil.findField(entityClass, fieldName.trim());
    if (Objects.isNull(targetField)) {
      throw new InvalidParameterException(ApiEndpointConstant.PARAM_FIELD, fieldName);
    }
    applyDeltaToNumericField(targetField, existing, delta);
    return triggerBeforeUpdateAndMerge(existing);
  }

  /** Parses raw numeric string into a {@link BigDecimal} delta. */
  public BigDecimal parseDeltaBigDecimal(final String deltaRaw) {
    return EntityNumericWorkflowUtil.parseDeltaBigDecimal(deltaRaw);
  }

  /** Computes updated numeric value and validates non-negative constraints. */
  public <E> void applyDeltaToNumericField(
      final Field field, final E entity, final BigDecimal delta) {
    EntityNumericWorkflowUtil.applyDeltaToNumericField(field, entity, delta);
  }

  /** Executes declarative business action configured via {@link BusinessAction}. */
  public <E, A> E executeDeclarativeBusinessAction(
      final Class<E> entityClass, final Method method, final A[] args) {
    final BusinessAction action = method.getAnnotation(BusinessAction.class);
    final UUID id = EntityNumericWorkflowUtil.extractActionEntityId(args);
    final E existing = loadEntityWithWriteLock(entityClass, id);
    final String priorState =
        EntityNumericWorkflowUtil.readOptionalActionState(entityClass, existing, action);
    applyDeclarativeNumericAdjustment(existing, action, args);
    applyDeclarativeStateUpdate(entityClass, existing, action);
    EntityNumericWorkflowUtil.invokeDeclarativeEntityMethod(existing, action);
    final E saved = triggerBeforeUpdateAndMerge(existing);
    EntityNumericWorkflowUtil.publishActionStateChangeIfNeeded(
        eventPublisherHelper,
        io.github.natswarchuan.module.event.dto.StateChangeEventContextDto.<E>builder()
            .entity(saved)
            .entityClass(entityClass)
            .fromState(priorState)
            .toState(action.targetStateValue())
            .build(),
        action);
    return saved;
  }

  /**
   * Loads an active entity under {@link jakarta.persistence.LockModeType#PESSIMISTIC_WRITE}, rejecting soft-deleted
   * records ({@code 404}) and translating lock contention into {@code 409 Conflict}.
   */
  public <E> E loadEntityWithWriteLock(final Class<E> entityClass, final UUID id) {
    assertNonNullEntityId(id);
    if (Objects.isNull(entityManager.getCriteriaBuilder())) {
      final E mocked =
          jpaExecutionHelper
              .findByIdWithEagerRelations(entityClass, id)
              .orElseThrow(
                  () -> new ResourceNotFoundException(entityClass.getSimpleName(), id.toString()));
      assertNotSoftDeleted(entityClass, id, mocked);
      return mocked;
    }
    return DynamicJpaWriteLockUtil.queryLockedActiveEntity(entityManager, entityClass, id);
  }

  /** Rejects soft-deleted entities loaded during write-lock transitions. */
  public <E> void assertNotSoftDeleted(
      final Class<E> entityClass, final UUID id, final E entity) {
    DynamicJpaWriteLockUtil.assertNotSoftDeleted(entityClass, id, entity);
  }

  /**
   * Applies numeric adjustments if {@link BusinessAction#adjustNumericField()} is defined.
   *
   * @param <E> the entity type
   * @param <A> the argument element type
   * @param existing the target entity
   * @param action the {@link BusinessAction} configuration
   * @param args the method arguments array
   */
  public <E, A> void applyDeclarativeNumericAdjustment(
      final E existing,
      final BusinessAction action,
      final A[] args) {
    if (!businessRuleEngineHelper.isNotBlankString(action.adjustNumericField())) {
      return;
    }
    final Field numField = PureJavaBeanAccessorUtil.findField(
        existing.getClass(),
        action.adjustNumericField().trim()
    );
    if (Objects.isNull(numField)) {
      return;
    }
    String deltaStr = action.fixedDelta();
    if (action.deltaParamIndex() >= CommonConstant.ZERO) {
      deltaStr = String.valueOf(args[action.deltaParamIndex()]);
    }
    applyDeltaToNumericField(numField, existing, parseDeltaBigDecimal(deltaStr));
  }

  /**
   * Applies state updates if {@link BusinessAction#targetStateField()} is defined.
   *
   * @param <E> the entity type
   * @param entityClass the entity class
   * @param existing the target entity
   * @param action the {@link BusinessAction} configuration
   */
  public <E> void applyDeclarativeStateUpdate(
      final Class<E> entityClass,
      final E existing,
      final BusinessAction action) {
    if (!businessRuleEngineHelper.isNotBlankString(action.targetStateField())) {
      return;
    }
    final Field stateField = PureJavaBeanAccessorUtil.findField(
        entityClass,
        action.targetStateField().trim()
    );
    if (Objects.isNull(stateField)) {
      return;
    }
    final String currentState = businessRuleEngineHelper.readFieldAsString(stateField, existing);
    final String targetState = action.targetStateValue();
    if (!Objects.equals(currentState, targetState)) {
      EntityStateMachineUtil.verifyStateMachineAnnotationTransition(
          stateField, currentState, targetState);
      businessRuleEngineHelper.verifyHumanPolicyStateTransition(
          io.github.natswarchuan.core.dto.EntityRuleCheckContextDto.builder()
              .field(stateField).source(existing).oldState(currentState).newState(targetState).build());
    }
    businessRuleEngineHelper.writeFieldValue(stateField, existing, targetState);
  }

  /** Guards against missing path-variable IDs caused by absent javac {@code -parameters}. */
  public void assertNonNullEntityId(final UUID id) {
    if (Objects.isNull(id)) {
      throw new InvalidParameterException(
          CommonConstant.FIELD_ID, CommonConstant.MSG_FIELD_NAME_REQUIRED);
    }
  }

  /**
   * Invokes the {@link EntityBusinessLifecycle#onBeforeUpdate()} lifecycle hook and merges.
   *
   * @param <E> entity type
   * @param existing entity to merge
   * @return persisted entity instance
   */
  public <E> E triggerBeforeUpdateAndMerge(final E existing) {
    if (existing instanceof EntityBusinessLifecycle lifecycle) {
      lifecycle.onBeforeUpdate();
    }
    final E saved = entityManager.merge(existing);
    entityManager.flush();
    return saved;
  }
}
