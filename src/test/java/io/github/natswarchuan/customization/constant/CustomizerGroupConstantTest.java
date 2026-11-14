package io.github.natswarchuan.customization.constant;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.lang.reflect.Constructor;
import java.lang.reflect.InvocationTargetException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * Unit test for {@link CustomizerGroupConstant}.
 *
 * @author NatswarChuan
 * @version 0.0.1
 * @since 2026-11-07
 */
class CustomizerGroupConstantTest {

  @Test
  @DisplayName("Should verify CustomizerGroupConstant values")
  void shouldVerifyConstants() {
    assertThat(CustomizerGroupConstant.GROUP_1_CORE).isEqualTo("SpringCore");
    assertThat(CustomizerGroupConstant.GROUP_2_PLATFORM_AI).isEqualTo("PlatformAi");
    assertThat(CustomizerGroupConstant.GROUP_3_SECURITY).isEqualTo("SecurityIdentity");
    assertThat(CustomizerGroupConstant.GROUP_4_DATA).isEqualTo("DataAccess");
    assertThat(CustomizerGroupConstant.GROUP_5_CLOUD).isEqualTo("SpringCloud");
    assertThat(CustomizerGroupConstant.GROUP_6_MESSAGING).isEqualTo("MessagingIntegration");
    assertThat(CustomizerGroupConstant.GROUP_7_ARCHITECTURE).isEqualTo("ArchitectureExtension");

    assertThat(CustomizerGroupConstant.TITLE_GROUP_1).isNotEmpty();
    assertThat(CustomizerGroupConstant.TITLE_GROUP_2).isNotEmpty();
    assertThat(CustomizerGroupConstant.TITLE_GROUP_3).isNotEmpty();
    assertThat(CustomizerGroupConstant.TITLE_GROUP_4).isNotEmpty();
    assertThat(CustomizerGroupConstant.TITLE_GROUP_5).isNotEmpty();
    assertThat(CustomizerGroupConstant.TITLE_GROUP_6).isNotEmpty();
    assertThat(CustomizerGroupConstant.TITLE_GROUP_7).isNotEmpty();

    assertThat(CustomizerGroupConstant.PATH_CUSTOMIZER_SUMMARY).isEqualTo("/api/v1/system/customizers");
    assertThat(CustomizerGroupConstant.SWAGGER_TAG_CUSTOMIZATION).isNotEmpty();
    assertThat(CustomizerGroupConstant.LOG_CUSTOMIZER_INVOKE_START).isNotEmpty();
    assertThat(CustomizerGroupConstant.LOG_CUSTOMIZER_INVOKE_FINISH).isNotEmpty();
    assertThat(CustomizerGroupConstant.LOG_REGISTRY_INIT).isNotEmpty();
  }

  @Test
  @DisplayName("Private constructor should throw UnsupportedOperationException")
  void privateConstructorShouldThrow() throws NoSuchMethodException {
    final Constructor<CustomizerGroupConstant> constructor =
        CustomizerGroupConstant.class.getDeclaredConstructor();
    constructor.setAccessible(true);
    assertThatThrownBy(constructor::newInstance)
        .isInstanceOf(InvocationTargetException.class)
        .hasCauseInstanceOf(UnsupportedOperationException.class);
  }
}

