package io.github.natswarchuan.module.event.dto;

import io.github.natswarchuan.module.event.constant.CloudEventConstant;
import java.time.Instant;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Unit tests verifying {@link CloudEventEnvelopeDto}.
 *
 * @author NatswarChuan
 * @version 0.0.1
 * @since 2026-11-07
 */
class CloudEventEnvelopeDtoTest {

  @Test
  @DisplayName("Should create standard CloudEvents envelope with factory method")
  void testCreateFactory() {
    final String id = "0193132e-4b47-7354-9a99-b1d3d6232670";
    final String source = "/api/v1/products";
    final String type = "io.github.natswarchuan.product.created";
    final String payload = "{\"name\":\"Laptop\"}";
    final String traceparent = "trace-12345";

    final CloudEventEnvelopeDto<String> envelope =
        CloudEventEnvelopeDto.<String>builder()
            .specversion(CloudEventConstant.SPEC_VERSION_1_0)
            .id(id)
            .source(source)
            .type(type)
            .datacontenttype(CloudEventConstant.CONTENT_TYPE_JSON)
            .time(Instant.now())
            .data(payload)
            .traceparent(traceparent)
            .build();

    assertThat(envelope.getSpecversion()).isEqualTo(CloudEventConstant.SPEC_VERSION_1_0);
    assertThat(envelope.getId()).isEqualTo(id);
    assertThat(envelope.getSource()).isEqualTo(source);
    assertThat(envelope.getType()).isEqualTo(type);
    assertThat(envelope.getDatacontenttype()).isEqualTo(CloudEventConstant.CONTENT_TYPE_JSON);
    assertThat(envelope.getData()).isEqualTo(payload);
    assertThat(envelope.getTraceparent()).isEqualTo(traceparent);
    assertThat(envelope.getTime()).isNotNull();
    assertThat(envelope.toString()).contains("specversion=1.0");
  }

  @Test
  @DisplayName("Should support builder and no-arg constructor")
  void testBuilderAndConstructors() {
    final CloudEventEnvelopeDto<Integer> envelope = CloudEventEnvelopeDto.<Integer>builder()
        .id("id-1")
        .source("/source")
        .type("type.one")
        .data(42)
        .build();

    assertThat(envelope.getId()).isEqualTo("id-1");
    assertThat(envelope.getData()).isEqualTo(42);
    assertThat(envelope.getSpecversion()).isEqualTo("1.0");

    final CloudEventEnvelopeDto<Void> empty = new CloudEventEnvelopeDto<>();
    assertThat(empty.getData()).isNull();
  }
}

