package io.github.natswarchuan.common.dto;

import java.util.concurrent.atomic.AtomicInteger;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * State container for request rate-limiting sliding windows.
 *
 * <p>Tracks epoch second timestamp and atomic request count.
 *
 * @author NatswarChuan
 */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class RateLimitCounterDto {

  private long epochSecond;
  private AtomicInteger count;
}

