package io.github.natswarchuan.core.resilience.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import io.github.natswarchuan.common.response.ApiResponse;
import io.github.natswarchuan.core.helper.DeclarativeCircuitBreakerHelper;
import io.github.natswarchuan.core.resilience.dto.CircuitBreakerStatusDto;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

/**
 * Unit test for {@link CircuitBreakerTelemetryApiController}.
 *
 * @author NatswarChuan
 * @version 0.0.1
 * @since 2026-11-07
 */
class CircuitBreakerTelemetryApiControllerTest {

  private DeclarativeCircuitBreakerHelper circuitBreakerHelper;
  private CircuitBreakerTelemetryApiController controller;

  @BeforeEach
  void setUp() {
    this.circuitBreakerHelper = mock(DeclarativeCircuitBreakerHelper.class);
    this.controller = new CircuitBreakerTelemetryApiController(circuitBreakerHelper);
  }

  @Test
  @DisplayName("Should return circuit breakers telemetry list with HTTP 200 OK")
  void shouldReturnTelemetryList() {
    final CircuitBreakerStatusDto statusDto = CircuitBreakerStatusDto.builder()
        .circuitBreakerName("ProductController_customCheckout")
        .state("CLOSED")
        .failureRate(0.0f)
        .failureRateThreshold(50.0f)
        .numberOfSuccessfulCalls(50)
        .numberOfFailedCalls(0)
        .numberOfNotPermittedCalls(0L)
        .build();

    when(circuitBreakerHelper.getAllCircuitBreakerStatuses()).thenReturn(List.of(statusDto));

    final ApiResponse<List<CircuitBreakerStatusDto>> response =
        controller.getCircuitBreakersTelemetry();

    assertThat(response.isSuccess()).isTrue();
    assertThat(response.getData()).hasSize(1);
    assertThat(response.getData().get(0).getCircuitBreakerName())
        .isEqualTo("ProductController_customCheckout");
  }
}

