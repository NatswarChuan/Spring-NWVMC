package io.github.natswarchuan.module.event.constant;

import java.lang.reflect.Constructor;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * Unit tests verifying {@link CloudEventConstant}.
 *
 * @author NatswarChuan
 * @version 0.0.1
 * @since 2026-11-07
 */
class CloudEventConstantTest {

  @Test
  @DisplayName("Should verify private constructor throws UnsupportedOperationException")
  void testPrivateConstructor() throws Exception {
    final Constructor<CloudEventConstant> constructor =
        CloudEventConstant.class.getDeclaredConstructor();
    constructor.setAccessible(true);
    assertThatThrownBy(constructor::newInstance)
        .hasCauseInstanceOf(UnsupportedOperationException.class);
  }

  @Test
  @DisplayName("Should verify CloudEvents 1.0 specification constants")
  void testConstants() {
    assertThat(CloudEventConstant.SPEC_VERSION_1_0).isEqualTo("1.0");
    assertThat(CloudEventConstant.CONTENT_TYPE_JSON).isEqualTo("application/json");
    assertThat(CloudEventConstant.EVENT_TYPE_PREFIX).isEqualTo("io.github.natswarchuan.");
    assertThat(CloudEventConstant.ACTION_CREATED).isEqualTo(".created");
    assertThat(CloudEventConstant.ACTION_UPDATED).isEqualTo(".updated");
    assertThat(CloudEventConstant.ACTION_DELETED).isEqualTo(".deleted");
    assertThat(CloudEventConstant.ACTION_TRANSITIONED).isEqualTo(".transitioned");
    assertThat(CloudEventConstant.HEADER_CE_SPECVERSION).isEqualTo("ce-specversion");
    assertThat(CloudEventConstant.HEADER_CE_TYPE).isEqualTo("ce-type");
    assertThat(CloudEventConstant.HEADER_CE_SOURCE).isEqualTo("ce-source");
    assertThat(CloudEventConstant.HEADER_CE_ID).isEqualTo("ce-id");
    assertThat(CloudEventConstant.HEADER_CE_TIME).isEqualTo("ce-time");
    assertThat(CloudEventConstant.HEADER_CE_TRACEPARENT).isEqualTo("ce-traceparent");
  }
}

