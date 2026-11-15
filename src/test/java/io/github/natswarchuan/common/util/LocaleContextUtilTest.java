package io.github.natswarchuan.common.util;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.lang.reflect.Constructor;
import java.lang.reflect.InvocationTargetException;
import java.util.Locale;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * Unit tests verifying {@link LocaleContextUtil} thread-local binding, clearing, and utility
 * constructor enforcement.
 *
 * @author NatswarChuan
 * @version 0.0.1
 * @since 2026-11-15
 */
class LocaleContextUtilTest {

  @AfterEach
  void tearDown() {
    LocaleContextUtil.clearLocale();
  }

  @Test
  @DisplayName("Should throw UnsupportedOperationException when instantiated via reflection")
  void shouldRejectUtilityInstantiation() throws NoSuchMethodException {
    final Constructor<LocaleContextUtil> ctor = LocaleContextUtil.class.getDeclaredConstructor();
    ctor.setAccessible(true);
    assertThatThrownBy(ctor::newInstance)
        .isInstanceOf(InvocationTargetException.class)
        .hasCauseInstanceOf(UnsupportedOperationException.class);
  }

  @Test
  @DisplayName("Should bind, retrieve, and clear active thread-local Locale")
  void shouldBindAndClearLocale() {
    assertThat(LocaleContextUtil.getLocale()).isNull();

    final Locale vietnamese = Locale.forLanguageTag("vi");
    LocaleContextUtil.setLocale(vietnamese);
    assertThat(LocaleContextUtil.getLocale()).isEqualTo(vietnamese);

    LocaleContextUtil.clearLocale();
    assertThat(LocaleContextUtil.getLocale()).isNull();
  }

  @Test
  @DisplayName("Should remove thread-local Locale when setLocale receives null")
  void shouldRemoveLocaleWhenNullSet() {
    LocaleContextUtil.setLocale(Locale.JAPANESE);
    assertThat(LocaleContextUtil.getLocale()).isEqualTo(Locale.JAPANESE);

    LocaleContextUtil.setLocale(null);
    assertThat(LocaleContextUtil.getLocale()).isNull();
  }
}

