package io.github.natswarchuan.common.util;

import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.common.constant.EnterpriseOperationConstant;
import io.github.natswarchuan.common.constant.ErrorConstant;
import io.github.natswarchuan.common.dto.HumanPolicyDefinitionDto;
import io.github.natswarchuan.core.annotation.StateMachine;
import io.github.natswarchuan.core.policy.helper.HumanPolicyRegistryHelper;
import io.github.natswarchuan.exception.BusinessRuleViolationException;
import java.lang.reflect.Field;
import java.util.Arrays;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

/**
 * Pure stateless utility evaluating {@link StateMachine} annotations, initial states, deletable
 * constraints, and state transition rule expressions.
 *
 * @author NatswarChuan
 * @version 0.0.1
 * @since 2026-11-15
 */
public final class EntityStateMachineUtil {

  private EntityStateMachineUtil() {
    throw new UnsupportedOperationException(CommonConstant.MSG_UTILITY_CLASS);
  }

  /**
   * Validates {@link StateMachine#deletableStates()} annotation rule on a field if present.
   *
   * @param <E> entity type
   * @param field candidate field descriptor
   * @param existing target entity instance
   */
  public static <E> void validateAnnotationDeletableState(final Field field, final E existing) {
    final StateMachine stateMachine = field.getAnnotation(StateMachine.class);
    if (Objects.isNull(stateMachine)) {
      return;
    }
    final String[] deletableStates = stateMachine.deletableStates();
    if (deletableStates.length <= CommonConstant.ZERO) {
      return;
    }
    final String currentState = EntityAutoValueFormulaUtil.readFieldAsString(field, existing);
    if (!Arrays.asList(deletableStates).contains(currentState)) {
      throw new BusinessRuleViolationException(
          field.getName(), ErrorConstant.MSG_BUSINESS_RULE_VIOLATION);
    }
  }

  /**
   * Applies a default state machine value to the field if its current value is blank.
   *
   * @param <E> entity type
   * @param field target entity field
   * @param payload entity payload
   * @param initialState default state value
   */
  public static <E> void applyStateIfBlank(
      final Field field, final E payload, final String initialState) {
    final String current = EntityAutoValueFormulaUtil.readFieldAsString(field, payload);
    if (!EntityAutoValueFormulaUtil.isNotBlankString(current)) {
      EntityAutoValueFormulaUtil.writeFieldValue(field, payload, initialState);
    }
  }

  /**
   * Validates transition rules declared via {@link StateMachine} annotation on the target field.
   *
   * @param field state field
   * @param oldState current persisted state value
   * @param newState incoming target state value
   */
  public static void verifyStateMachineAnnotationTransition(
      final Field field, final String oldState, final String newState) {
    final StateMachine stateMachine = field.getAnnotation(StateMachine.class);
    if (Objects.isNull(stateMachine)) {
      return;
    }
    if (!isTransitionAllowed(stateMachine.transitions(), oldState, newState)) {
      throw new BusinessRuleViolationException(
          field.getName(), oldState + EnterpriseOperationConstant.COLON_SEPARATOR + newState);
    }
  }

  /**
   * Checks whether a state transition {@code oldState -> newState} is permitted by transition rules.
   *
   * @param rules array of transition rules formatted as {@code "FROM:TO1,TO2"}
   * @param oldState source state
   * @param newState target state
   * @return {@code true} if the transition is allowed
   */
  public static boolean isTransitionAllowed(
      final String[] rules, final String oldState, final String newState) {
    if (rules.length == CommonConstant.ZERO) {
      return true;
    }
    final String prefix = oldState + EnterpriseOperationConstant.COLON_SEPARATOR;
    for (final String rule : rules) {
      if (rule.startsWith(prefix)) {
        final String targetsPart = rule.substring(prefix.length());
        final List<String> allowedTargets =
            Arrays.asList(targetsPart.split(CommonConstant.COMMA_SEPARATOR));
        return allowedTargets.contains(newState);
      }
    }
    return false;
  }

  /**
   * Checks whether a human-language policy applies to the specified target object and field.
   *
   * @param policyHelper optional human policy registry helper
   * @param field candidate entity field
   * @param target entity instance
   * @return {@code true} if the field governs a declared human policy state
   */
  public static boolean isPolicyApplicableForField(
      final HumanPolicyRegistryHelper policyHelper, final Field field, final Object target) {
    if (Objects.isNull(policyHelper)) {
      return false;
    }
    if (Objects.isNull(target)) {
      return false;
    }
    final Optional<HumanPolicyDefinitionDto> opt = policyHelper.resolvePolicy(target.getClass());
    if (opt.isEmpty()) {
      return false;
    }
    return Objects.equals(field.getName(), opt.get().getStateFieldName());
  }

  /**
   * Validates human-language policy deletion constraints on a state field when applicable.
   *
   * @param policyHelper optional human policy registry helper
   * @param field candidate field descriptor
   * @param existing target entity instance
   */
  public static void validatePolicyDeletableState(
      final HumanPolicyRegistryHelper policyHelper, final Field field, final Object existing) {
    if (!isPolicyApplicableForField(policyHelper, field, existing)) {
      return;
    }
    final String currentState = EntityAutoValueFormulaUtil.readFieldAsString(field, existing);
    if (!policyHelper.isDeletionPermitted(existing.getClass(), currentState)) {
      throw new BusinessRuleViolationException(
          field.getName(), ErrorConstant.MSG_BUSINESS_RULE_VIOLATION);
    }
  }

  /**
   * Initializes field state from human-language policy metadata when applicable.
   *
   * @param policyHelper optional human policy registry helper
   * @param field target entity field
   * @param payload entity payload
   */
  public static void initializeHumanPolicyFieldState(
      final HumanPolicyRegistryHelper policyHelper, final Field field, final Object payload) {
    if (!isPolicyApplicableForField(policyHelper, field, payload)) {
      return;
    }
    applyStateIfBlank(field, payload, policyHelper.resolveInitialState(payload.getClass()));
  }
}
