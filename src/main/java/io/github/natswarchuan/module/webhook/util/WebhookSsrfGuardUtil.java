package io.github.natswarchuan.module.webhook.util;

import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.common.constant.StandardHttpStatus;
import io.github.natswarchuan.module.webhook.constant.WebhookConstant;
import io.github.natswarchuan.module.webhook.exception.WebhookDeliveryException;
import java.net.InetAddress;
import java.net.URI;
import java.net.UnknownHostException;
import java.util.Locale;
import java.util.Objects;

/**
 * Pure stateless Server-Side Request Forgery (SSRF) validator blocking non-HTTP/HTTPS schemes,
 * userinfo credentials, loopback, link-local metadata endpoints (e.g. {@code 169.254.169.254}),
 * RFC 1918 private subnets, IPv6 ULA ({@code fc00::/7}), and RFC 6598 CGNAT ranges.
 *
 * @author NatswarChuan
 * @version 0.1.1
 * @since 2026-12-03
 */
public final class WebhookSsrfGuardUtil {

  private WebhookSsrfGuardUtil() {
    throw new UnsupportedOperationException(CommonConstant.MSG_UTILITY_CLASS);
  }

  /**
   * Validates a webhook subscription target URI during registration, rejecting forbidden schemes,
   * localhost, and restricted IP ranges while allowing offline domain registration when DNS is
   * unavailable until dispatch-time resolution.
   *
   * @param endpointUrl candidate callback URI
   * @param allowLoopback whether loopback hosts are permitted (explicit test override only)
   */
  public static void validateRegistrationEndpoint(
      final String endpointUrl, final boolean allowLoopback) {
    validateEndpointInternal(endpointUrl, allowLoopback, true);
  }

  /**
   * Validates an outbound webhook URI strictly at dispatch time with mandatory DNS resolution,
   * eliminating TOCTOU / DNS-rebinding windows before opening TCP connections.
   *
   * @param endpointUrl destination callback URI
   * @param allowLoopback whether loopback hosts are permitted (explicit test override only)
   */
  public static void assertDispatchSafe(
      final String endpointUrl, final boolean allowLoopback) {
    resolveAndValidatePinnedAddress(endpointUrl, allowLoopback);
  }

  /**
   * Resolves DNS once, validates every returned address against SSRF rules, and returns the
   * pinned {@link InetAddress} to eliminate TOCTOU DNS-rebinding windows at socket connect time.
   *
   * @param endpointUrl destination callback URI
   * @param allowLoopback whether loopback hosts are permitted (explicit test override only)
   * @return single validated {@link InetAddress} safe for pinned socket connection
   */
  public static InetAddress resolveAndValidatePinnedAddress(
      final String endpointUrl, final boolean allowLoopback) {
    final URI uri = parseAndValidateSchemeHost(endpointUrl);
    final String host = uri.getHost().trim().toLowerCase(Locale.ROOT);
    assertNotLocalhost(host, endpointUrl, allowLoopback);
    try {
      final InetAddress[] addresses = InetAddress.getAllByName(host);
      if (addresses.length == CommonConstant.ZERO) {
        throw ssrfBlockedException(endpointUrl);
      }
      for (final InetAddress addr : addresses) {
        if (isRestrictedNetworkAddress(addr, allowLoopback)) {
          throw ssrfBlockedException(endpointUrl);
        }
      }
      return addresses[CommonConstant.ZERO];
    } catch (final UnknownHostException ex) {
      throw ssrfBlockedException(endpointUrl);
    }
  }

  /**
   * Executes URI syntax, scheme, host, and resolved IP address checks.
   *
   * @param endpointUrl candidate URL
   * @param allowLoopback whether loopback addresses are allowed
   * @param allowUnresolvableDomain whether offline registration tolerates unresolved hostnames
   */
  public static void validateEndpointInternal(
      final String endpointUrl,
      final boolean allowLoopback,
      final boolean allowUnresolvableDomain) {
    final URI uri = parseAndValidateSchemeHost(endpointUrl);
    final String host = uri.getHost().trim().toLowerCase(Locale.ROOT);
    assertNotLocalhost(host, endpointUrl, allowLoopback);
    try {
      final InetAddress[] addresses = InetAddress.getAllByName(host);
      for (final InetAddress addr : addresses) {
        if (isRestrictedNetworkAddress(addr, allowLoopback)) {
          throw ssrfBlockedException(endpointUrl);
        }
      }
    } catch (final UnknownHostException ex) {
      if (!allowUnresolvableDomain) {
        throw ssrfBlockedException(endpointUrl);
      }
    }
  }

  /**
   * Rejects literal {@code localhost} hostnames unless loopback callbacks are explicitly enabled.
   *
   * @param host normalized hostname
   * @param endpointUrl candidate URL
   * @param allowLoopback whether loopback addresses are permitted
   */
  public static void assertNotLocalhost(
      final String host, final String endpointUrl, final boolean allowLoopback) {
    if (allowLoopback) {
      return;
    }
    if (Objects.equals(host, WebhookConstant.HOST_LOCALHOST)) {
      throw ssrfBlockedException(endpointUrl);
    }
    if (host.endsWith(WebhookConstant.HOST_DOT_LOCALHOST)) {
      throw ssrfBlockedException(endpointUrl);
    }
    if (host.endsWith(WebhookConstant.HOST_DOT_LOCAL)) {
      throw ssrfBlockedException(endpointUrl);
    }
    if (host.endsWith(WebhookConstant.HOST_DOT_INTERNAL)) {
      throw ssrfBlockedException(endpointUrl);
    }
  }

  /**
   * Parses candidate URI and enforces HTTP/HTTPS scheme, non-blank host, and absent userinfo.
   *
   * @param endpointUrl candidate URL
   * @return validated {@link URI}
   */
  public static URI parseAndValidateSchemeHost(final String endpointUrl) {
    if (Objects.isNull(endpointUrl)) {
      throw ssrfBlockedException(CommonConstant.STR_NULL);
    }
    if (endpointUrl.isBlank()) {
      throw ssrfBlockedException(CommonConstant.EMPTY_STRING);
    }
    final URI uri;
    try {
      uri = URI.create(endpointUrl.trim());
    } catch (final IllegalArgumentException ex) {
      throw ssrfBlockedException(endpointUrl);
    }
    if (!isAllowedScheme(uri.getScheme())) {
      throw ssrfBlockedException(endpointUrl);
    }
    if (Objects.isNull(uri.getHost())) {
      throw ssrfBlockedException(endpointUrl);
    }
    if (uri.getHost().isBlank()) {
      throw ssrfBlockedException(endpointUrl);
    }
    if (Objects.nonNull(uri.getUserInfo())) {
      throw ssrfBlockedException(endpointUrl);
    }
    return uri;
  }

  /**
   * Checks whether URI scheme is HTTP or HTTPS.
   *
   * @param scheme candidate scheme
   * @return {@code true} if HTTP or HTTPS
   */
  public static boolean isAllowedScheme(final String scheme) {
    if (Objects.isNull(scheme)) {
      return false;
    }
    final String lower = scheme.toLowerCase(Locale.ROOT);
    if (Objects.equals(lower, WebhookConstant.SCHEME_HTTPS)) {
      return true;
    }
    return Objects.equals(lower, WebhookConstant.SCHEME_HTTP);
  }

  /** Checks whether resolved IP targets internal, loopback, link-local, multicast, or ULA ranges. */
  public static boolean isRestrictedNetworkAddress(
      final InetAddress address, final boolean allowLoopback) {
    return WebhookIpRangeUtil.isRestrictedNetworkAddress(address, allowLoopback);
  }

  /** Unwraps IPv4-mapped IPv6 addresses and checks embedded IPv4 bytes against SSRF ranges. */
  public static boolean isIpv4MappedIpv6Restricted(
      final InetAddress address, final boolean allowLoopback) {
    return WebhookIpRangeUtil.isIpv4MappedIpv6Restricted(address, allowLoopback);
  }

  /** Returns {@code true} when 16-byte address carries the {@code ::ffff:0:0/96} prefix. */
  public static boolean hasMappedIpv6Prefix(final byte[] raw) {
    return WebhookIpRangeUtil.hasMappedIpv6Prefix(raw);
  }

  /** Checks whether loopback IP targets are blocked under current SSRF policy. */
  public static boolean isDisallowedLoopbackAddress(
      final InetAddress address, final boolean allowLoopback) {
    return WebhookIpRangeUtil.isDisallowedLoopbackAddress(address, allowLoopback);
  }

  /** Detects IPv6 Unique Local Addresses ({@code fc00::/7}). */
  public static boolean isIpv6UniqueLocalAddress(final InetAddress address) {
    return WebhookIpRangeUtil.isIpv6UniqueLocalAddress(address);
  }

  /** Detects IPv4 RFC 6598 Carrier-Grade NAT addresses ({@code 100.64.0.0/10}). */
  public static boolean isIpv4CgnatAddress(final InetAddress address) {
    return WebhookIpRangeUtil.isIpv4CgnatAddress(address);
  }

  /**
   * Creates standardized SSRF blocking exception.
   *
   * @param target URL that failed SSRF validation
   * @return configured {@link WebhookDeliveryException}
   */
  public static WebhookDeliveryException ssrfBlockedException(final String target) {
    return new WebhookDeliveryException(
        StandardHttpStatus.BAD_REQUEST,
        WebhookConstant.ERR_INVALID_ENDPOINT_URL,
        WebhookConstant.ERR_SSRF_BLOCKED
            + WebhookConstant.COLON_SPACE_DELIMITER
            + target
            + WebhookConstant.ERR_SSRF_DEV_HINT);
  }
}
