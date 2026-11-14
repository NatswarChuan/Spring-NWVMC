package io.github.natswarchuan.common.constant;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.lang.reflect.Constructor;
import java.lang.reflect.InvocationTargetException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * Unit test for {@link RetryConstant}.
 *
 * @author NatswarChuan
 * @version 0.0.1
 * @since 2026-11-07
 */
class RetryConstantTest {

  @Test
  @DisplayName("Should verify RetryConstant values")
  void shouldVerifyConstants() {
    assertThat(RetryConstant.DEFAULT_MAX_ATTEMPTS).isEqualTo(3);
    assertThat(RetryConstant.DEFAULT_WAIT_DURATION_MS).isEqualTo(500L);
    assertThat(RetryConstant.DEFAULT_BACKOFF_MULTIPLIER).isEqualTo(2.0d);
    assertThat(RetryConstant.ERR_RETRY_EXHAUSTED).isEqualTo("error.resilience.retry_exhausted");
    assertThat(RetryConstant.MSG_RETRY_EXHAUSTED).isNotEmpty();
    assertThat(RetryConstant.LOG_RETRY_ATTEMPT).isNotEmpty();
    assertThat(RetryConstant.LOG_RETRY_EXHAUSTED).isNotEmpty();
  }

  @Test
  @DisplayName("Private constructor should throw UnsupportedOperationException")
  void privateConstructorShouldThrow() throws NoSuchMethodException {
    final Constructor<RetryConstant> constructor = RetryConstant.class.getDeclaredConstructor();
    constructor.setAccessible(true);
    assertThatThrownBy(constructor::newInstance)
        .isInstanceOf(InvocationTargetException.class)
        .hasCauseInstanceOf(UnsupportedOperationException.class);
  }
}

