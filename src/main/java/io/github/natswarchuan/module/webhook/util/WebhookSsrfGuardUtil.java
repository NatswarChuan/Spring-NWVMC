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
    validateEndpointInternal(endpointUrl, allowLoopback, false);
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

  /**
   * Checks whether resolved IP targets internal, loopback, link-local, multicast, or ULA ranges.
   *
   * @param address resolved host IP address
   * @param allowLoopback whether loopback addresses are permitted
   * @return {@code true} when target address must be rejected
   */
  public static boolean isRestrictedNetworkAddress(
      final InetAddress address, final boolean allowLoopback) {
    if (address.isAnyLocalAddress()) {
      return true;
    }
    if (address.isLinkLocalAddress()) {
      return true;
    }
    if (address.isSiteLocalAddress()) {
      return true;
    }
    if (address.isMulticastAddress()) {
      return true;
    }
    if (isDisallowedLoopbackAddress(address, allowLoopback)) {
      return true;
    }
    if (isIpv6UniqueLocalAddress(address)) {
      return true;
    }
    if (isIpv4MappedIpv6Restricted(address, allowLoopback)) {
      return true;
    }
    return isIpv4CgnatAddress(address);
  }

  /**
   * Unwraps IPv4-mapped IPv6 addresses ({@code ::ffff:0:0/96}) and checks embedded IPv4 bytes
   * against loopback, RFC1918, link-local, multicast, and RFC 6598 CGNAT ranges.
   */
  public static boolean isIpv4MappedIpv6Restricted(
      final InetAddress address, final boolean allowLoopback) {
    final byte[] raw = address.getAddress();
    if (raw.length != WebhookConstant.IPV6_BYTE_LENGTH) {
      return false;
    }
    if (!hasMappedIpv6Prefix(raw)) {
      return false;
    }
    final byte[] ipv4Bytes = new byte[WebhookConstant.IPV4_BYTE_LENGTH];
    System.arraycopy(
        raw,
        WebhookConstant.IPV6_MAPPED_IPV4_OFFSET,
        ipv4Bytes,
        CommonConstant.ZERO,
        WebhookConstant.IPV4_BYTE_LENGTH);
    try {
      final InetAddress embedded = InetAddress.getByAddress(ipv4Bytes);
      return isRestrictedNetworkAddress(embedded, allowLoopback);
    } catch (final UnknownHostException ex) {
      return true;
    }
  }

  /** Returns {@code true} when 16-byte address carries the {@code ::ffff:0:0/96} prefix. */
  public static boolean hasMappedIpv6Prefix(final byte[] raw) {
    for (int i = CommonConstant.ZERO; i < WebhookConstant.IPV6_MAPPED_ZERO_BYTES; i++) {
      if (raw[i] != CommonConstant.ZERO) {
        return false;
      }
    }
    if ((raw[WebhookConstant.IPV6_MAPPED_FF_ONE] & WebhookConstant.BYTE_UNSIGNED_MASK)
        != WebhookConstant.BYTE_UNSIGNED_MASK) {
      return false;
    }
    return (raw[WebhookConstant.IPV6_MAPPED_FF_TWO] & WebhookConstant.BYTE_UNSIGNED_MASK)
        == WebhookConstant.BYTE_UNSIGNED_MASK;
  }

  /**
   * Checks whether loopback IP targets are blocked under current SSRF policy.
   *
   * @param address resolved IP address
   * @param allowLoopback whether loopback addresses are permitted
   * @return {@code true} when target address is loopback and blocked
   */
  public static boolean isDisallowedLoopbackAddress(
      final InetAddress address, final boolean allowLoopback) {
    if (allowLoopback) {
      return false;
    }
    return address.isLoopbackAddress();
  }

  /**
   * Detects IPv6 Unique Local Addresses ({@code fc00::/7}).
   *
   * @param address resolved IP address
   * @return {@code true} when address belongs to {@code fc00::/7}
   */
  public static boolean isIpv6UniqueLocalAddress(final InetAddress address) {
    final byte[] raw = address.getAddress();
    if (raw.length != WebhookConstant.IPV6_BYTE_LENGTH) {
      return false;
    }
    final int firstByte = raw[CommonConstant.ZERO] & WebhookConstant.BYTE_UNSIGNED_MASK;
    return (firstByte & WebhookConstant.IPV6_ULA_MASK) == WebhookConstant.IPV6_ULA_PREFIX;
  }

  /**
   * Detects IPv4 RFC 6598 Carrier-Grade NAT addresses ({@code 100.64.0.0/10}).
   *
   * @param address resolved IP address
   * @return {@code true} when address belongs to {@code 100.64.0.0/10}
   */
  public static boolean isIpv4CgnatAddress(final InetAddress address) {
    final byte[] raw = address.getAddress();
    if (raw.length != WebhookConstant.IPV4_BYTE_LENGTH) {
      return false;
    }
    final int firstOctet = raw[CommonConstant.ZERO] & WebhookConstant.BYTE_UNSIGNED_MASK;
    if (firstOctet != WebhookConstant.CGNAT_FIRST_OCTET) {
      return false;
    }
    final int secondOctet = raw[CommonConstant.ONE] & WebhookConstant.BYTE_UNSIGNED_MASK;
    return (secondOctet & WebhookConstant.CGNAT_SECOND_MASK)
        == WebhookConstant.CGNAT_SECOND_PREFIX;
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
        WebhookConstant.ERR_SSRF_BLOCKED + WebhookConstant.COLON_SPACE_DELIMITER + target);
  }
}
