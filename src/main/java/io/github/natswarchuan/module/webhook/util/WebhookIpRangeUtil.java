package io.github.natswarchuan.module.webhook.util;

import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.module.webhook.constant.WebhookConstant;
import java.net.InetAddress;
import java.net.UnknownHostException;

/**
 * Pure stateless IP-range classifier blocking loopback, RFC 1918, unspecified ({@code 0.0.0.0/8}),
 * link-local, multicast, benchmarking ({@code 198.18.0.0/15}), reserved ({@code 240.0.0.0/4}),
 * IETF protocol ({@code 192.0.0.0/24}), TEST-NET ({@code 2001:db8::/32}), NAT64 ({@code
 * 64:ff9b::/96}), 6to4 ({@code 2002::/16}), Teredo ({@code 2001::/32}), IPv6 ULA ({@code fc00::/7}),
 * IPv4-mapped IPv6, and RFC 6598 CGNAT addresses for SSRF protection.
 *
 * @author NatswarChuan
 * @version 0.1.5
 * @since 2026-12-21
 */
public final class WebhookIpRangeUtil {

  private WebhookIpRangeUtil() {
    throw new UnsupportedOperationException(CommonConstant.MSG_UTILITY_CLASS);
  }

  /** Checks whether resolved IP targets internal, loopback, reserved, or transition ranges. */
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
    if (isIpv4SpecialPurposeRange(address)) {
      return true;
    }
    if (isIpv6SpecialPurposeRange(address, allowLoopback)) {
      return true;
    }
    return isIpv4MappedIpv6Restricted(address, allowLoopback);
  }

  /** Detects restricted IPv4 CIDR blocks beyond standard JDK predicates. */
  public static boolean isIpv4SpecialPurposeRange(final InetAddress address) {
    final byte[] raw = address.getAddress();
    if (raw.length != WebhookConstant.IPV4_BYTE_LENGTH) {
      return false;
    }
    final int o0 = raw[CommonConstant.ZERO] & WebhookConstant.BYTE_UNSIGNED_MASK;
    final int o1 = raw[CommonConstant.ONE] & WebhookConstant.BYTE_UNSIGNED_MASK;
    final int o2 = raw[CommonConstant.TWO] & WebhookConstant.BYTE_UNSIGNED_MASK;
    if (o0 == CommonConstant.ZERO) {
      return true;
    }
    if (o0 >= WebhookConstant.IPV4_RESERVED_FIRST_OCTET) {
      return true;
    }
    if (isIpv4CgnatOctets(o0, o1)) {
      return true;
    }
    if (isIpv4BenchmarkOctets(o0, o1)) {
      return true;
    }
    return isIpv4IetfProtocolOctets(o0, o1, o2);
  }

  /** Checks RFC 6598 CGNAT ({@code 100.64.0.0/10}). */
  public static boolean isIpv4CgnatOctets(final int o0, final int o1) {
    if (o0 != WebhookConstant.CGNAT_FIRST_OCTET) {
      return false;
    }
    return (o1 & WebhookConstant.CGNAT_SECOND_MASK) == WebhookConstant.CGNAT_SECOND_PREFIX;
  }

  /** Checks RFC 2544 benchmarking ({@code 198.18.0.0/15}). */
  public static boolean isIpv4BenchmarkOctets(final int o0, final int o1) {
    if (o0 != WebhookConstant.IPV4_BENCHMARK_FIRST_OCTET) {
      return false;
    }
    return (o1 & WebhookConstant.IPV4_BENCHMARK_SECOND_MASK)
        == WebhookConstant.IPV4_BENCHMARK_SECOND_PREFIX;
  }

  /** Checks RFC 6890 IETF protocol assignments ({@code 192.0.0.0/24}). */
  public static boolean isIpv4IetfProtocolOctets(final int o0, final int o1, final int o2) {
    if (o0 != WebhookConstant.IPV4_IETF_FIRST_OCTET) {
      return false;
    }
    if (o1 != CommonConstant.ZERO) {
      return false;
    }
    return o2 == CommonConstant.ZERO;
  }

  /** Detects restricted IPv6 ranges: ULA, NAT64, local-use NAT64, ::/96, 6to4, Teredo, DOC. */
  public static boolean isIpv6SpecialPurposeRange(final InetAddress address) {
    return isIpv6SpecialPurposeRange(address, false);
  }

  /** Detects restricted IPv6 ranges honoring loopback allowance on deprecated {@code ::/96}. */
  public static boolean isIpv6SpecialPurposeRange(
      final InetAddress address, final boolean allowLoopback) {
    if (isIpv6UniqueLocalAddress(address)) {
      return true;
    }
    final byte[] raw = address.getAddress();
    if (raw.length != WebhookConstant.IPV6_BYTE_LENGTH) {
      return false;
    }
    if (isIpv6Nat64(raw)) {
      return true;
    }
    if (isIpv6LocalNat64OrDeprecatedCompat(raw, allowLoopback)) {
      return true;
    }
    if (isIpv6TransitionPrefix(raw)) {
      return true;
    }
    return isIpv6Documentation(raw);
  }

  /** Checks RFC 8215 local-use NAT64 ({@code 64:ff9b:1::/48}) and deprecated {@code ::/96}. */
  public static boolean isIpv6LocalNat64OrDeprecatedCompat(
      final byte[] raw, final boolean allowLoopback) {
    if (isIpv6Nat64LocalUse(raw)) {
      return true;
    }
    return isIpv6DeprecatedIpv4Compatible(raw, allowLoopback);
  }

  /** Checks RFC 8215 local-use NAT64 prefix ({@code 64:ff9b:1::/48}). */
  public static boolean isIpv6Nat64LocalUse(final byte[] raw) {
    if (!isIpv6Nat64(raw)) {
      return false;
    }
    if ((raw[WebhookConstant.IPV6_BYTE_FOUR] & WebhookConstant.BYTE_UNSIGNED_MASK) != CommonConstant.ZERO) {
      return false;
    }
    return (raw[WebhookConstant.IPV6_BYTE_FIVE] & WebhookConstant.BYTE_UNSIGNED_MASK)
        == CommonConstant.ONE;
  }

  /** Checks deprecated RFC 4291 IPv4-compatible IPv6 addresses ({@code ::/96}). */
  public static boolean isIpv6DeprecatedIpv4Compatible(
      final byte[] raw, final boolean allowLoopback) {
    for (int i = CommonConstant.ZERO; i < WebhookConstant.IPV6_COMPAT_ZERO_BYTES; i++) {
      if (raw[i] != CommonConstant.ZERO) {
        return false;
      }
    }
    if (allowLoopback) {
      return !isIpv6LoopbackBytes(raw);
    }
    return true;
  }

  /** Returns {@code true} strictly for IPv6 loopback {@code ::1}. */
  public static boolean isIpv6LoopbackBytes(final byte[] raw) {
    for (int i = CommonConstant.ZERO; i < WebhookConstant.IPV6_BYTE_LENGTH - CommonConstant.ONE; i++) {
      if (raw[i] != CommonConstant.ZERO) {
        return false;
      }
    }
    return raw[WebhookConstant.IPV6_BYTE_LENGTH - CommonConstant.ONE] == CommonConstant.ONE;
  }

  /** Checks NAT64 well-known prefix ({@code 64:ff9b::/96}). */
  public static boolean isIpv6Nat64(final byte[] raw) {
    if ((raw[CommonConstant.ZERO] & WebhookConstant.BYTE_UNSIGNED_MASK) != WebhookConstant.IPV6_NAT64_B0) {
      return false;
    }
    if ((raw[CommonConstant.ONE] & WebhookConstant.BYTE_UNSIGNED_MASK) != WebhookConstant.IPV6_NAT64_B1) {
      return false;
    }
    if ((raw[CommonConstant.TWO] & WebhookConstant.BYTE_UNSIGNED_MASK) != WebhookConstant.IPV6_NAT64_B2) {
      return false;
    }
    return (raw[CommonConstant.THREE] & WebhookConstant.BYTE_UNSIGNED_MASK) == WebhookConstant.IPV6_NAT64_B3;
  }

  /** Checks 6to4 ({@code 2002::/16}) and Teredo ({@code 2001:0000::/32}) transition prefixes. */
  public static boolean isIpv6TransitionPrefix(final byte[] raw) {
    if ((raw[CommonConstant.ZERO] & WebhookConstant.BYTE_UNSIGNED_MASK) != WebhookConstant.IPV6_GLOBAL_LEAD_BYTE) {
      return false;
    }
    final int b1 = raw[CommonConstant.ONE] & WebhookConstant.BYTE_UNSIGNED_MASK;
    if (b1 == WebhookConstant.IPV6_6TO4_B1) {
      return true;
    }
    if (b1 != WebhookConstant.IPV6_2001_B1) {
      return false;
    }
    if ((raw[CommonConstant.TWO] & WebhookConstant.BYTE_UNSIGNED_MASK) != CommonConstant.ZERO) {
      return false;
    }
    return (raw[CommonConstant.THREE] & WebhookConstant.BYTE_UNSIGNED_MASK) == CommonConstant.ZERO;
  }

  /** Checks RFC 3849 IPv6 documentation prefix ({@code 2001:db8::/32}). */
  public static boolean isIpv6Documentation(final byte[] raw) {
    if ((raw[CommonConstant.ZERO] & WebhookConstant.BYTE_UNSIGNED_MASK) != WebhookConstant.IPV6_GLOBAL_LEAD_BYTE) {
      return false;
    }
    if ((raw[CommonConstant.ONE] & WebhookConstant.BYTE_UNSIGNED_MASK) != WebhookConstant.IPV6_2001_B1) {
      return false;
    }
    if ((raw[CommonConstant.TWO] & WebhookConstant.BYTE_UNSIGNED_MASK) != WebhookConstant.IPV6_DOC_B2) {
      return false;
    }
    return (raw[CommonConstant.THREE] & WebhookConstant.BYTE_UNSIGNED_MASK) == WebhookConstant.IPV6_DOC_B3;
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
    return isIpv4CgnatOctets(
        raw[CommonConstant.ZERO] & WebhookConstant.BYTE_UNSIGNED_MASK,
        raw[CommonConstant.ONE] & WebhookConstant.BYTE_UNSIGNED_MASK);
  }
}
