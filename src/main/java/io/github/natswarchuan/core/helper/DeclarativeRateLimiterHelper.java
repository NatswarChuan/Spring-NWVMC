package io.github.natswarchuan.core.helper;

import com.github.benmanes.caffeine.cache.Cache;
import com.github.benmanes.caffeine.cache.Caffeine;
import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.common.constant.RateLimitConstant;
import io.github.natswarchuan.common.dto.RateLimitBucketDto;
import io.github.natswarchuan.core.annotation.AutoComponent;
import io.github.natswarchuan.core.dto.EntityRuleCheckContextDto;
import io.github.natswarchuan.core.provider.RateLimiterProvider;
import io.github.natswarchuan.exception.RateLimitExceededException;
import java.util.Objects;
import java.util.concurrent.TimeUnit;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

/**
 * High-performance bounded sliding-window in-memory Rate Limiting Helper backed by Caffeine.
 *
 * <p>Employs atomic slot counters and timestamp buckets to enforce request rate policies with
 * sub-microsecond latency on Java 21 Virtual Threads without unbounded heap growth.
 *
 * @author NatswarChuan
 * @version 0.0.3
 * @since 2026-11-07
 */
@Slf4j
@AutoComponent
@RequiredArgsConstructor
public final class DeclarativeRateLimiterHelper implements RateLimiterProvider {

  private final Cache<String, RateLimitBucketDto> rateBuckets =
      Caffeine.newBuilder()
          .maximumSize(RateLimitConstant.MAX_BUCKET_CACHE_ENTRIES)
          .expireAfterAccess(RateLimitConstant.BUCKET_CACHE_EXPIRE_MINUTES, TimeUnit.MINUTES)
          .build();

  /** {@inheritDoc} */
  @Override
  public int checkAndConsume(
      final String partitionKey, final int maxRequests, final int windowSeconds) {
    final long currentNano = System.nanoTime();
    final long windowNanos = (long) windowSeconds * RateLimitConstant.NANOS_PER_SECOND;
    final int[] observedCount = new int[CommonConstant.ONE];

    rateBuckets
        .asMap()
        .compute(
            partitionKey,
            (key, existing) ->
                computeAndCaptureNextBucket(
                    EntityRuleCheckContextDto.builder()
                        .existingBucket(existing)
                        .currentNano(currentNano)
                        .windowNanos(windowNanos)
                        .observedCount(observedCount)
                        .build()));

    final int currentCount = observedCount[CommonConstant.ZERO];
    if (currentCount > maxRequests) {
      log.warn(RateLimitConstant.LOG_RATE_LIMIT_EXCEEDED, partitionKey, maxRequests, windowSeconds);
      throw new RateLimitExceededException(RateLimitConstant.MSG_RATE_LIMIT_EXCEEDED);
    }
    return maxRequests - currentCount;
  }

  /**
   * Atomically computes the next bucket state and records the exact incremented count inside the
   * map lock so concurrent requests never observe stale or post-reset counts.
   *
   * @param ctx bucket update descriptor carrying existing bucket, timestamps, and count holder
   * @return updated bucket descriptor
   */
  public RateLimitBucketDto computeAndCaptureNextBucket(final EntityRuleCheckContextDto ctx) {
    final RateLimitBucketDto updated =
        computeNextBucket(ctx.getExistingBucket(), ctx.getCurrentNano(), ctx.getWindowNanos());
    ctx.getObservedCount()[CommonConstant.ZERO] = updated.getCounter().get();
    return updated;
  }

  /**
   * Advances or resets a sliding-window bucket counter based on window elapsed time.
   *
   * @param existing current bucket or {@code null}
   * @param currentTimeMs current epoch timestamp in milliseconds
   * @param windowMs window length in milliseconds
   * @return updated bucket descriptor
   */
  public RateLimitBucketDto computeNextBucket(
      final RateLimitBucketDto existing, final long currentTimeMs, final long windowMs) {
    if (Objects.isNull(existing)) {
      return RateLimitBucketDto.createInitial(currentTimeMs);
    }
    if ((currentTimeMs - existing.getWindowStartTimestampMs()) > windowMs) {
      return RateLimitBucketDto.createInitial(currentTimeMs);
    }
    existing.getCounter().incrementAndGet();
    return existing;
  }

  /** {@inheritDoc} */
  @Override
  public void resetKey(final String partitionKey) {
    rateBuckets.invalidate(partitionKey);
  }
}
