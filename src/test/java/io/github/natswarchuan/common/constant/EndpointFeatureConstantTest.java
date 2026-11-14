package io.github.natswarchuan.common.constant;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.lang.reflect.Constructor;
import java.lang.reflect.InvocationTargetException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * Unit test for {@link EndpointFeatureConstant}.
 *
 * @author NatswarChuan
 * @version 0.0.1
 * @since 2026-11-07
 */
class EndpointFeatureConstantTest {

  @Test
  @DisplayName("Should verify EndpointFeatureConstant method and group names")
  void shouldVerifyConstants() {
    assertThat(EndpointFeatureConstant.METHOD_GET_PAGE).isEqualTo("getPage");
    assertThat(EndpointFeatureConstant.METHOD_DELETE).isEqualTo("delete");
    assertThat(EndpointFeatureConstant.METHOD_BATCH_DELETE).isEqualTo("batchDelete");
    assertThat(EndpointFeatureConstant.METHOD_STREAM_EVENTS).isEqualTo("streamEvents");
    assertThat(EndpointFeatureConstant.METHOD_AI_QUERY).isEqualTo("aiQuery");
    assertThat(EndpointFeatureConstant.GROUP_READ).isEqualTo("READ");
    assertThat(EndpointFeatureConstant.GROUP_WRITE).isEqualTo("WRITE");
    assertThat(EndpointFeatureConstant.GROUP_DELETE).isEqualTo("DELETE");
    assertThat(EndpointFeatureConstant.GROUP_BATCH).isEqualTo("BATCH");
    assertThat(EndpointFeatureConstant.GROUP_ANALYTICS).isEqualTo("ANALYTICS");
    assertThat(EndpointFeatureConstant.GROUP_AI).isEqualTo("AI");
    assertThat(EndpointFeatureConstant.GROUP_STREAM).isEqualTo("STREAM");
  }

  @Test
  @DisplayName("Private constructor should throw UnsupportedOperationException")
  void privateConstructorShouldThrow() throws NoSuchMethodException {
    final Constructor<EndpointFeatureConstant> constructor = EndpointFeatureConstant.class.getDeclaredConstructor();
    constructor.setAccessible(true);
    assertThatThrownBy(constructor::newInstance)
        .isInstanceOf(InvocationTargetException.class)
        .hasCauseInstanceOf(UnsupportedOperationException.class);
  }
}

