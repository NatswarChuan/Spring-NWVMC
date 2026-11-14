package io.github.natswarchuan.module.integration.dto;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.Map;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * Unit test for {@link ThirdPartyCallRequestDto}.
 *
 * @author NatswarChuan
 * @version 0.0.1
 * @since 2026-11-07
 */
class ThirdPartyCallRequestDtoTest {

  @Test
  @DisplayName("Should verify Builder, Getters, and Setters for ThirdPartyCallRequestDto")
  void shouldVerifyBuilderAndGetters() {
    final Map<String, String> headers = Map.of("Authorization", "Bearer test-token");
    final ThirdPartyCallRequestDto dto = ThirdPartyCallRequestDto.builder()
        .serviceName("PaymentService")
        .targetUrl("https://api.example.com/pay")
        .httpMethod("POST")
        .headers(headers)
        .payload("{\"amount\": 1000}")
        .build();

    assertThat(dto.getServiceName()).isEqualTo("PaymentService");
    assertThat(dto.getTargetUrl()).isEqualTo("https://api.example.com/pay");
    assertThat(dto.getHttpMethod()).isEqualTo("POST");
    assertThat(dto.getHeaders()).isEqualTo(headers);
    assertThat(dto.getPayload()).isEqualTo("{\"amount\": 1000}");

    final ThirdPartyCallRequestDto copy = dto.toBuilder()
        .serviceName("UpdatedPaymentService")
        .build();
    assertThat(copy.getServiceName()).isEqualTo("UpdatedPaymentService");
    assertThat(copy.getTargetUrl()).isEqualTo(dto.getTargetUrl());

    final ThirdPartyCallRequestDto emptyDto = new ThirdPartyCallRequestDto();
    emptyDto.setServiceName("Empty");
    assertThat(emptyDto.getServiceName()).isEqualTo("Empty");
  }
}

