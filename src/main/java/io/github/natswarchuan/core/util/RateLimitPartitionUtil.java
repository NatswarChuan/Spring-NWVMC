package io.github.natswarchuan.core.util;

import io.github.natswarchuan.common.constant.BridgeConstant;
import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.common.constant.RateLimitConstant;
import io.github.natswarchuan.common.constant.SecurityConstant;
import io.github.natswarchuan.common.context.DynamicHttpRequest;
import io.github.natswarchuan.common.context.DynamicHttpResponse;
import io.github.natswarchuan.config.properties.ControllerToApiProperties;
import io.github.natswarchuan.core.bridge.SecurityRuntimeBridge;
import java.util.Objects;

/**
 * Pure Java utility resolving declarative {@code @RateLimit} partition modes, rightmost-hop
 * zero-DNS {@code X-Forwarded-For} client IPs, and RFC 6585 rate-limit HTTP headers.
 *
 * @author NatswarChuan
 * @version 0.1.6
 * @since 2026-11-24
 */
public final class RateLimitPartitionUtil {

  private RateLimitPartitionUtil() {
    throw new UnsupportedOperationException(CommonConstant.MSG_UTILITY_CLASS);
  }

  /** Checks whether {@code trimmedPolicy} selects client IP partitioning. */
  public static boolean isIpPolicy(final String trimmedPolicy) {
    if (RateLimitConstant.PARTITION_IP.equalsIgnoreCase(trimmedPolicy)) {
      return true;
    }
    return RateLimitConstant.PARTITION_CLIENT_IP.equalsIgnoreCase(trimmedPolicy);
  }

  /** Checks whether {@code trimmedPolicy} selects tenant partitioning. */
  public static boolean isTenantPolicy(final String trimmedPolicy) {
    return RateLimitConstant.PARTITION_TENANT.equalsIgnoreCase(trimmedPolicy);
  }

  /** Checks whether {@code trimmedPolicy} selects authenticated user partitioning. */
  public static boolean isUserPolicy(final String trimmedPolicy) {
    return RateLimitConstant.PARTITION_USER.equalsIgnoreCase(trimmedPolicy);
  }

  /** Checks whether {@code trimmedPolicy} selects explicit global shared partitioning. */
  public static boolean isGlobalPolicy(final String trimmedPolicy) {
    return RateLimitConstant.PARTITION_GLOBAL.equalsIgnoreCase(trimmedPolicy);
  }

  /** Resolves authenticated principal username or {@code null} when caller is anonymous. */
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

  /** Computes epoch-seconds reset timestamp for the active rate-limit window. */
  public static long computeResetEpochSeconds(final int windowSeconds) {
    final long nowSeconds = System.currentTimeMillis() / RateLimitConstant.MILLIS_PER_SECOND;
    return nowSeconds + windowSeconds;
  }

  /** Writes {@code X-RateLimit-Remaining} and {@code X-RateLimit-Reset} headers on allowed calls. */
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

  /** Writes {@code X-RateLimit-Remaining: 0}, {@code Reset}, and RFC 6585 {@code Retry-After}. */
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

  /** Checks whether a string is non-null and contains non-whitespace characters. */
  public static boolean isPresentText(final String value) {
    if (Objects.isNull(value)) {
      return false;
    }
    return !value.isBlank();
  }

  /** Resolves client IP safely ignoring spoofed {@code X-Forwarded-For} headers by default. */
  public static String resolveClientIp(final DynamicHttpRequest request) {
    return resolveClientIp(request, false, SecurityConstant.DEFAULT_TRUSTED_PROXY_HOPS);
  }

  /** Resolves client IP honoring the rightmost trusted proxy hop when enabled. */
  public static String resolveClientIp(
      final DynamicHttpRequest request, final boolean trustForwardedHeaders) {
    return resolveClientIp(
        request, trustForwardedHeaders, SecurityConstant.DEFAULT_TRUSTED_PROXY_HOPS);
  }

  /**
   * Resolves client IP via rightmost-{@code N}-hop zero-DNS literal-IP parsing of {@code
   * X-Forwarded-For}, falling back to {@code remoteAddr} on short or malformed chains.
   */
  public static String resolveClientIp(
      final DynamicHttpRequest request,
      final boolean trustForwardedHeaders,
      final int trustedProxyHops) {
    if (Objects.isNull(request)) {
      return null;
    }
    final String safeRemote = request.getRemoteAddr();
    if (!trustForwardedHeaders) {
      return safeRemote;
    }
    final String forwardedFor = request.getHeader(RateLimitConstant.HEADER_X_FORWARDED_FOR);
    return extractTrustedForwardedIp(forwardedFor, trustedProxyHops, safeRemote);
  }

  /**
   * Selects the rightmost {@code trustedProxyHops} entry strictly validating literal IPv4/IPv6
   * syntax with zero DNS resolution; falls back to {@code fallbackRemote} when absent/short/invalid.
   */
  public static String extractTrustedForwardedIp(
      final String forwardedFor, final int trustedProxyHops, final String fallbackRemote) {
    if (!isPresentText(forwardedFor)) {
      return fallbackRemote;
    }
    if (trustedProxyHops < CommonConstant.ONE) {
      return fallbackRemote;
    }
    final String[] hops =
        forwardedFor.split(RateLimitConstant.DELIMITER_COMMA, RateLimitConstant.INVALID_IPV6_GROUP_COUNT);
    final int targetIdx = hops.length - trustedProxyHops;
    if (targetIdx < CommonConstant.ZERO) {
      return fallbackRemote;
    }
    final String candidate = hops[targetIdx].trim();
    if (!LiteralIpAddressUtil.isLiteralIpAddress(candidate)) {
      return fallbackRemote;
    }
    return candidate;
  }

  /** Reads {@code security.trustForwardedHeaders} safely, defaulting to {@code false}. */
  public static boolean isForwardedHeaderTrusted(final ControllerToApiProperties properties) {
    if (Objects.isNull(properties)) {
      return false;
    }
    if (Objects.isNull(properties.getSecurity())) {
      return false;
    }
    return properties.getSecurity().isTrustForwardedHeaders();
  }

  /** Reads {@code security.trustedProxyHops} safely, defaulting to {@code 1}. */
  public static int resolveTrustedProxyHops(final ControllerToApiProperties properties) {
    if (Objects.isNull(properties)) {
      return SecurityConstant.DEFAULT_TRUSTED_PROXY_HOPS;
    }
    if (Objects.isNull(properties.getSecurity())) {
      return SecurityConstant.DEFAULT_TRUSTED_PROXY_HOPS;
    }
    final int hops = properties.getSecurity().getTrustedProxyHops();
    if (hops < CommonConstant.ONE) {
      return SecurityConstant.DEFAULT_TRUSTED_PROXY_HOPS;
    }
    return hops;
  }

  /** Returns {@code true} when an unauthenticated caller tries to partition on raw {@code X-API-Key}. */
  public static boolean isUntrustedApiKeyHeader(final String lookupKey) {
    if (Objects.isNull(lookupKey)) {
      return false;
    }
    if (!RateLimitConstant.HEADER_API_KEY.equalsIgnoreCase(lookupKey)) {
      return false;
    }
    return !SecurityRuntimeBridge.isAuthenticated();
  }

  /**
   * Extracts the leading IP address from a comma-separated {@code X-Forwarded-For} header.
   *
   * @param forwardedFor raw header value
   * @return trimmed first client IP
   * @deprecated Spoofable by clients behind proxies; use {@link #extractTrustedForwardedIp}.
   */
  @Deprecated(since = "0.1.6", forRemoval = true)
  public static String extractFirstForwardedIp(final String forwardedFor) {
    final int commaIndex = forwardedFor.indexOf(RateLimitConstant.DELIMITER_COMMA);
    if (commaIndex > CommonConstant.ZERO) {
      return forwardedFor.substring(CommonConstant.ZERO, commaIndex).trim();
    }
    return forwardedFor.trim();
  }
}
