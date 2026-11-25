package io.github.natswarchuan.core.util;

import io.github.natswarchuan.common.constant.BridgeConstant;
import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.common.constant.RateLimitConstant;
import io.github.natswarchuan.common.context.DynamicHttpRequest;
import io.github.natswarchuan.common.context.DynamicHttpResponse;
import io.github.natswarchuan.core.bridge.SecurityRuntimeBridge;
import java.util.Objects;

/**
 * Pure Java utility resolving declarative {@code @RateLimit} partition modes and writing standard
 * RFC 6585 rate-limit HTTP response headers.
 *
 * @author NatswarChuan
 * @version 0.0.3
 * @since 2026-11-24
 */
public final class RateLimitPartitionUtil {

  private RateLimitPartitionUtil() {
    throw new UnsupportedOperationException(CommonConstant.MSG_UTILITY_CLASS);
  }

  /**
   * Checks whether the configured policy selects client IP partitioning.
   *
   * @param trimmedPolicy trimmed non-blank policy text
   * @return {@code true} for {@code IP} or {@code clientIp} (case-insensitive)
   */
  public static boolean isIpPolicy(final String trimmedPolicy) {
    if (RateLimitConstant.PARTITION_IP.equalsIgnoreCase(trimmedPolicy)) {
      return true;
    }
    return RateLimitConstant.PARTITION_CLIENT_IP.equalsIgnoreCase(trimmedPolicy);
  }

  /**
   * Checks whether the configured policy selects tenant partitioning.
   *
   * @param trimmedPolicy trimmed non-blank policy text
   * @return {@code true} for {@code tenant} or {@code TENANT} (case-insensitive)
   */
  public static boolean isTenantPolicy(final String trimmedPolicy) {
    return RateLimitConstant.PARTITION_TENANT.equalsIgnoreCase(trimmedPolicy);
  }

  /**
   * Checks whether the configured policy selects authenticated user partitioning.
   *
   * @param trimmedPolicy trimmed non-blank policy text
   * @return {@code true} for {@code USER} or {@code user} (case-insensitive)
   */
  public static boolean isUserPolicy(final String trimmedPolicy) {
    return RateLimitConstant.PARTITION_USER.equalsIgnoreCase(trimmedPolicy);
  }

  /**
   * Checks whether the configured policy selects explicit global shared partitioning.
   *
   * @param trimmedPolicy trimmed non-blank policy text
   * @return {@code true} for {@code GLOBAL} or {@code global} (case-insensitive)
   */
  public static boolean isGlobalPolicy(final String trimmedPolicy) {
    return RateLimitConstant.PARTITION_GLOBAL.equalsIgnoreCase(trimmedPolicy);
  }

  /**
   * Resolves the authenticated principal username for {@code USER} partitioning.
   *
   * @return authenticated principal name or {@code null} when caller is anonymous
   */
  public static String resolveAuthenticatedPrincipalOrNull() {
    final String principal = SecurityRuntimeBridge.getCurrentPrincipal();
    if (Objects.isNull(principal)) {
      return null;
    }
    final String trimmed = principal.trim();
    if (trimmed.isEmpty()) {
      return null;
    }
    if (BridgeConstant.ANONYMOUS_PRINCIPAL.equalsIgnoreCase(trimmed)) {
      return null;
    }
    return trimmed;
  }

  /**
   * Computes epoch-seconds reset timestamp for the active rate-limit window.
   *
   * @param windowSeconds window duration in seconds
   * @return epoch seconds when current window resets
   */
  public static long computeResetEpochSeconds(final int windowSeconds) {
    final long nowSeconds = System.currentTimeMillis() / RateLimitConstant.MILLIS_PER_SECOND;
    return nowSeconds + windowSeconds;
  }

  /**
   * Writes {@code X-RateLimit-Remaining} and {@code X-RateLimit-Reset} headers on permitted calls.
   *
   * @param response active dynamic HTTP response (may be {@code null})
   * @param remaining remaining allowed tokens in current window
   * @param windowSeconds configured window duration in seconds
   */
  public static void injectAllowedHeaders(
      final DynamicHttpResponse response, final int remaining, final int windowSeconds) {
    if (Objects.isNull(response)) {
      return;
    }
    response.setHeader(RateLimitConstant.HEADER_RATE_LIMIT_REMAINING, String.valueOf(remaining));
    response.setHeader(
        RateLimitConstant.HEADER_RATE_LIMIT_RESET,
        String.valueOf(computeResetEpochSeconds(windowSeconds)));
  }

  /**
   * Writes {@code X-RateLimit-Remaining: 0}, {@code X-RateLimit-Reset}, and RFC 6585 {@code
   * Retry-After} headers when a request is rejected with HTTP 429.
   *
   * @param response active dynamic HTTP response (may be {@code null})
   * @param windowSeconds configured window duration in seconds
   */
  public static void injectRejectedHeaders(
      final DynamicHttpResponse response, final int windowSeconds) {
    if (Objects.isNull(response)) {
      return;
    }
    response.setHeader(
        RateLimitConstant.HEADER_RATE_LIMIT_REMAINING, RateLimitConstant.ZERO_REMAINING);
    response.setHeader(
        RateLimitConstant.HEADER_RATE_LIMIT_RESET,
        String.valueOf(computeResetEpochSeconds(windowSeconds)));
    response.setHeader(RateLimitConstant.HEADER_RETRY_AFTER, String.valueOf(windowSeconds));
  }

  /**
   * Checks whether a string is non-null and contains non-whitespace characters.
   *
   * @param value candidate string
   * @return {@code true} when non-blank text is present
   */
  public static boolean isPresentText(final String value) {
    if (Objects.isNull(value)) {
      return false;
    }
    return !value.isBlank();
  }

  /**
   * Resolves the client IP partition key from {@code X-Forwarded-For} or remote address.
   *
   * @param request active dynamic HTTP request (may be {@code null})
   * @return resolved client IP or {@code null} when outside HTTP context
   */
  public static String resolveClientIp(final DynamicHttpRequest request) {
    if (Objects.isNull(request)) {
      return null;
    }
    final String forwardedFor = request.getHeader(RateLimitConstant.HEADER_X_FORWARDED_FOR);
    if (Objects.nonNull(forwardedFor)) {
      return extractFirstForwardedIp(forwardedFor);
    }
    return request.getRemoteAddr();
  }

  /**
   * Extracts the leading IP address from a comma-separated {@code X-Forwarded-For} header.
   *
   * @param forwardedFor raw header value
   * @return trimmed first client IP
   */
  public static String extractFirstForwardedIp(final String forwardedFor) {
    final int commaIndex = forwardedFor.indexOf(RateLimitConstant.DELIMITER_COMMA);
    if (commaIndex > CommonConstant.ZERO) {
      return forwardedFor.substring(CommonConstant.ZERO, commaIndex).trim();
    }
    return forwardedFor.trim();
  }
}
