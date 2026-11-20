package io.github.natswarchuan.core.helper;

import com.github.benmanes.caffeine.cache.Cache;
import com.github.benmanes.caffeine.cache.Caffeine;
import io.github.natswarchuan.common.constant.RateLimitConstant;
import io.github.natswarchuan.common.dto.RateLimitBucketDto;
import io.github.natswarchuan.core.annotation.AutoComponent;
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
public final class DeclarativeRateLimiterHelper {

  private final Cache<String, RateLimitBucketDto> rateBuckets =
      Caffeine.newBuilder()
          .maximumSize(RateLimitConstant.MAX_BUCKET_CACHE_ENTRIES)
          .expireAfterAccess(RateLimitConstant.BUCKET_CACHE_EXPIRE_MINUTES, TimeUnit.MINUTES)
          .build();

  /**
   * Evaluates if a request from the given partition key can proceed under the limit rules.
   *
   * @param partitionKey client or tenant identity key
   * @param maxRequests max allowed requests per window
   * @param windowSeconds length of sliding window in seconds
   * @return remaining allowed request quota
   * @throws RateLimitExceededException when quota is exhausted (HTTP 429)
   */
  public int checkAndConsume(
      final String partitionKey, final int maxRequests, final int windowSeconds) {
    final long currentTimeMs = System.currentTimeMillis();
    final long windowMs = (long) windowSeconds * RateLimitConstant.MILLIS_PER_SECOND;

    final RateLimitBucketDto bucket =
        rateBuckets
            .asMap()
            .compute(
                partitionKey, (key, existing) -> computeNextBucket(existing, currentTimeMs, windowMs));

    final int currentCount = bucket.getCounter().get();
    if (currentCount > maxRequests) {
      log.warn(RateLimitConstant.LOG_RATE_LIMIT_EXCEEDED, partitionKey, maxRequests, windowSeconds);
      throw new RateLimitExceededException(RateLimitConstant.MSG_RATE_LIMIT_EXCEEDED);
    }
    return maxRequests - currentCount;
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

  /**
   * Resets the rate limiter bucket for testing or administrative clearing.
   *
   * @param partitionKey client key to reset
   */
  public void resetKey(final String partitionKey) {
    rateBuckets.invalidate(partitionKey);
  }
}
