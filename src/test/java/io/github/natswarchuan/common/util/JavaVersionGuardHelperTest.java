package io.github.natswarchuan.common.util;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.exception.custom.UnsupportedJavaVersionException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * Unit test verifying strict Java 21+ JVM version boundary enforcement.
 *
 * @author NatswarChuan
 * @version 0.0.1
 * @since 2026-11-07
 */
class JavaVersionGuardHelperTest {

  @Test
  @DisplayName("Should detect current JVM as Java 21 or higher")
  void shouldDetectCurrentJvmAsJava21OrHigher() {
    final int detectedVersion = JavaVersionGuardHelper.getDetectedJavaMajorVersion();
    assertThat(detectedVersion).isGreaterThanOrEqualTo(CommonConstant.MINIMUM_REQUIRED_JAVA_VERSION);
    assertThat(JavaVersionGuardHelper.isJava21OrHigher()).isTrue();
  }

  @Test
  @DisplayName("Should allow execution when running on Java 21 or higher")
  void shouldAllowExecutionOnJava21OrHigher() {
    assertThatCode(JavaVersionGuardHelper::enforceJava21OrHigher).doesNotThrowAnyException();
    assertThatCode(() -> JavaVersionGuardHelper.validateVersion(21)).doesNotThrowAnyException();
    assertThatCode(() -> JavaVersionGuardHelper.validateVersion(22)).doesNotThrowAnyException();
    assertThatCode(() -> JavaVersionGuardHelper.validateVersion(25)).doesNotThrowAnyException();
  }

  @Test
  @DisplayName("Should strictly reject Java 20 with UnsupportedJavaVersionException")
  void shouldRejectJava20() {
    assertThatThrownBy(() -> JavaVersionGuardHelper.validateVersion(20))
        .isInstanceOf(UnsupportedJavaVersionException.class)
        .hasMessageContaining(CommonConstant.MSG_UNSUPPORTED_JAVA_VERSION + "20");
  }

  @Test
  @DisplayName("Should strictly reject Java 17 (previous LTS) with UnsupportedJavaVersionException")
  void shouldRejectJava17() {
    assertThatThrownBy(() -> JavaVersionGuardHelper.validateVersion(17))
        .isInstanceOf(UnsupportedJavaVersionException.class)
        .hasMessageContaining(CommonConstant.MSG_UNSUPPORTED_JAVA_VERSION + "17");
  }

  @Test
  @DisplayName("Should strictly reject Java 11 (legacy LTS) with UnsupportedJavaVersionException")
  void shouldRejectJava11() {
    assertThatThrownBy(() -> JavaVersionGuardHelper.validateVersion(11))
        .isInstanceOf(UnsupportedJavaVersionException.class)
        .hasMessageContaining(CommonConstant.MSG_UNSUPPORTED_JAVA_VERSION + "11");
  }

  @Test
  @DisplayName("Should strictly reject Java 8 with UnsupportedJavaVersionException")
  void shouldRejectJava8() {
    assertThatThrownBy(() -> JavaVersionGuardHelper.validateVersion(8))
        .isInstanceOf(UnsupportedJavaVersionException.class)
        .hasMessageContaining(CommonConstant.MSG_UNSUPPORTED_JAVA_VERSION + "8");
  }

  @Test
  @DisplayName("Should verify UnsupportedJavaVersionException properties")
  void shouldVerifyExceptionProperties() {
    final UnsupportedJavaVersionException ex = new UnsupportedJavaVersionException(17);
    assertThat(ex.getErrorCode()).isEqualTo(CommonConstant.ERR_UNSUPPORTED_JAVA_VERSION);
    assertThat(ex.getStatusCode()).isEqualTo(500);
    assertThat(ex.getHttpStatus().value()).isEqualTo(500);
    assertThat(ex.getMessage()).contains("17");
  }
}

