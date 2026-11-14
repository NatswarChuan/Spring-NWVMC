package io.github.natswarchuan.common.dto;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * Unit test for {@link RateLimitBucketDto}.
 *
 * @author NatswarChuan
 * @version 0.0.1
 * @since 2026-11-07
 */
class RateLimitBucketDtoTest {

  @Test
  @DisplayName("Should create RateLimitBucketDto via factory method")
  void shouldCreateViaFactoryMethod() {
    final long timestamp = System.currentTimeMillis();
    final RateLimitBucketDto bucket = RateLimitBucketDto.createInitial(timestamp);

    assertThat(bucket).isNotNull();
    assertThat(bucket.getWindowStartTimestampMs()).isEqualTo(timestamp);
    assertThat(bucket.getCounter()).isNotNull();
    assertThat(bucket.getCounter().get()).isEqualTo(1);
  }

  @Test
  @DisplayName("Should support builder and mutation methods")
  void shouldSupportBuilderAndMutation() {
    final long timestamp = 123456789L;
    final RateLimitBucketDto bucket = RateLimitBucketDto.builder()
        .windowStartTimestampMs(timestamp)
        .counter(new AtomicInteger(5))
        .build();

    assertThat(bucket.getWindowStartTimestampMs()).isEqualTo(timestamp);
    assertThat(bucket.getCounter().get()).isEqualTo(5);

    bucket.setWindowStartTimestampMs(987654321L);
    assertThat(bucket.getWindowStartTimestampMs()).isEqualTo(987654321L);

    final RateLimitBucketDto cloned = bucket.toBuilder().windowStartTimestampMs(55555L).build();
    assertThat(cloned.getWindowStartTimestampMs()).isEqualTo(55555L);
  }
}

