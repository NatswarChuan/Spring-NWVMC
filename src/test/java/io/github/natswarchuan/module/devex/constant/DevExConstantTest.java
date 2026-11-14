package io.github.natswarchuan.module.devex.constant;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.lang.reflect.Constructor;
import java.lang.reflect.InvocationTargetException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * Unit test for {@link DevExConstant}.
 *
 * @author NatswarChuan
 * @version 0.0.1
 * @since 2026-11-07
 */
class DevExConstantTest {

  @Test
  @DisplayName("Should verify DevExConstant values")
  void shouldVerifyConstants() {
    assertThat(DevExConstant.BANNER_LINE).isNotEmpty();
    assertThat(DevExConstant.BANNER_TITLE).isNotEmpty();
    assertThat(DevExConstant.BANNER_DOCS).isNotEmpty();
    assertThat(DevExConstant.BANNER_TELEMETRY).isNotEmpty();
    assertThat(DevExConstant.BANNER_SUMMARY).isNotEmpty();
    assertThat(DevExConstant.BANNER_TIP).isNotEmpty();
    assertThat(DevExConstant.MSG_MISSING_ID_FIX).isNotEmpty();
    assertThat(DevExConstant.MSG_MISSING_CONSTRUCTOR_FIX).isNotEmpty();
    assertThat(DevExConstant.MSG_ENTITY_VALID).isNotEmpty();
    assertThat(DevExConstant.DEFAULT_SERVER_PORT).isEqualTo("8080");
    assertThat(DevExConstant.PROP_SERVER_PORT).isEqualTo("server.port");
    assertThat(DevExConstant.PROP_CONTEXT_PATH).isEqualTo("server.servlet.context-path");
  }

  @Test
  @DisplayName("Private constructor should throw UnsupportedOperationException")
  void privateConstructorShouldThrow() throws NoSuchMethodException {
    final Constructor<DevExConstant> constructor = DevExConstant.class.getDeclaredConstructor();
    constructor.setAccessible(true);
    assertThatThrownBy(constructor::newInstance)
        .isInstanceOf(InvocationTargetException.class)
        .hasCauseInstanceOf(UnsupportedOperationException.class);
  }
}

