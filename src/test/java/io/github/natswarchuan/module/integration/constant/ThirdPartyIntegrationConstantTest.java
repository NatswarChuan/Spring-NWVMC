package io.github.natswarchuan.module.integration.constant;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.lang.reflect.Constructor;
import java.lang.reflect.InvocationTargetException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * Unit test for {@link ThirdPartyIntegrationConstant}.
 *
 * @author NatswarChuan
 * @version 0.0.1
 * @since 2026-11-07
 */
class ThirdPartyIntegrationConstantTest {

  @Test
  @DisplayName("Should verify ThirdPartyIntegrationConstant values")
  void shouldVerifyConstants() {
    assertThat(ThirdPartyIntegrationConstant.DEFAULT_CONNECT_TIMEOUT_SECONDS).isEqualTo(5);
    assertThat(ThirdPartyIntegrationConstant.DEFAULT_READ_TIMEOUT_SECONDS).isEqualTo(15);
    assertThat(ThirdPartyIntegrationConstant.ERR_THIRD_PARTY_CALL_FAILED).isEqualTo("error.integration.third_party_failed");
    assertThat(ThirdPartyIntegrationConstant.MSG_THIRD_PARTY_CALL_FAILED).isNotEmpty();
    assertThat(ThirdPartyIntegrationConstant.MSG_REQUEST_REQUIRED).isNotEmpty();
    assertThat(ThirdPartyIntegrationConstant.MSG_FAIL_PREFIX).isNotEmpty();
    assertThat(ThirdPartyIntegrationConstant.MSG_FAIL_SUFFIX).isNotEmpty();
    assertThat(ThirdPartyIntegrationConstant.MSG_FAIL_DELIMITER).isNotEmpty();
    assertThat(ThirdPartyIntegrationConstant.LOG_OUTBOUND_CALL_START).isNotEmpty();
    assertThat(ThirdPartyIntegrationConstant.LOG_OUTBOUND_CALL_SUCCESS).isNotEmpty();
    assertThat(ThirdPartyIntegrationConstant.LOG_OUTBOUND_CALL_FAILURE).isNotEmpty();
  }

  @Test
  @DisplayName("Private constructor should throw UnsupportedOperationException")
  void privateConstructorShouldThrow() throws NoSuchMethodException {
    final Constructor<ThirdPartyIntegrationConstant> constructor =
        ThirdPartyIntegrationConstant.class.getDeclaredConstructor();
    constructor.setAccessible(true);
    assertThatThrownBy(constructor::newInstance)
        .isInstanceOf(InvocationTargetException.class)
        .hasCauseInstanceOf(UnsupportedOperationException.class);
  }
}

