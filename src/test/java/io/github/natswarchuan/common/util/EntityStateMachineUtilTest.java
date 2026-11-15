package io.github.natswarchuan.common.util;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import io.github.natswarchuan.exception.BusinessRuleViolationException;
import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.lang.reflect.InvocationTargetException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * Unit tests verifying {@link EntityStateMachineUtil} transition rules, initial state population,
 * and deletable state validation.
 *
 * @author NatswarChuan
 * @version 0.0.1
 * @since 2026-11-15
 */
class EntityStateMachineUtilTest {

  @Test
  @DisplayName("Should throw UnsupportedOperationException when instantiated via reflection")
  void shouldRejectUtilityInstantiation() throws NoSuchMethodException {
    final Constructor<EntityStateMachineUtil> ctor =
        EntityStateMachineUtil.class.getDeclaredConstructor();
    ctor.setAccessible(true);
    assertThatThrownBy(ctor::newInstance)
        .isInstanceOf(InvocationTargetException.class)
        .hasCauseInstanceOf(UnsupportedOperationException.class);
  }

  @Test
  @DisplayName("Should assign default initial state when blank and verify transitions")
  void shouldApplyInitialStateAndValidateTransitions() throws NoSuchFieldException {
    final StateMachineFixture fixture = new StateMachineFixture();
    final Field statusField = StateMachineFixture.class.getDeclaredField("orderStatus");

    EntityStateMachineUtil.applyStateIfBlank(statusField, fixture, "PENDING");
    assertThat(fixture.getOrderStatus()).isEqualTo("PENDING");

    assertThatCode(
            () ->
                EntityStateMachineUtil.verifyStateMachineAnnotationTransition(
                    statusField, "PENDING", "CONFIRMED"))
        .doesNotThrowAnyException();

    assertThatThrownBy(
            () ->
                EntityStateMachineUtil.verifyStateMachineAnnotationTransition(
                    statusField, "PENDING", "PAID"))
        .isInstanceOf(BusinessRuleViolationException.class);
  }

  @Test
  @DisplayName("Should allow deletion only within configured deletableStates")
  void shouldEnforceDeletableStates() throws NoSuchFieldException {
    final Field statusField = StateMachineFixture.class.getDeclaredField("orderStatus");
    final StateMachineFixture pending = new StateMachineFixture();
    pending.setOrderStatus("PENDING");
    assertThatCode(() -> EntityStateMachineUtil.validateAnnotationDeletableState(statusField, pending))
        .doesNotThrowAnyException();

    final StateMachineFixture paid = new StateMachineFixture();
    paid.setOrderStatus("PAID");
    assertThatThrownBy(
            () -> EntityStateMachineUtil.validateAnnotationDeletableState(statusField, paid))
        .isInstanceOf(BusinessRuleViolationException.class);
  }

  @Test
  @DisplayName("Should handle null policy helper and empty rule arrays cleanly")
  void shouldHandleNullPolicyAndEmptyRules() throws NoSuchFieldException {
    final Field statusField = StateMachineFixture.class.getDeclaredField("orderStatus");
    final StateMachineFixture fixture = new StateMachineFixture();
    assertThat(EntityStateMachineUtil.isTransitionAllowed(new String[0], "A", "B")).isTrue();
    assertThat(EntityStateMachineUtil.isPolicyApplicableForField(null, statusField, fixture))
        .isFalse();
    assertThatCode(() -> EntityStateMachineUtil.validatePolicyDeletableState(null, statusField, fixture))
        .doesNotThrowAnyException();
    assertThatCode(() -> EntityStateMachineUtil.initializeHumanPolicyFieldState(null, statusField, fixture))
        .doesNotThrowAnyException();
  }
}

