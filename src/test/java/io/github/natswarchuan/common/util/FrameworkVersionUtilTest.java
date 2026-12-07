package io.github.natswarchuan.common.util;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import io.github.natswarchuan.common.constant.CommonConstant;
import java.lang.reflect.Constructor;
import java.lang.reflect.InvocationTargetException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * Unit tests verifying {@link FrameworkVersionUtil}.
 *
 * @author NatswarChuan
 * @version 0.1.1
 * @since 2026-12-03
 */
public class FrameworkVersionUtilTest {

  @Test
  @DisplayName("resolveVersion returns active semantic release version 0.1.1")
  public void resolveVersion_ReturnsCurrentReleaseVersion() {
    assertThat(FrameworkVersionUtil.resolveVersion()).isEqualTo(CommonConstant.FRAMEWORK_VERSION);
    assertThat(FrameworkVersionUtil.resolveVersion()).isEqualTo("0.1.1");
  }

  @Test
  @DisplayName("Private utility constructor rejects instantiation")
  public void constructor_ThrowsUnsupportedOperationException() throws Exception {
    final Constructor<FrameworkVersionUtil> ctor =
        FrameworkVersionUtil.class.getDeclaredConstructor();
    ctor.setAccessible(true);
    assertThatThrownBy(ctor::newInstance)
        .isInstanceOf(InvocationTargetException.class)
        .hasCauseInstanceOf(UnsupportedOperationException.class);
  }
}
