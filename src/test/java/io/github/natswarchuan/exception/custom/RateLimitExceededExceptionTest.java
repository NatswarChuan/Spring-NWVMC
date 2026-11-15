package io.github.natswarchuan.exception.custom;


import io.github.natswarchuan.exception.RateLimitExceededException;
import static org.assertj.core.api.Assertions.assertThat;

import io.github.natswarchuan.common.constant.RateLimitConstant;
import io.github.natswarchuan.common.constant.StandardHttpStatus;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * Unit tests verifying {@link RateLimitExceededException}.
 *
 * @author NatswarChuan
 * @version 0.0.1
 * @since 2026-11-07
 */
class RateLimitExceededExceptionTest {

  @Test
  @DisplayName("Should carry HTTP 429 Too Many Requests and proper error code")
  void shouldCarryHttpStatusAndErrorCode() {
    final RateLimitExceededException ex = new RateLimitExceededException("Quota exceeded");

    assertThat(ex.getHttpStatus()).isEqualTo(StandardHttpStatus.TOO_MANY_REQUESTS);
    assertThat(ex.getErrorCode()).isEqualTo(RateLimitConstant.ERR_RATE_LIMIT_EXCEEDED);
    assertThat(ex.getMessage()).isEqualTo("Quota exceeded");
  }
}

