package io.github.natswarchuan.common.util;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.lang.reflect.Constructor;
import java.lang.reflect.InvocationTargetException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * Unit tests verifying constant-time secret and HMAC digest comparison in {@link
 * ConstantTimeComparisonUtil}.
 *
 * @author NatswarChuan
 * @version 0.0.2
 * @since 2026-11-15
 */
class ConstantTimeComparisonUtilTest {

  @Test
  @DisplayName("Should forbid reflective instantiation of utility class")
  void shouldForbidUtilityInstantiation() throws NoSuchMethodException {
    final Constructor<ConstantTimeComparisonUtil> ctor =
        ConstantTimeComparisonUtil.class.getDeclaredConstructor();
    ctor.setAccessible(true);
    assertThatThrownBy(ctor::newInstance)
        .isInstanceOf(InvocationTargetException.class)
        .hasCauseInstanceOf(UnsupportedOperationException.class);
  }

  @Test
  @DisplayName("Should return true for identical ASCII, UTF-8 multibyte, and empty strings")
  void shouldReturnTrueForMatchingValues() {
    assertThat(ConstantTimeComparisonUtil.constantTimeEquals("abc-123", "abc-123")).isTrue();
    assertThat(ConstantTimeComparisonUtil.constantTimeEquals("mật-khẩu-việt", "mật-khẩu-việt"))
        .isTrue();
    assertThat(ConstantTimeComparisonUtil.constantTimeEquals("", "")).isTrue();
  }

  @Test
  @DisplayName("Should return false for mismatched lengths, mismatched content, or null arguments")
  void shouldReturnFalseForNonMatchingOrNullValues() {
    assertThat(ConstantTimeComparisonUtil.constantTimeEquals("abc-123", "abc-124")).isFalse();
    assertThat(ConstantTimeComparisonUtil.constantTimeEquals("abc", "abcd")).isFalse();
    assertThat(ConstantTimeComparisonUtil.constantTimeEquals(null, "abc")).isFalse();
    assertThat(ConstantTimeComparisonUtil.constantTimeEquals("abc", null)).isFalse();
    assertThat(ConstantTimeComparisonUtil.constantTimeEquals(null, null)).isFalse();
  }
}
