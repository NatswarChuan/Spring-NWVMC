package io.github.natswarchuan.module.webhook.util;

import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.module.webhook.constant.WebhookConstant;
import java.net.InetAddress;
import java.net.UnknownHostException;

/**
 * Pure stateless IP-range classifier detecting loopback, RFC 1918, link-local, multicast, IPv6
 * Unique Local, IPv4-mapped IPv6, and RFC 6598 CGNAT addresses for SSRF protection.
 *
 * @author NatswarChuan
 * @version 0.1.4
 * @since 2026-12-21
 */
public final class WebhookIpRangeUtil {

  private WebhookIpRangeUtil() {
    throw new UnsupportedOperationException(CommonConstant.MSG_UTILITY_CLASS);
  }

  /** Checks whether resolved IP targets internal, loopback, link-local, multicast, or ULA ranges. */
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

  /** Unwraps IPv4-mapped IPv6 addresses ({@code ::ffff:0:0/96}) and validates embedded IPv4 bytes. */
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

  /** Checks whether loopback IP targets are blocked under current SSRF policy. */
  public static boolean isDisallowedLoopbackAddress(
      final InetAddress address, final boolean allowLoopback) {
    if (allowLoopback) {
      return false;
    }
    return address.isLoopbackAddress();
  }

  /** Detects IPv6 Unique Local Addresses ({@code fc00::/7}). */
  public static boolean isIpv6UniqueLocalAddress(final InetAddress address) {
    final byte[] raw = address.getAddress();
    if (raw.length != WebhookConstant.IPV6_BYTE_LENGTH) {
      return false;
    }
    final int firstByte = raw[CommonConstant.ZERO] & WebhookConstant.BYTE_UNSIGNED_MASK;
    return (firstByte & WebhookConstant.IPV6_ULA_MASK) == WebhookConstant.IPV6_ULA_PREFIX;
  }

  /** Detects IPv4 RFC 6598 Carrier-Grade NAT addresses ({@code 100.64.0.0/10}). */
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
}
