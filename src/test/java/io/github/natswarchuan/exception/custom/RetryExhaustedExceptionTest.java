package io.github.natswarchuan.exception.custom;


import io.github.natswarchuan.exception.RetryExhaustedException;
import static org.assertj.core.api.Assertions.assertThat;

import io.github.natswarchuan.common.constant.RetryConstant;
import io.github.natswarchuan.common.constant.StandardHttpStatus;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * Unit test for {@link RetryExhaustedException}.
 *
 * @author NatswarChuan
 * @version 0.0.1
 * @since 2026-11-07
 */
class RetryExhaustedExceptionTest {

  @Test
  @DisplayName("Should carry HTTP 500 and default error code")
  void shouldCarryHttpStatusAndErrorCode() {
    final RetryExhaustedException ex = new RetryExhaustedException();

    assertThat(ex.getHttpStatus()).isEqualTo(StandardHttpStatus.INTERNAL_SERVER_ERROR);
    assertThat(ex.getErrorCode()).isEqualTo(RetryConstant.ERR_RETRY_EXHAUSTED);
    assertThat(ex.getMessage()).isEqualTo(RetryConstant.MSG_RETRY_EXHAUSTED);
  }

  @Test
  @DisplayName("Should carry custom message and cause")
  void shouldCarryCustomMessageAndCause() {
    final RuntimeException cause = new RuntimeException("DB Connection Reset");
    final RetryExhaustedException ex = new RetryExhaustedException("Exhausted all retries", cause);

    assertThat(ex.getHttpStatus()).isEqualTo(StandardHttpStatus.INTERNAL_SERVER_ERROR);
    assertThat(ex.getMessage()).isEqualTo("Exhausted all retries");
    assertThat(ex.getCause()).isEqualTo(cause);
  }
}

