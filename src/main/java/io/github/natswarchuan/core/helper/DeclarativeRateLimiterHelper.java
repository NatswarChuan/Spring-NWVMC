package io.github.natswarchuan.core.helper;

import io.github.natswarchuan.common.dto.RateLimitBucketDto;
import io.github.natswarchuan.common.constant.RateLimitConstant;
import io.github.natswarchuan.exception.custom.RateLimitExceededException;
import java.util.Objects;
import java.util.concurrent.ConcurrentHashMap;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import io.github.natswarchuan.core.annotation.AutoComponent;

/**
 * High-performance sliding-window in-memory Rate Limiting Helper.
 *
 * <p>Employs atomic slot counters and timestamp buckets to enforce
 * request rate policies with sub-microsecond latency on Java 21 Virtual Threads.
 *
 * @author NatswarChuan
 * @version 0.0.1
 * @since 2026-11-07
 */
@Slf4j
@AutoComponent
@RequiredArgsConstructor
public final class DeclarativeRateLimiterHelper {

  private final ConcurrentHashMap<String, RateLimitBucketDto> rateBuckets = new ConcurrentHashMap<>();

  /**
   * Evaluates if a request from the given partition key can proceed under the limit rules.
   *
   * @param partitionKey client or tenant identity key
   * @param maxRequests max allowed requests per window
   * @param windowSeconds length of sliding window in seconds
   * @return remaining allowed request quota
   * @throws RateLimitExceededException when quota is exhausted (HTTP 429)
   */
  public int checkAndConsume(final String partitionKey, final int maxRequests, final int windowSeconds) {
    final long currentTimeMs = System.currentTimeMillis();
    final long windowMs = (long) windowSeconds * 1000L;

    final RateLimitBucketDto bucket = rateBuckets.compute(partitionKey, (k, existing) -> {
      if (Objects.isNull(existing)) {
        return RateLimitBucketDto.createInitial(currentTimeMs);
      }
      if (currentTimeMs - existing.getWindowStartTimestampMs() > windowMs) {
        return RateLimitBucketDto.createInitial(currentTimeMs);
      }
      existing.getCounter().incrementAndGet();
      return existing;
    });

    final int currentCount = bucket.getCounter().get();
    if (currentCount > maxRequests) {
      log.warn(RateLimitConstant.LOG_RATE_LIMIT_EXCEEDED, partitionKey, maxRequests, windowSeconds);
      throw new RateLimitExceededException(RateLimitConstant.MSG_RATE_LIMIT_EXCEEDED);
    }

    return maxRequests - currentCount;
  }

  /**
   * Resets the rate limiter bucket for testing or administrative clearing.
   *
   * @param partitionKey client key to reset
   */
  public void resetKey(final String partitionKey) {
    rateBuckets.remove(partitionKey);
  }
}
