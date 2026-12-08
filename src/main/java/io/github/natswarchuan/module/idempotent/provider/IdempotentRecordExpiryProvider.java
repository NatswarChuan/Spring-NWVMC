package io.github.natswarchuan.module.idempotent.provider;

import com.github.benmanes.caffeine.cache.Expiry;
import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.common.constant.LogConstant;
import io.github.natswarchuan.module.idempotent.constant.IdempotentConstant;
import io.github.natswarchuan.module.idempotent.dto.IdempotentRecordDto;
import java.time.Duration;
import java.time.Instant;
import java.util.Objects;
import java.util.concurrent.TimeUnit;
import lombok.extern.slf4j.Slf4j;

/**
 * Per-entry Caffeine expiration provider honoring each {@link IdempotentRecordDto}'s explicit
 * {@code expiresAt} instant so distinct endpoint {@code @Idempotent(ttlSeconds = ...)} values
 * expire at their true configured deadlines instead of inheriting a single fixed global cache TTL.
 *
 * @author NatswarChuan
 * @version 0.1.2
 * @since 2026-12-08
 */
@Slf4j
public final class IdempotentRecordExpiryProvider implements Expiry<String, IdempotentRecordDto> {

  /** {@inheritDoc} */
  @Override
  public long expireAfterCreate(
      final String key, final IdempotentRecordDto value, final long currentTime) {
    log.debug(LogConstant.START_METHOD, IdempotentConstant.OP_EXPIRE_AFTER_CREATE);
    final long remainingNanos = computeRemainingNanos(value);
    log.debug(LogConstant.FINISH_METHOD, IdempotentConstant.OP_EXPIRE_AFTER_CREATE);
    return remainingNanos;
  }

  /** {@inheritDoc} */
  @Override
  public long expireAfterUpdate(
      final String key,
      final IdempotentRecordDto value,
      final long currentTime,
      final long currentDuration) {
    log.debug(LogConstant.START_METHOD, IdempotentConstant.OP_EXPIRE_AFTER_UPDATE);
    final long remainingNanos = computeRemainingNanos(value);
    log.debug(LogConstant.FINISH_METHOD, IdempotentConstant.OP_EXPIRE_AFTER_UPDATE);
    return remainingNanos;
  }

  /** {@inheritDoc} */
  @Override
  public long expireAfterRead(
      final String key,
      final IdempotentRecordDto value,
      final long currentTime,
      final long currentDuration) {
    log.debug(LogConstant.START_METHOD, IdempotentConstant.OP_EXPIRE_AFTER_READ);
    log.debug(LogConstant.FINISH_METHOD, IdempotentConstant.OP_EXPIRE_AFTER_READ);
    return currentDuration;
  }

  /**
   * Computes non-negative remaining lifetime in nanoseconds from {@link
   * IdempotentRecordDto#getExpiresAt()}.
   *
   * @param value cached idempotency record
   * @return remaining TTL in nanoseconds, floored at zero
   */
  public long computeRemainingNanos(final IdempotentRecordDto value) {
    log.debug(LogConstant.START_METHOD, IdempotentConstant.OP_COMPUTE_REMAINING_NANOS);
    try {
      if (Objects.isNull(value)) {
        return CommonConstant.ZERO_LONG;
      }
      if (Objects.isNull(value.getExpiresAt())) {
        return TimeUnit.MINUTES.toNanos(CommonConstant.FIVE);
      }
      final long nanos = Duration.between(Instant.now(), value.getExpiresAt()).toNanos();
      if (nanos < CommonConstant.ZERO_LONG) {
        return CommonConstant.ZERO_LONG;
      }
      return nanos;
    } finally {
      log.debug(LogConstant.FINISH_METHOD, IdempotentConstant.OP_COMPUTE_REMAINING_NANOS);
    }
  }
}
