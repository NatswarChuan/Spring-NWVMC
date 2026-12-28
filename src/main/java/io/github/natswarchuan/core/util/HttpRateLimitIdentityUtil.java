package io.github.natswarchuan.core.util;

import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.common.constant.RateLimitConstant;
import io.github.natswarchuan.common.constant.SecurityConstant;
import io.github.natswarchuan.common.context.DynamicHttpRequest;
import io.github.natswarchuan.common.dto.RateLimitCounterDto;
import java.util.Objects;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Pure stateless helper resolving client IP / principal rate-limit partition keys (delegating
 * forwarded-IP parsing to {@link RateLimitPartitionUtil}) and updating atomic window counters.
 *
 * @author NatswarChuan
 * @version 0.1.6
 * @since 2026-12-08
 */
public final class HttpRateLimitIdentityUtil {

  private HttpRateLimitIdentityUtil() {
    throw new UnsupportedOperationException(CommonConstant.MSG_UTILITY_CLASS);
  }

  /** Resolves partition key preferring authenticated principal, otherwise client IP (1 hop). */
  public static String resolvePartitionKey(
      final DynamicHttpRequest request, final boolean trustForwardedHeaders) {
    return resolvePartitionKey(
        request, trustForwardedHeaders, SecurityConstant.DEFAULT_TRUSTED_PROXY_HOPS);
  }

  /** Resolves partition key preferring authenticated principal, otherwise rightmost-hop IP. */
  public static String resolvePartitionKey(
      final DynamicHttpRequest request,
      final boolean trustForwardedHeaders,
      final int trustedProxyHops) {
    final String principal = RateLimitPartitionUtil.resolveAuthenticatedPrincipalOrNull();
    if (Objects.nonNull(principal)) {
      return RateLimitConstant.PARTITION_USER_PREFIX + principal;
    }
    return extractClientIp(request, trustForwardedHeaders, trustedProxyHops);
  }

  /** Extracts client IP safely using default {@code trustedProxyHops = 1}. */
  public static String extractClientIp(
      final DynamicHttpRequest request, final boolean trustForwardedHeaders) {
    return extractClientIp(
        request, trustForwardedHeaders, SecurityConstant.DEFAULT_TRUSTED_PROXY_HOPS);
  }

  /** Extracts client IP delegating to {@link RateLimitPartitionUtil#resolveClientIp}. */
  public static String extractClientIp(
      final DynamicHttpRequest request,
      final boolean trustForwardedHeaders,
      final int trustedProxyHops) {
    final String safeRemote = resolveSafeRemoteAddress(request);
    if (!trustForwardedHeaders) {
      return safeRemote;
    }
    if (Objects.isNull(request)) {
      return safeRemote;
    }
    final String forwarded = request.getHeader(RateLimitConstant.HEADER_X_FORWARDED_FOR);
    return RateLimitPartitionUtil.extractTrustedForwardedIp(
        forwarded, trustedProxyHops, safeRemote);
  }

  /** Resolves non-null fallback remote IP when servlet remote address is unavailable. */
  public static String resolveSafeRemoteAddress(final DynamicHttpRequest request) {
    if (Objects.isNull(request)) {
      return RateLimitConstant.UNKNOWN_REMOTE_ADDRESS;
    }
    final String remoteAddr = request.getRemoteAddr();
    if (Objects.isNull(remoteAddr)) {
      return RateLimitConstant.UNKNOWN_REMOTE_ADDRESS;
    }
    final String trimmed = remoteAddr.trim();
    if (trimmed.isEmpty()) {
      return RateLimitConstant.UNKNOWN_REMOTE_ADDRESS;
    }
    return trimmed;
  }

  /** Advances or resets window counter atomically and records count in {@code observedCount}. */
  public static RateLimitCounterDto captureCounterUpdate(
      final RateLimitCounterDto existing, final long currentSecond, final int[] observedCount) {
    final RateLimitCounterDto updated = computeUpdatedCounter(existing, currentSecond);
    observedCount[CommonConstant.ZERO] = updated.getCount().get();
    return updated;
  }

  /** Computes next rate-limit counter state for the target epoch second. */
  public static RateLimitCounterDto computeUpdatedCounter(
      final RateLimitCounterDto existing, final long currentSecond) {
    if (Objects.isNull(existing)) {
      return new RateLimitCounterDto(currentSecond, new AtomicInteger(CommonConstant.ONE));
    }
    if (existing.getEpochSecond() != currentSecond) {
      return new RateLimitCounterDto(currentSecond, new AtomicInteger(CommonConstant.ONE));
    }
    existing.getCount().incrementAndGet();
    return existing;
  }
}
