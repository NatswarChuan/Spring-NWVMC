package io.github.natswarchuan.common.util;

import io.github.natswarchuan.common.constant.ApiEndpointConstant;
import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.common.constant.LogConstant;
import io.github.natswarchuan.core.annotation.BusinessAction;
import io.github.natswarchuan.core.annotation.StateMachine;
import io.github.natswarchuan.exception.BaseBusinessException;
import io.github.natswarchuan.exception.BusinessRuleViolationException;
import io.github.natswarchuan.exception.InvalidParameterException;
import io.github.natswarchuan.exception.ProxyInvocationException;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;
import java.lang.reflect.Field;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.math.BigDecimal;
import java.util.Objects;
import lombok.extern.slf4j.Slf4j;

/**
 * Pure stateless numeric adjustment validation and state transition rule extraction utility for
 * entity workflow operations.
 *
 * @author NatswarChuan
 * @version 0.0.1
 * @since 2026-11-15
 */
@Slf4j
public final class EntityNumericWorkflowUtil {

  private EntityNumericWorkflowUtil() {
    throw new UnsupportedOperationException(CommonConstant.MSG_UTILITY_CLASS);
  }

  /**
   * Extracts transition rule specifications safely handling null annotations.
   *
   * @param stateMachine the {@link StateMachine} annotation
   * @return array of transition rule strings
   */
  public static String[] extractTransitionRules(final StateMachine stateMachine) {
    if (Objects.isNull(stateMachine)) {
      return new String[CommonConstant.ZERO];
    }
    return stateMachine.transitions();
  }

  /**
   * Parses raw delta string into a {@link BigDecimal}, defaulting blank strings to one.
   *
   * @param deltaRaw raw delta string
   * @return parsed {@link BigDecimal}
   * @throws InvalidParameterException if the string is not a valid decimal number
   */
  public static BigDecimal parseDeltaBigDecimal(final String deltaRaw) {
    if (!EntityAutoValueFormulaUtil.isNotBlankString(deltaRaw)) {
      return BigDecimal.ONE;
    }
    try {
      return new BigDecimal(deltaRaw.trim());
    } catch (final NumberFormatException ex) {
      log.warn(LogConstant.LOG_VALIDATION_ERROR, ex.getMessage(), ex);
      throw new InvalidParameterException(ApiEndpointConstant.PARAM_DELTA, deltaRaw);
    }
  }

  /**
   * Computes the updated numeric value, verifies non-negative annotations, and writes the field.
   *
   * @param <E> entity type
   * @param field numeric target field
   * @param entity entity instance
   * @param delta numeric delta to apply
   */
  public static <E> void applyDeltaToNumericField(
      final Field field, final E entity, final BigDecimal delta) {
    final String rawCurrent = EntityAutoValueFormulaUtil.readFieldAsString(field, entity);
    BigDecimal currentVal = BigDecimal.ZERO;
    if (EntityAutoValueFormulaUtil.isNotBlankString(rawCurrent)) {
      currentVal = new BigDecimal(rawCurrent);
    }
    final BigDecimal updatedVal = currentVal.add(delta);
    validateNonNegativeConstraint(field, updatedVal);
    writeConvertedNumericValue(field, entity, updatedVal);
  }

  /**
   * Validates whether an updated numeric value violates {@link PositiveOrZero} or {@link Positive}
   * annotations.
   *
   * @param field numeric field
   * @param updatedVal adjusted numeric value
   * @throws BusinessRuleViolationException if constraints are violated
   */
  public static void validateNonNegativeConstraint(final Field field, final BigDecimal updatedVal) {
    if (isPositiveOrZeroViolated(field, updatedVal)) {
      throw new BusinessRuleViolationException(field.getName(), updatedVal.toPlainString());
    }
    if (isStrictlyPositiveViolated(field, updatedVal)) {
      throw new BusinessRuleViolationException(field.getName(), updatedVal.toPlainString());
    }
  }

  /**
   * Checks whether updated value violates {@link PositiveOrZero}.
   *
   * @param field numeric field
   * @param updatedVal new value
   * @return {@code true} if violated
   */
  public static boolean isPositiveOrZeroViolated(final Field field, final BigDecimal updatedVal) {
    if (!field.isAnnotationPresent(PositiveOrZero.class)) {
      return false;
    }
    return updatedVal.compareTo(BigDecimal.ZERO) < CommonConstant.ZERO;
  }

  /**
   * Checks whether updated value violates {@link Positive}.
   *
   * @param field numeric field
   * @param updatedVal new value
   * @return {@code true} if violated
   */
  public static boolean isStrictlyPositiveViolated(final Field field, final BigDecimal updatedVal) {
    if (!field.isAnnotationPresent(Positive.class)) {
      return false;
    }
    return updatedVal.compareTo(BigDecimal.ZERO) <= CommonConstant.ZERO;
  }

  /**
   * Writes the {@link BigDecimal} value to the entity field in its declared wrapper or primitive
   * type using exact integer/long overflow verification.
   *
   * @param <E> entity type
   * @param field numeric target field
   * @param entity target entity instance
   * @param value numeric value
   */
  public static <E> void writeConvertedNumericValue(
      final Field field, final E entity, final BigDecimal value) {
    final Class<?> type = field.getType();
    if (Objects.equals(type, BigDecimal.class)) {
      EntityAutoValueFormulaUtil.writeFieldValue(field, entity, value);
      return;
    }
    if (isLongOrPrimitive(type)) {
      EntityAutoValueFormulaUtil.writeFieldValue(
          field, entity, toExactLong(field.getName(), value));
      return;
    }
    if (isIntegerOrPrimitive(type)) {
      EntityAutoValueFormulaUtil.writeFieldValue(
          field, entity, toExactInteger(field.getName(), value));
      return;
    }
    if (isDoubleOrPrimitive(type)) {
      EntityAutoValueFormulaUtil.writeFieldValue(field, entity, value.doubleValue());
    }
  }

  /** Checks boxed or primitive long type. */
  public static boolean isLongOrPrimitive(final Class<?> type) {
    if (Objects.equals(type, Long.class)) {
      return true;
    }
    return Objects.equals(type, long.class);
  }
  /** Checks boxed or primitive integer type. */
  public static boolean isIntegerOrPrimitive(final Class<?> type) {
    if (Objects.equals(type, Integer.class)) {
      return true;
    }
    return Objects.equals(type, int.class);
  }
  /** Checks boxed or primitive double type. */
  public static boolean isDoubleOrPrimitive(final Class<?> type) {
    if (Objects.equals(type, Double.class)) {
      return true;
    }
    return Objects.equals(type, double.class);
  }
  /** Converts {@link BigDecimal} to exact {@code long}, failing fast on overflow/fraction. */
  public static long toExactLong(final String fieldName, final BigDecimal value) {
    try {
      return value.longValueExact();
    } catch (final ArithmeticException ex) {
      throw new InvalidParameterException(fieldName, value.toPlainString());
    }
  }
  /** Converts {@link BigDecimal} to exact {@code int}, failing fast on overflow/fraction. */
  public static int toExactInteger(final String fieldName, final BigDecimal value) {
    try {
      return value.intValueExact();
    } catch (final ArithmeticException ex) {
      throw new InvalidParameterException(fieldName, value.toPlainString());
    }
  }
  /** Executes a parameterless domain method declared via {@link BusinessAction#entityMethod()}. */
  public static <E> void invokeDeclarativeEntityMethod(
      final E existing, final BusinessAction action) {
    if (Objects.isNull(action)) {
      return;
    }
    if (!EntityAutoValueFormulaUtil.isNotBlankString(action.entityMethod())) {
      return;
    }
    final String methodName = action.entityMethod().trim();
    try {
      final Method domainMethod = existing.getClass().getMethod(methodName);
      domainMethod.invoke(existing);
    } catch (final NoSuchMethodException ex) {
      log.warn(LogConstant.LOG_VALIDATION_ERROR, methodName, ex);
      throw new InvalidParameterException(CommonConstant.PARAM_ENTITY_METHOD, methodName);
    } catch (final InvocationTargetException ex) {
      propagateOrWrapEntityMethodException(ex, existing.getClass().getSimpleName(), methodName);
    } catch (final IllegalAccessException ex) {
      log.error(LogConstant.LOG_UNEXPECTED_EXCEPTION, methodName, ex);
      throw new ProxyInvocationException(existing.getClass().getSimpleName(), methodName);
    }
  }

  /**
   * Unwraps domain exceptions thrown by reflective entity methods, preserving business exceptions
   * directly and wrapping unexpected runtime failures with stack trace logging.
   *
   * @param ex reflective invocation exception
   * @param entityName simple entity class name
   * @param methodName invoked method name
   */
  public static void propagateOrWrapEntityMethodException(
      final InvocationTargetException ex, final String entityName, final String methodName) {
    final Throwable cause = ex.getCause();
    if (cause instanceof BaseBusinessException businessException) {
      throw businessException;
    }
    log.error(LogConstant.LOG_UNEXPECTED_EXCEPTION, methodName, ex);
    throw new ProxyInvocationException(entityName, methodName);
  }

  /** Extracts and validates UUID argument 0 for declarative {@link BusinessAction} routes. */
  public static <A> java.util.UUID extractActionEntityId(final A[] args) {
    if (Objects.isNull(args)) {
      throw new InvalidParameterException(
          CommonConstant.FIELD_ID, CommonConstant.MSG_FIELD_NAME_REQUIRED);
    }
    if (args.length == CommonConstant.ZERO) {
      throw new InvalidParameterException(
          CommonConstant.FIELD_ID, CommonConstant.MSG_FIELD_NAME_REQUIRED);
    }
    if (args[CommonConstant.ZERO] instanceof java.util.UUID uuid) {
      return uuid;
    }
    throw new InvalidParameterException(
        CommonConstant.FIELD_ID, CommonConstant.MSG_FIELD_NAME_REQUIRED);
  }

  /** Reads pre-action state string when {@link BusinessAction#targetStateField()} is declared. */
  public static <E> String readOptionalActionState(
      final Class<E> entityClass, final E existing, final BusinessAction action) {
    if (!EntityAutoValueFormulaUtil.isNotBlankString(action.targetStateField())) {
      return null;
    }
    final Field stateField =
        PureJavaBeanAccessorUtil.findField(entityClass, action.targetStateField().trim());
    if (Objects.isNull(stateField)) {
      return null;
    }
    return EntityAutoValueFormulaUtil.readFieldAsString(stateField, existing);
  }

  /** Emits {@code EntityStateChangedEvent} when a business action mutated the state field. */
  public static <E> void publishActionStateChangeIfNeeded(
      final io.github.natswarchuan.module.event.helper.EntityEventPublisherHelper publisher,
      final io.github.natswarchuan.module.event.dto.StateChangeEventContextDto<E> ctx,
      final BusinessAction action) {
    if (Objects.isNull(publisher)) {
      return;
    }
    if (!EntityAutoValueFormulaUtil.isNotBlankString(action.targetStateField())) {
      return;
    }
    if (Objects.equals(ctx.getFromState(), ctx.getToState())) {
      return;
    }
    publisher.publishStateChanged(ctx);
  }
}

