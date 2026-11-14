package io.github.natswarchuan.common.constant;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.lang.reflect.Constructor;
import java.lang.reflect.InvocationTargetException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * Unit test for {@link RateLimitConstant}.
 *
 * @author NatswarChuan
 * @version 0.0.1
 * @since 2026-11-07
 */
class RateLimitConstantTest {

  @Test
  @DisplayName("Should verify RateLimitConstant values")
  void shouldVerifyConstants() {
    assertThat(RateLimitConstant.DEFAULT_REQUESTS_PER_WINDOW).isEqualTo(60);
    assertThat(RateLimitConstant.DEFAULT_WINDOW_SECONDS).isEqualTo(60);
    assertThat(RateLimitConstant.ERR_RATE_LIMIT_EXCEEDED).isEqualTo("error.rate_limit.exceeded");
    assertThat(RateLimitConstant.MSG_RATE_LIMIT_EXCEEDED).isNotEmpty();
    assertThat(RateLimitConstant.HEADER_RATE_LIMIT_REMAINING).isEqualTo("X-RateLimit-Remaining");
    assertThat(RateLimitConstant.HEADER_RATE_LIMIT_RESET).isEqualTo("X-RateLimit-Reset");
    assertThat(RateLimitConstant.LOG_RATE_LIMIT_EXCEEDED).isNotEmpty();
  }

  @Test
  @DisplayName("Private constructor should throw UnsupportedOperationException")
  void privateConstructorShouldThrow() throws NoSuchMethodException {
    final Constructor<RateLimitConstant> constructor = RateLimitConstant.class.getDeclaredConstructor();
    constructor.setAccessible(true);
    assertThatThrownBy(constructor::newInstance)
        .isInstanceOf(InvocationTargetException.class)
        .hasCauseInstanceOf(UnsupportedOperationException.class);
  }
}

