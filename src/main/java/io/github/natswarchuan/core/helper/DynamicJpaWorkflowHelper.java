package io.github.natswarchuan.core.helper;

import io.github.natswarchuan.common.constant.ApiEndpointConstant;
import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.common.constant.EnterpriseOperationConstant;
import io.github.natswarchuan.common.constant.LogConstant;
import io.github.natswarchuan.common.entity.EntityBusinessLifecycle;
import io.github.natswarchuan.exception.custom.BusinessRuleViolationException;
import io.github.natswarchuan.exception.custom.InvalidParameterException;
import io.github.natswarchuan.exception.custom.ResourceNotFoundException;
import io.github.natswarchuan.core.annotation.BusinessAction;
import io.github.natswarchuan.core.annotation.StateMachine;
import jakarta.persistence.EntityManager;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.math.BigDecimal;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import io.github.natswarchuan.core.annotation.AutoComponent;
import io.github.natswarchuan.common.util.PureJavaBeanAccessorHelper;
import io.github.natswarchuan.common.util.ReflectionMetadataCacheUtil;

/**
 * Helper executing state transitions, atomic numeric adjustments, and declarative business actions.
 *
 * <p>Handles finite state machine workflows ({@code POST /{id}/transition}),
 * atomic balance/inventory increments ({@code PATCH /{id}/increment}), and
 * declarative business actions annotated with {@link BusinessAction}.
 *
 * @author NatswarChuan
 */
@Slf4j
@AutoComponent
@RequiredArgsConstructor
public final class DynamicJpaWorkflowHelper {

  private final EntityManager entityManager;
  private final DynamicJpaExecutionHelper jpaExecutionHelper;
  private final EntityBusinessRuleEngineHelper businessRuleEngineHelper;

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
    final E existing = jpaExecutionHelper.findByIdWithEagerRelations(entityClass, id)
        .orElseThrow(
            () -> new ResourceNotFoundException(entityClass.getSimpleName(), id.toString())
        );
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
    businessRuleEngineHelper.writeFieldValue(stateField, existing, targetState);
    return triggerBeforeUpdateAndMerge(existing);
  }

  /**
   * Extracts transition rule specifications safely handling null annotations.
   *
   * @param stateMachine the {@link StateMachine} annotation
   * @return an array of transition rule strings
   */
  public String[] extractTransitionRules(final StateMachine stateMachine) {
    if (Objects.isNull(stateMachine)) {
      return new String[CommonConstant.ZERO];
    }
    return stateMachine.transitions();
  }

  /**
   * Locates the field annotated with {@link StateMachine} on the entity.
   *
   * @param entityClass the entity class
   * @return the {@link Field} representing the state attribute
   * @throws InvalidParameterException if no field has the {@link StateMachine} annotation
   */
  public Field findStateMachineField(final Class<?> entityClass) {
    for (final Field field : ReflectionMetadataCacheUtil.resolveAllHierarchyFields(entityClass)) {
      if (field.isAnnotationPresent(StateMachine.class)) {
        return field;
      }
    }
    throw new InvalidParameterException(
        ApiEndpointConstant.PARAM_TARGET_STATE,
        entityClass.getSimpleName()
    );
  }

  /**
   * Adjusts a numeric attribute atomically while validating non-negativity constraints.
   *
   * @param <E> the entity type
   * @param entityClass the entity class
   * @param id the UUIDv7 primary key
   * @param queryParams the parameter map containing {@code field} and {@code delta}
   * @return the entity after numeric adjustment
   * @throws InvalidParameterException if the field name is missing or invalid
   */
  public <E> E executeNumericAdjustment(
      final Class<E> entityClass,
      final UUID id,
      final Map<String, String> queryParams) {
    if (Objects.isNull(queryParams)) {
      throw new InvalidParameterException(
          ApiEndpointConstant.PARAM_FIELD,
          CommonConstant.EMPTY_STRING
      );
    }
    final String fieldName = queryParams.get(ApiEndpointConstant.PARAM_FIELD);
    if (!businessRuleEngineHelper.isNotBlankString(fieldName)) {
      throw new InvalidParameterException(
          ApiEndpointConstant.PARAM_FIELD,
          CommonConstant.EMPTY_STRING
      );
    }
    final BigDecimal delta = parseDeltaBigDecimal(queryParams.get(ApiEndpointConstant.PARAM_DELTA));
    final E existing = jpaExecutionHelper.findByIdWithEagerRelations(entityClass, id)
        .orElseThrow(
            () -> new ResourceNotFoundException(entityClass.getSimpleName(), id.toString())
        );
    final Field targetField = PureJavaBeanAccessorHelper.findField(entityClass, fieldName.trim());
    if (Objects.isNull(targetField)) {
      throw new InvalidParameterException(ApiEndpointConstant.PARAM_FIELD, fieldName);
    }
    applyDeltaToNumericField(targetField, existing, delta);
    return triggerBeforeUpdateAndMerge(existing);
  }

  /**
   * Parses the raw numeric string into a {@link BigDecimal} delta.
   *
   * @param deltaRaw the raw delta string
   * @return the parsed {@link BigDecimal}
   * @throws InvalidParameterException if the delta string is not a valid number
   */
  public BigDecimal parseDeltaBigDecimal(final String deltaRaw) {
    if (!businessRuleEngineHelper.isNotBlankString(deltaRaw)) {
      return BigDecimal.ONE;
    }
    try {
      return new BigDecimal(deltaRaw.trim());
    } catch (final NumberFormatException ex) {
      log.warn(LogConstant.LOG_VALIDATION_ERROR, ex.getMessage());
      throw new InvalidParameterException(ApiEndpointConstant.PARAM_DELTA, deltaRaw);
    }
  }

  /**
   * Computes the updated numeric value and validates non-negative constraints.
   *
   * @param <E> the entity type
   * @param field the numeric field
   * @param entity the entity instance
   * @param delta the delta amount to apply
   */
  public <E> void applyDeltaToNumericField(
      final Field field,
      final E entity,
      final BigDecimal delta) {
    final String rawCurrent = businessRuleEngineHelper.readFieldAsString(field, entity);
    BigDecimal currentVal = BigDecimal.ZERO;
    if (businessRuleEngineHelper.isNotBlankString(rawCurrent)) {
      currentVal = new BigDecimal(rawCurrent);
    }
    final BigDecimal updatedVal = currentVal.add(delta);
    validateNonNegativeConstraint(field, updatedVal);
    writeConvertedNumericValue(field, entity, updatedVal);
  }

  /**
   * Validates whether an updated numeric value violates {@link PositiveOrZero} or {@link Positive} annotations.
   *
   * @param field the numeric field
   * @param updatedVal the newly adjusted numeric value
   * @throws BusinessRuleViolationException if non-negative constraints are violated
   */
  public void validateNonNegativeConstraint(final Field field, final BigDecimal updatedVal) {
    if (isPositiveOrZeroViolated(field, updatedVal)) {
      throw new BusinessRuleViolationException(field.getName(), updatedVal.toPlainString());
    }
    if (isStrictlyPositiveViolated(field, updatedVal)) {
      throw new BusinessRuleViolationException(field.getName(), updatedVal.toPlainString());
    }
  }

  /**
   * Checks whether the updated value violates {@link PositiveOrZero}.
   *
   * @param field the numeric field
   * @param updatedVal the new value
   * @return {@code true} if the constraint is violated
   */
  public boolean isPositiveOrZeroViolated(final Field field, final BigDecimal updatedVal) {
    if (!field.isAnnotationPresent(PositiveOrZero.class)) {
      return false;
    }
    return updatedVal.compareTo(BigDecimal.ZERO) < CommonConstant.ZERO;
  }

  /**
   * Checks whether the updated value violates {@link Positive}.
   *
   * @param field the numeric field
   * @param updatedVal the new value
   * @return {@code true} if the constraint is violated
   */
  public boolean isStrictlyPositiveViolated(final Field field, final BigDecimal updatedVal) {
    if (!field.isAnnotationPresent(Positive.class)) {
      return false;
    }
    return updatedVal.compareTo(BigDecimal.ZERO) <= CommonConstant.ZERO;
  }

  /**
   * Writes the {@link BigDecimal} value to the entity field in its declared primitive wrapper type.
   *
   * @param <E> the entity type
   * @param field the numeric field
   * @param entity the entity instance
   * @param value the {@link BigDecimal} value
   */
  public <E> void writeConvertedNumericValue(
      final Field field,
      final E entity,
      final BigDecimal value) {
    final Class<?> type = field.getType();
    if (Objects.equals(type, BigDecimal.class)) {
      businessRuleEngineHelper.writeFieldValue(field, entity, value);
      return;
    }
    if (Objects.equals(type, Long.class)) {
      businessRuleEngineHelper.writeFieldValue(field, entity, value.longValue());
      return;
    }
    if (Objects.equals(type, Integer.class)) {
      businessRuleEngineHelper.writeFieldValue(field, entity, value.intValue());
      return;
    }
    if (Objects.equals(type, Double.class)) {
      businessRuleEngineHelper.writeFieldValue(field, entity, value.doubleValue());
    }
  }

  /**
   * Executes a declarative business action configured via {@link BusinessAction} on a controller proxy method.
   *
   * @param <E> the entity type
   * @param <A> the argument element type
   * @param entityClass the entity class
   * @param method the method annotated with {@link BusinessAction}
   * @param args the invocation arguments array
   * @return the entity after executing the business action
   * @throws ResourceNotFoundException if the target entity does not exist
   */
  public <E, A> E executeDeclarativeBusinessAction(
      final Class<E> entityClass,
      final Method method,
      final A[] args) {
    final BusinessAction action = method.getAnnotation(BusinessAction.class);
    final UUID id = (UUID) args[CommonConstant.ZERO];
    final E existing = jpaExecutionHelper.findByIdWithEagerRelations(entityClass, id)
        .orElseThrow(
            () -> new ResourceNotFoundException(entityClass.getSimpleName(), id.toString())
        );
    applyDeclarativeNumericAdjustment(existing, action, args);
    applyDeclarativeStateUpdate(entityClass, existing, action);
    return triggerBeforeUpdateAndMerge(existing);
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
    final Field numField = PureJavaBeanAccessorHelper.findField(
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
    final Field stateField = PureJavaBeanAccessorHelper.findField(
        entityClass,
        action.targetStateField().trim()
    );
    if (Objects.nonNull(stateField)) {
      businessRuleEngineHelper.writeFieldValue(stateField, existing, action.targetStateValue());
    }
  }

  /**
   * Invokes the {@link EntityBusinessLifecycle#onBeforeUpdate()} lifecycle hook and merges the entity.
   *
   * @param <E> the entity type
   * @param existing the entity to merge
   * @return the persisted entity instance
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
