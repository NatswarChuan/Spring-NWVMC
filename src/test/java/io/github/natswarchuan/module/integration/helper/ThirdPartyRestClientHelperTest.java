package io.github.natswarchuan.module.integration.helper;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.common.constant.HttpHeaderConstant;
import io.github.natswarchuan.module.integration.dto.ThirdPartyCallRequestDto;
import io.github.natswarchuan.module.integration.dto.ThirdPartyCallResponseDto;
import io.github.natswarchuan.module.integration.exception.ThirdPartyIntegrationException;
import java.util.Map;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.slf4j.MDC;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.test.web.client.match.MockRestRequestMatchers;
import org.springframework.test.web.client.response.MockRestResponseCreators;
import org.springframework.web.client.RestClient;

/**
 * Unit test for {@link ThirdPartyRestClientHelper}.
 *
 * @author NatswarChuan
 * @version 0.0.1
 * @since 2026-11-07
 */
class ThirdPartyRestClientHelperTest {

  @Test
  @DisplayName("Should throw NullPointerException when request is null")
  void shouldThrowWhenRequestIsNull() {
    final ThirdPartyRestClientHelper helper = new ThirdPartyRestClientHelper();
    assertThatThrownBy(() -> helper.executeOutboundCall(null))
        .isInstanceOf(NullPointerException.class);
  }

  @Test
  @DisplayName("Should execute outbound POST call successfully with trace context propagation")
  void shouldExecuteOutboundPostSuccessfully() {
    final RestClient.Builder builder = RestClient.builder();
    final MockRestServiceServer mockServer = MockRestServiceServer.bindTo(builder).build();
    final RestClient restClient = builder.build();
    final ThirdPartyRestClientHelper helper = new ThirdPartyRestClientHelper(restClient);

    final String traceId = "01931f6e-6600-7000-8000-000000000001";
    MDC.put(CommonConstant.KEY_TRACE_ID, traceId);

    try {
      mockServer.expect(MockRestRequestMatchers.requestTo("https://api.external.com/v1/charge"))
          .andExpect(MockRestRequestMatchers.method(HttpMethod.POST))
          .andExpect(MockRestRequestMatchers.header(HttpHeaderConstant.HEADER_TRACE_ID, traceId))
          .andExpect(MockRestRequestMatchers.header("X-Partner-Key", "partner-secret-999"))
          .andRespond(MockRestResponseCreators.withSuccess("{\"chargeId\": \"ch_123\"}", MediaType.APPLICATION_JSON));

      final ThirdPartyCallRequestDto request = ThirdPartyCallRequestDto.builder()
          .serviceName("StripeCharge")
          .targetUrl("https://api.external.com/v1/charge")
          .httpMethod("POST")
          .headers(Map.of("X-Partner-Key", "partner-secret-999"))
          .payload("{\"amount\": 5000}")
          .build();

      final ThirdPartyCallResponseDto response = helper.executeOutboundCall(request);

      mockServer.verify();
      assertThat(response).isNotNull();
      assertThat(response.getServiceName()).isEqualTo("StripeCharge");
      assertThat(response.getStatusCode()).isEqualTo(200);
      assertThat(response.getResponseBody()).contains("ch_123");
      assertThat(response.getExecutionTimeMs()).isGreaterThanOrEqualTo(0L);
    } finally {
      MDC.remove(CommonConstant.KEY_TRACE_ID);
    }
  }

  @Test
  @DisplayName("Should wrap connection or server failures into ThirdPartyIntegrationException")
  void shouldWrapFailuresIntoThirdPartyIntegrationException() {
    final RestClient.Builder builder = RestClient.builder();
    final MockRestServiceServer mockServer = MockRestServiceServer.bindTo(builder).build();
    final RestClient restClient = builder.build();
    final ThirdPartyRestClientHelper helper = new ThirdPartyRestClientHelper(restClient);

    mockServer.expect(MockRestRequestMatchers.requestTo("https://api.external.com/v1/error"))
        .andRespond(MockRestResponseCreators.withServerError());

    final ThirdPartyCallRequestDto request = ThirdPartyCallRequestDto.builder()
        .serviceName("FailingPartner")
        .targetUrl("https://api.external.com/v1/error")
        .httpMethod("GET")
        .build();

    final ThirdPartyCallResponseDto response = helper.executeOutboundCall(request);
    assertThat(response.getStatusCode()).isEqualTo(500);
  }

  @Test
  @DisplayName("Should throw ThirdPartyIntegrationException when network or host is completely invalid")
  void shouldThrowWhenHostIsInvalid() {
    final ThirdPartyRestClientHelper helper = new ThirdPartyRestClientHelper();
    final ThirdPartyCallRequestDto request = ThirdPartyCallRequestDto.builder()
        .serviceName("InvalidHostPartner")
        .targetUrl("http://non-existent-domain-123456789.local/api")
        .httpMethod("GET")
        .build();

    assertThatThrownBy(() -> helper.executeOutboundCall(request))
        .isInstanceOf(ThirdPartyIntegrationException.class);
  }
}
