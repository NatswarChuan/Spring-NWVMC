package io.github.natswarchuan.module.integration.dto;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.Map;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * Unit test for {@link ThirdPartyCallResponseDto}.
 *
 * @author NatswarChuan
 * @version 0.0.1
 * @since 2026-11-07
 */
class ThirdPartyCallResponseDtoTest {

  @Test
  @DisplayName("Should verify Builder, Getters, and Setters for ThirdPartyCallResponseDto")
  void shouldVerifyBuilderAndGetters() {
    final Map<String, String> responseHeaders = Map.of("Content-Type", "application/json");
    final ThirdPartyCallResponseDto dto = ThirdPartyCallResponseDto.builder()
        .serviceName("PaymentService")
        .statusCode(200)
        .responseBody("{\"status\": \"APPROVED\"}")
        .responseHeaders(responseHeaders)
        .executionTimeMs(150L)
        .build();

    assertThat(dto.getServiceName()).isEqualTo("PaymentService");
    assertThat(dto.getStatusCode()).isEqualTo(200);
    assertThat(dto.getResponseBody()).isEqualTo("{\"status\": \"APPROVED\"}");
    assertThat(dto.getResponseHeaders()).isEqualTo(responseHeaders);
    assertThat(dto.getExecutionTimeMs()).isEqualTo(150L);

    final ThirdPartyCallResponseDto copy = dto.toBuilder()
        .statusCode(201)
        .build();
    assertThat(copy.getStatusCode()).isEqualTo(201);
    assertThat(copy.getServiceName()).isEqualTo(dto.getServiceName());

    final ThirdPartyCallResponseDto emptyDto = new ThirdPartyCallResponseDto();
    emptyDto.setStatusCode(404);
    assertThat(emptyDto.getStatusCode()).isEqualTo(404);
  }
}

