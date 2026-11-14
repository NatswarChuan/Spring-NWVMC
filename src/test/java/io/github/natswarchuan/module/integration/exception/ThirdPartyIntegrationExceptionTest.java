package io.github.natswarchuan.module.integration.exception;

import static org.assertj.core.api.Assertions.assertThat;

import io.github.natswarchuan.common.constant.StandardHttpStatus;
import io.github.natswarchuan.module.integration.constant.ThirdPartyIntegrationConstant;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * Unit test for {@link ThirdPartyIntegrationException}.
 *
 * @author NatswarChuan
 * @version 0.0.1
 * @since 2026-11-07
 */
class ThirdPartyIntegrationExceptionTest {

  @Test
  @DisplayName("Default constructor should set StandardHttpStatus.BAD_GATEWAY and default message")
  void defaultConstructorShouldSetDefaults() {
    final ThirdPartyIntegrationException exception = new ThirdPartyIntegrationException();
    assertThat(exception.getHttpStatus()).isEqualTo(StandardHttpStatus.BAD_GATEWAY);
    assertThat(exception.getErrorCode()).isEqualTo(ThirdPartyIntegrationConstant.ERR_THIRD_PARTY_CALL_FAILED);
    assertThat(exception.getMessage()).isEqualTo(ThirdPartyIntegrationConstant.MSG_THIRD_PARTY_CALL_FAILED);
  }

  @Test
  @DisplayName("Service name and detail constructor should format message")
  void serviceNameAndDetailConstructorShouldFormatMessage() {
    final String service = "StripeGateway";
    final String detail = "Connection timed out";
    final ThirdPartyIntegrationException exception = new ThirdPartyIntegrationException(service, detail);
    assertThat(exception.getHttpStatus()).isEqualTo(StandardHttpStatus.BAD_GATEWAY);
    assertThat(exception.getErrorCode()).isEqualTo(ThirdPartyIntegrationConstant.ERR_THIRD_PARTY_CALL_FAILED);
    assertThat(exception.getMessage()).contains(service).contains(detail);
  }

  @Test
  @DisplayName("Service name and cause constructor should preserve cause")
  void serviceNameAndCauseConstructorShouldPreserveCause() {
    final String service = "PayPalGateway";
    final RuntimeException cause = new RuntimeException("Underlying network reset");
    final ThirdPartyIntegrationException exception = new ThirdPartyIntegrationException(service, cause);
    assertThat(exception.getHttpStatus()).isEqualTo(StandardHttpStatus.BAD_GATEWAY);
    assertThat(exception.getErrorCode()).isEqualTo(ThirdPartyIntegrationConstant.ERR_THIRD_PARTY_CALL_FAILED);
    assertThat(exception.getCause()).isEqualTo(cause);
    assertThat(exception.getMessage()).contains(service);
  }
}
