package io.github.natswarchuan.exception.custom;


import io.github.natswarchuan.exception.CircuitBreakerOpenException;
import static org.assertj.core.api.Assertions.assertThat;

import io.github.natswarchuan.common.constant.CircuitBreakerConstant;
import io.github.natswarchuan.common.constant.StandardHttpStatus;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * Unit test for {@link CircuitBreakerOpenException}.
 *
 * @author NatswarChuan
 * @version 0.0.1
 * @since 2026-11-07
 */
class CircuitBreakerOpenExceptionTest {

  @Test
  @DisplayName("Should carry HTTP 503 SERVICE_UNAVAILABLE and proper error code")
  void shouldCarryHttpStatusAndErrorCode() {
    final CircuitBreakerOpenException ex = new CircuitBreakerOpenException();

    assertThat(ex.getHttpStatus()).isEqualTo(StandardHttpStatus.SERVICE_UNAVAILABLE);
    assertThat(ex.getErrorCode()).isEqualTo(CircuitBreakerConstant.ERR_CIRCUIT_BREAKER_OPEN);
    assertThat(ex.getMessage()).isEqualTo(CircuitBreakerConstant.MSG_CIRCUIT_BREAKER_OPEN);
  }

  @Test
  @DisplayName("Should carry circuit breaker name in message when specified")
  void shouldCarryCircuitBreakerName() {
    final CircuitBreakerOpenException ex = new CircuitBreakerOpenException("PaymentGatewayCircuit");

    assertThat(ex.getHttpStatus()).isEqualTo(StandardHttpStatus.SERVICE_UNAVAILABLE);
    assertThat(ex.getMessage()).contains("PaymentGatewayCircuit");
  }
}

