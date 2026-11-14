package io.github.natswarchuan.core.resilience.dto;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * Unit test for {@link CircuitBreakerStatusDto}.
 *
 * @author NatswarChuan
 * @version 0.0.1
 * @since 2026-11-07
 */
class CircuitBreakerStatusDtoTest {

  @Test
  @DisplayName("Should create and mutate CircuitBreakerStatusDto via builder")
  void shouldSupportBuilderAndGetters() {
    final CircuitBreakerStatusDto dto = CircuitBreakerStatusDto.builder()
        .circuitBreakerName("TestCircuit")
        .state("CLOSED")
        .failureRate(12.5f)
        .failureRateThreshold(50.0f)
        .numberOfSuccessfulCalls(88)
        .numberOfFailedCalls(12)
        .numberOfNotPermittedCalls(3L)
        .build();

    assertThat(dto.getCircuitBreakerName()).isEqualTo("TestCircuit");
    assertThat(dto.getState()).isEqualTo("CLOSED");
    assertThat(dto.getFailureRate()).isEqualTo(12.5f);
    assertThat(dto.getFailureRateThreshold()).isEqualTo(50.0f);
    assertThat(dto.getNumberOfSuccessfulCalls()).isEqualTo(88);
    assertThat(dto.getNumberOfFailedCalls()).isEqualTo(12);
    assertThat(dto.getNumberOfNotPermittedCalls()).isEqualTo(3L);

    dto.setState("HALF_OPEN");
    assertThat(dto.getState()).isEqualTo("HALF_OPEN");

    final CircuitBreakerStatusDto cloned = dto.toBuilder().state("OPEN").build();
    assertThat(cloned.getState()).isEqualTo("OPEN");
  }
}

