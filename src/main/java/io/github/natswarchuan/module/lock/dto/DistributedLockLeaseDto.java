package io.github.natswarchuan.module.lock.dto;

import io.github.natswarchuan.common.constant.CommonConstant;
import java.util.concurrent.atomic.AtomicLong;
import java.util.concurrent.locks.ReentrantLock;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;

/**
 * Immutable lease wrapper holding a fair {@link ReentrantLock} and its expiration epoch
 * timestamp to prevent stalled locks and enforce bounded eviction.
 *
 * @author NatswarChuan
 * @version 0.0.3
 * @since 2026-11-15
 */
@Getter
@Builder
@AllArgsConstructor
public final class DistributedLockLeaseDto {

  private final ReentrantLock mutex;
  private final AtomicLong leaseExpiryEpochMs;

  /**
   * Creates a new fair lock lease initialized with zero expiry timestamp.
   *
   * @return initialized {@link DistributedLockLeaseDto}
   */
  public static DistributedLockLeaseDto createInitial() {
    return DistributedLockLeaseDto.builder()
        .mutex(new ReentrantLock(true))
        .leaseExpiryEpochMs(new AtomicLong(CommonConstant.ZERO_LONG))
        .build();
  }
}
