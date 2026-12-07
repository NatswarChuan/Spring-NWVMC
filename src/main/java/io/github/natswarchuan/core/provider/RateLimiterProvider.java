package io.github.natswarchuan.core.provider;

/**
 * Service Provider Interface (SPI) abstracting declarative {@code @RateLimit} quota tracking across
 * single-JVM Caffeine buckets and clustered Redis/database backends.
 *
 * @author NatswarChuan
 * @version 0.1.1
 * @since 2026-12-03
 */
public interface RateLimiterProvider {

  /**
   * Evaluates whether a request under {@code partitionKey} may proceed and consumes one quota token.
   *
   * @param partitionKey namespaced client, user, tenant, or endpoint key
   * @param maxRequests maximum permitted requests within the window
   * @param windowSeconds rate-limit window duration in seconds
   * @return remaining quota tokens inside the active window
   */
  int checkAndConsume(String partitionKey, int maxRequests, int windowSeconds);

  /**
   * Clears cached quota counters for a specific partition key.
   *
   * @param partitionKey partition key to invalidate
   */
  void resetKey(String partitionKey);
}
