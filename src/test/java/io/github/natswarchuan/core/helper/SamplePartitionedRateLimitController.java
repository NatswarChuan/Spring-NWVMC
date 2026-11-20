package io.github.natswarchuan.core.helper;

import io.github.natswarchuan.core.annotation.RateLimit;

/**
 * Top-level sample controller interface exercising IP, tenant, SpEL, HTTP fallback, and static
 * partition keys on {@link RateLimit}.
 *
 * @author NatswarChuan
 * @version 0.0.3
 * @since 2026-11-15
 */
public interface SamplePartitionedRateLimitController {

  @RateLimit(requests = 5, windowSeconds = 60, partitionKey = "IP")
  String ipLimited();

  @RateLimit(requests = 5, windowSeconds = 60, partitionKey = "clientIp")
  String clientIpLimited();

  @RateLimit(requests = 5, windowSeconds = 60, partitionKey = "tenant")
  String tenantLimited();

  @RateLimit(requests = 5, windowSeconds = 60, partitionKey = "#tenantCode")
  String spelLimited(String tenantCode);

  @RateLimit(requests = 5, windowSeconds = 60, partitionKey = "partner-global-bucket")
  String staticKeyLimited();
}
