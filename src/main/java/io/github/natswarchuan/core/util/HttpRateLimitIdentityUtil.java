package io.github.natswarchuan.core.util;

import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.common.constant.HttpHeaderConstant;
import io.github.natswarchuan.common.constant.RateLimitConstant;
import io.github.natswarchuan.common.context.DynamicHttpRequest;
import io.github.natswarchuan.common.dto.RateLimitCounterDto;
import java.util.Objects;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Pure stateless helper resolving client IP / principal / API-key rate-limit partition keys and
 * performing atomic per-window counter updates for {@code RateLimitingFilter}.
 *
 * @author NatswarChuan
 * @version 0.1.2
 * @since 2026-12-08
 */
public final class HttpRateLimitIdentityUtil {

  private HttpRateLimitIdentityUtil() {
    throw new UnsupportedOperationException(CommonConstant.MSG_UTILITY_CLASS);
  }

  /**
   * Resolves partition key preferring authenticated principal, then API key header, then client IP.
   *
   * @param request framework HTTP request
   * @param trustForwardedHeaders whether {@code X-Forwarded-For} may override remote IP
   * @return prefixed partition key string
   */
  public static String resolvePartitionKey(
      final DynamicHttpRequest request, final boolean trustForwardedHeaders) {
    final String principal = RateLimitPartitionUtil.resolveAuthenticatedPrincipalOrNull();
    if (Objects.nonNull(principal)) {
      return RateLimitConstant.PARTITION_USER_PREFIX + principal;
    }
    if (Objects.nonNull(request)) {
      final String apiKey = request.getHeader(RateLimitConstant.HEADER_API_KEY);
      if (Objects.nonNull(apiKey)) {
        final String trimmedKey = apiKey.trim();
        if (!trimmedKey.isEmpty()) {
          return RateLimitConstant.PARTITION_API_KEY_PREFIX + trimmedKey;
        }
      }
    }
    return extractClientIp(request, trustForwardedHeaders);
  }

  /**
   * Extracts client IP safely, trusting {@code X-Forwarded-For} only when enabled by config.
   *
   * @param request framework HTTP request
   * @param trustForwardedHeaders proxy trust toggle
   * @return non-null client IP or {@link RateLimitConstant#UNKNOWN_REMOTE_ADDRESS}
   */
  public static String extractClientIp(
      final DynamicHttpRequest request, final boolean trustForwardedHeaders) {
    final String safeRemote = resolveSafeRemoteAddress(request);
    if (!trustForwardedHeaders) {
      return safeRemote;
    }
    if (Objects.isNull(request)) {
      return safeRemote;
    }
    final String forwarded = request.getHeader(HttpHeaderConstant.HEADER_FORWARDED_FOR);
    if (Objects.isNull(forwarded)) {
      return safeRemote;
    }
    final String trimmed = forwarded.trim();
    if (trimmed.isEmpty()) {
      return safeRemote;
    }
    final int commaIdx = trimmed.indexOf(CommonConstant.COMMA_SEPARATOR);
    if (commaIdx > CommonConstant.ZERO) {
      return trimmed.substring(CommonConstant.ZERO, commaIdx).trim();
    }
    return trimmed;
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
