package io.github.natswarchuan.module.lock.dto;

import io.github.natswarchuan.common.constant.CommonConstant;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicLong;
import java.util.concurrent.locks.ReentrantLock;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;

/**
 * Immutable lease wrapper holding a fair {@link ReentrantLock}, its expiration epoch timestamp,
 * and an atomic reference counter to eliminate eviction race conditions across concurrent Virtual
 * Threads.
 *
 * @author NatswarChuan
 * @version 0.1.1
 * @since 2026-11-15
 */
@Getter
@Builder
@AllArgsConstructor
public final class DistributedLockLeaseDto {

  private final ReentrantLock mutex;
  private final AtomicLong leaseExpiryEpochMs;
  private final AtomicInteger activeReferences;

  /**
   * Creates a new fair lock lease initialized with zero expiry timestamp and zero active users.
   *
   * @return initialized {@link DistributedLockLeaseDto}
   */
  public static DistributedLockLeaseDto createInitial() {
    return DistributedLockLeaseDto.builder()
        .mutex(new ReentrantLock(true))
        .leaseExpiryEpochMs(new AtomicLong(CommonConstant.ZERO_LONG))
        .activeReferences(new AtomicInteger(CommonConstant.ZERO))
        .build();
  }
}
