package io.github.natswarchuan.customization.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import io.github.natswarchuan.common.response.ApiResponse;
import io.github.natswarchuan.customization.dto.CustomizerRegistrySummaryDto;
import io.github.natswarchuan.customization.helper.SpringEcosystemCustomizerRegistryHelper;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.ResponseEntity;

/**
 * Unit test for {@link CustomizerTelemetryApiController}.
 *
 * @author NatswarChuan
 * @version 0.0.1
 * @since 2026-11-07
 */
class CustomizerTelemetryApiControllerTest {

  @Test
  @DisplayName("Should return customizer registry summary wrapped in ApiResponse")
  void shouldReturnSummaryWrappedInApiResponse() {
    final SpringEcosystemCustomizerRegistryHelper registryHelper =
        mock(SpringEcosystemCustomizerRegistryHelper.class);

    final CustomizerRegistrySummaryDto expectedSummary = CustomizerRegistrySummaryDto.builder()
        .coreCustomizerCount(2)
        .platformAiCustomizerCount(1)
        .securityCustomizerCount(1)
        .dataCustomizerCount(3)
        .cloudCustomizerCount(1)
        .messagingCustomizerCount(2)
        .architectureCustomizerCount(1)
        .totalCustomizerCount(11)
        .build();

    when(registryHelper.getSummary()).thenReturn(expectedSummary);

    final CustomizerTelemetryApiController controller =
        new CustomizerTelemetryApiController(registryHelper);

    final ApiResponse<CustomizerRegistrySummaryDto> response =
        controller.getCustomizersTelemetry();

    assertThat(response).isNotNull();
    assertThat(response.isSuccess()).isTrue();
    assertThat(response.getData()).isEqualTo(expectedSummary);
    assertThat(response.getData().getTotalCustomizerCount()).isEqualTo(11);
  }
}

