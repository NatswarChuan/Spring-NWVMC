package io.github.natswarchuan.module.studio.constant;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import io.github.natswarchuan.common.constant.CommonConstant;
import java.lang.reflect.Constructor;
import java.lang.reflect.InvocationTargetException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * Unit tests verifying DevStudioConstant properties and constructor restrictions.
 *
 * @author NatswarChuan
 * @version 0.0.1
 * @since 2026-11-07
 */
class DevStudioConstantTest {

  @Test
  @DisplayName("Should throw UnsupportedOperationException when instantiated via reflection")
  void shouldThrowWhenInstantiated() throws NoSuchMethodException {
    final Constructor<DevStudioConstant> constructor = DevStudioConstant.class.getDeclaredConstructor();
    constructor.setAccessible(true);
    assertThatThrownBy(constructor::newInstance)
        .isInstanceOf(InvocationTargetException.class)
        .hasCauseInstanceOf(UnsupportedOperationException.class);
  }

  @Test
  @DisplayName("Should verify constant values")
  void shouldVerifyConstantValues() {
    assertThat(DevStudioConstant.PATH_STUDIO).isEqualTo("/system/studio");
    assertThat(DevStudioConstant.STUDIO_VERSION_BADGE)
        .isEqualTo("v" + CommonConstant.FRAMEWORK_VERSION + " (Java 21 LTS)");
    assertThat(DevStudioConstant.URL_SWAGGER_UI).isEqualTo("/swagger-ui/index.html");
    assertThat(DevStudioConstant.URL_TELEMETRY).isEqualTo("/api/v1/system/customizers");
  }
}

