package io.github.natswarchuan.common.constant;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.lang.reflect.Constructor;
import java.lang.reflect.InvocationTargetException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * Unit test for {@link CircuitBreakerConstant}.
 *
 * @author NatswarChuan
 * @version 0.0.1
 * @since 2026-11-07
 */
class CircuitBreakerConstantTest {

  @Test
  @DisplayName("Should verify CircuitBreakerConstant values")
  void shouldVerifyConstants() {
    assertThat(CircuitBreakerConstant.DEFAULT_FAILURE_RATE_THRESHOLD).isEqualTo(50.0f);
    assertThat(CircuitBreakerConstant.DEFAULT_WAIT_DURATION_IN_OPEN_STATE_SECONDS).isEqualTo(10);
    assertThat(CircuitBreakerConstant.DEFAULT_SLIDING_WINDOW_SIZE).isEqualTo(20);
    assertThat(CircuitBreakerConstant.DEFAULT_PERMITTED_CALLS_IN_HALF_OPEN_STATE).isEqualTo(5);
    assertThat(CircuitBreakerConstant.ERR_CIRCUIT_BREAKER_OPEN).isEqualTo("error.resilience.circuit_breaker_open");
    assertThat(CircuitBreakerConstant.MSG_CIRCUIT_BREAKER_OPEN).isNotEmpty();
    assertThat(CircuitBreakerConstant.LOG_CIRCUIT_BREAKER_TRIPPED).isNotEmpty();
  }

  @Test
  @DisplayName("Private constructor should throw UnsupportedOperationException")
  void privateConstructorShouldThrow() throws NoSuchMethodException {
    final Constructor<CircuitBreakerConstant> constructor = CircuitBreakerConstant.class.getDeclaredConstructor();
    constructor.setAccessible(true);
    assertThatThrownBy(constructor::newInstance)
        .isInstanceOf(InvocationTargetException.class)
        .hasCauseInstanceOf(UnsupportedOperationException.class);
  }
}

