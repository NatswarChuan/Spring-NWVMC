package io.github.natswarchuan.core.util;

import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.common.constant.RateLimitConstant;
import java.util.Objects;

/**
 * Pure Java zero-DNS validator checking whether candidate strings represent literal IPv4 or IPv6
 * addresses without invoking {@code InetAddress.getByName} network resolution.
 *
 * @author NatswarChuan
 * @version 0.1.6
 * @since 2026-12-28
 */
public final class LiteralIpAddressUtil {

  private LiteralIpAddressUtil() {
    throw new UnsupportedOperationException(CommonConstant.MSG_UTILITY_CLASS);
  }

  /** Returns {@code true} when {@code raw} is a syntactically valid literal IPv4 or IPv6 address. */
  public static boolean isLiteralIpAddress(final String raw) {
    if (Objects.isNull(raw)) {
      return false;
    }
    final String candidate = stripBracketsAndZone(raw.trim());
    if (candidate.isEmpty()) {
      return false;
    }
    if (candidate.indexOf(RateLimitConstant.IP_COLON_CHAR) >= CommonConstant.ZERO) {
      return isValidIpv6Literal(candidate);
    }
    return isValidIpv4Literal(candidate);
  }

  /** Strips optional surrounding brackets and IPv6 zone suffixes. */
  public static String stripBracketsAndZone(final String trimmed) {
    String working = trimmed;
    if (working.startsWith(RateLimitConstant.IP_LEFT_BRACKET)) {
      if (!working.endsWith(RateLimitConstant.IP_RIGHT_BRACKET)) {
        return CommonConstant.EMPTY_STRING;
      }
      working = working.substring(CommonConstant.ONE, working.length() - CommonConstant.ONE);
    }
    final int zoneIdx = working.indexOf(RateLimitConstant.IP_ZONE_PREFIX_CHAR);
    if (zoneIdx > CommonConstant.ZERO) {
      return working.substring(CommonConstant.ZERO, zoneIdx);
    }
    return working;
  }

  /** Validates dotted-quad IPv4 literal strings strictly without DNS lookup. */
  public static boolean isValidIpv4Literal(final String ip) {
    final String[] parts = ip.split(CommonConstant.DOT_REGEX, RateLimitConstant.INVALID_IPV6_GROUP_COUNT);
    if (parts.length != RateLimitConstant.IPV4_OCTET_COUNT) {
      return false;
    }
    for (final String part : parts) {
      if (!isValidIpv4Octet(part)) {
        return false;
      }
    }
    return true;
  }

  /** Validates a single IPv4 decimal octet (0..255, no empty tokens or signs). */
  public static boolean isValidIpv4Octet(final String octet) {
    if (octet.isEmpty()) {
      return false;
    }
    if (octet.length() > CommonConstant.THREE) {
      return false;
    }
    if (!areAllAsciiDigits(octet)) {
      return false;
    }
    return Integer.parseInt(octet) <= RateLimitConstant.IPV4_MAX_OCTET;
  }

  /** Returns {@code true} when every character in {@code text} is an ASCII digit. */
  public static boolean areAllAsciiDigits(final String text) {
    for (int i = CommonConstant.ZERO; i < text.length(); i++) {
      final char ch = text.charAt(i);
      if (ch < RateLimitConstant.ASCII_DIGIT_ZERO) {
        return false;
      }
      if (ch > RateLimitConstant.ASCII_DIGIT_NINE) {
        return false;
      }
    }
    return true;
  }

  /** Validates IPv6 literal strings (compressed {@code ::} and IPv4-mapped tails) without DNS. */
  public static boolean isValidIpv6Literal(final String ip) {
    final int firstDouble = ip.indexOf(RateLimitConstant.IPV6_DOUBLE_COLON);
    if (firstDouble >= CommonConstant.ZERO) {
      final int secondDouble =
          ip.indexOf(RateLimitConstant.IPV6_DOUBLE_COLON, firstDouble + CommonConstant.TWO);
      if (secondDouble >= CommonConstant.ZERO) {
        return false;
      }
      return isValidCompressedIpv6(ip, firstDouble);
    }
    return isValidIpv6GroupList(
        ip.split(CommonConstant.COLON_SEPARATOR, RateLimitConstant.INVALID_IPV6_GROUP_COUNT), false);
  }

  /** Validates compressed IPv6 segments split around a single {@code ::}. */
  public static boolean isValidCompressedIpv6(final String ip, final int doubleColonIdx) {
    final String left = ip.substring(CommonConstant.ZERO, doubleColonIdx);
    final String right = ip.substring(doubleColonIdx + CommonConstant.TWO);
    final int leftGroups = countAndValidateGroups(left);
    if (leftGroups < CommonConstant.ZERO) {
      return false;
    }
    final int rightGroups = countAndValidateGroups(right);
    if (rightGroups < CommonConstant.ZERO) {
      return false;
    }
    return leftGroups + rightGroups < RateLimitConstant.IPV6_MAX_GROUPS;
  }

  /** Counts validated IPv6 hextets (returning {@code -1} on invalid syntax). */
  public static int countAndValidateGroups(final String segment) {
    if (segment.isEmpty()) {
      return CommonConstant.ZERO;
    }
    final String[] parts =
        segment.split(CommonConstant.COLON_SEPARATOR, RateLimitConstant.INVALID_IPV6_GROUP_COUNT);
    if (!isValidIpv6GroupList(parts, true)) {
      return RateLimitConstant.INVALID_IPV6_GROUP_COUNT;
    }
    return countIpv6EffectiveGroups(parts);
  }

  /** Computes effective group count accounting for trailing IPv4-mapped quads. */
  public static int countIpv6EffectiveGroups(final String[] parts) {
    final String last = parts[parts.length - CommonConstant.ONE];
    if (last.indexOf(RateLimitConstant.IP_DOT_CHAR) >= CommonConstant.ZERO) {
      return parts.length + CommonConstant.ONE;
    }
    return parts.length;
  }

  /** Validates an array of IPv6 hextet groups with optional trailing IPv4 literal. */
  public static boolean isValidIpv6GroupList(final String[] parts, final boolean compressed) {
    if (!compressed) {
      if (countIpv6EffectiveGroups(parts) != RateLimitConstant.IPV6_MAX_GROUPS) {
        return false;
      }
    }
    for (int i = CommonConstant.ZERO; i < parts.length; i++) {
      final boolean isLast = i == parts.length - CommonConstant.ONE;
      if (!isValidIpv6Group(parts[i], isLast)) {
        return false;
      }
    }
    return true;
  }

  /** Validates one IPv6 hextet group or trailing IPv4 quad. */
  public static boolean isValidIpv6Group(final String group, final boolean isLast) {
    if (group.isEmpty()) {
      return false;
    }
    if (isLast) {
      if (group.indexOf(RateLimitConstant.IP_DOT_CHAR) >= CommonConstant.ZERO) {
        return isValidIpv4Literal(group);
      }
    }
    if (group.length() > RateLimitConstant.IPV6_MAX_GROUP_LEN) {
      return false;
    }
    return areAllHexDigits(group);
  }

  /** Returns {@code true} when every character in {@code text} is an ASCII hex digit. */
  public static boolean areAllHexDigits(final String text) {
    for (int i = CommonConstant.ZERO; i < text.length(); i++) {
      if (!isAsciiHexChar(text.charAt(i))) {
        return false;
      }
    }
    return true;
  }

  /** Checks ASCII hex character bounds without nested/compound boolean operators. */
  public static boolean isAsciiHexChar(final char ch) {
    if (ch >= RateLimitConstant.ASCII_DIGIT_ZERO) {
      if (ch <= RateLimitConstant.ASCII_DIGIT_NINE) {
        return true;
      }
    }
    if (ch >= RateLimitConstant.ASCII_HEX_LOWER_A) {
      if (ch <= RateLimitConstant.ASCII_HEX_LOWER_F) {
        return true;
      }
    }
    if (ch >= RateLimitConstant.ASCII_HEX_UPPER_A) {
      return ch <= RateLimitConstant.ASCII_HEX_UPPER_F;
    }
    return false;
  }
}
