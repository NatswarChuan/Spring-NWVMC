package io.github.natswarchuan.common.dto;

import java.util.concurrent.atomic.AtomicInteger;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * Top-level carrier representing an active time-window rate limiting slot.
 *
 * @author NatswarChuan
 * @version 0.0.1
 * @since 2026-11-07
 */
@Getter
@Setter
@Builder(toBuilder = true)
@NoArgsConstructor
@AllArgsConstructor
public class RateLimitBucketDto {

  private long windowStartTimestampMs;
  private AtomicInteger counter;

  /**
   * Factory method to create an initialized bucket with counter at 1.
   *
   * @param windowStartTimestampMs window timestamp
   * @return initialized RateLimitBucketDto
   */
  public static RateLimitBucketDto createInitial(final long windowStartTimestampMs) {
    return RateLimitBucketDto.builder()
        .windowStartTimestampMs(windowStartTimestampMs)
        .counter(new AtomicInteger(1))
        .build();
  }
}

