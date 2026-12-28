package io.github.natswarchuan.common.util;

import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.common.constant.SecurityConstant;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.List;
import java.util.Objects;

/**
 * Stateless utility normalizing HTTP request URIs and evaluating rate-limit path policies.
 *
 * <p>Collapses duplicate slashes, strips RFC 3986 path parameters ({@code ;v=1}), decodes percent
 * encodings once, and resolves {@code ..} segments to defeat prefix-matching bypasses.
 *
 * @author NatswarChuan
 * @version 0.1.5
 * @since 2026-12-22
 */
public final class RateLimitPathNormalizerUtil {

  private RateLimitPathNormalizerUtil() {
    throw new UnsupportedOperationException(CommonConstant.MSG_UTILITY_CLASS);
  }

  /**
   * Produces a canonical normalized URI path suitable for security prefix matching.
   *
   * @param rawUri inbound HTTP request URI (nullable)
   * @return canonical path beginning with {@code /}, or empty string when null
   */
  public static String normalizeUriPath(final String rawUri) {
    if (Objects.isNull(rawUri)) {
      return CommonConstant.EMPTY_STRING;
    }
    final String decoded = decodeOnceSafely(rawUri);
    final String stripped = stripPathParameters(decoded);
    final String collapsed = collapseSlashes(stripped);
    return collapseDotSegments(collapsed);
  }

  /** Decodes percent-encoded octets safely without throwing on malformed input sequences. */
  public static String decodeOnceSafely(final String rawUri) {
    try {
      return URLDecoder.decode(rawUri, StandardCharsets.UTF_8);
    } catch (final Exception ex) {
      return rawUri;
    }
  }

  /** Strips RFC 3986 matrix/path parameters (such as {@code ;jsessionid=...}) per segment. */
  public static String stripPathParameters(final String uri) {
    final StringBuilder sb = new StringBuilder(uri.length());
    boolean skipping = false;
    for (int i = CommonConstant.ZERO; i < uri.length(); i++) {
      final char ch = uri.charAt(i);
      if (ch == SecurityConstant.PATH_PARAM_DELIMITER) {
        skipping = true;
        continue;
      }
      if (ch == CommonConstant.SLASH_CHAR) {
        skipping = false;
        sb.append(ch);
        continue;
      }
      appendIfNotSkipping(sb, ch, skipping);
    }
    return sb.toString();
  }

  /** Appends {@code ch} only when outside a semicolon path-parameter segment. */
  public static void appendIfNotSkipping(
      final StringBuilder sb, final char ch, final boolean skipping) {
    if (!skipping) {
      sb.append(ch);
    }
  }

  /** Collapses consecutive slashes into a single {@code /}. */
  public static String collapseSlashes(final String uri) {
    final StringBuilder sb = new StringBuilder(uri.length());
    boolean prevSlash = false;
    for (int i = CommonConstant.ZERO; i < uri.length(); i++) {
      final char ch = uri.charAt(i);
      prevSlash = appendSlashCollapsed(sb, ch, prevSlash);
    }
    return sb.toString();
  }

  /** Appends a character while collapsing duplicate adjacent slashes. */
  public static boolean appendSlashCollapsed(
      final StringBuilder sb, final char ch, final boolean prevSlash) {
    if (ch != CommonConstant.SLASH_CHAR) {
      sb.append(ch);
      return false;
    }
    if (!prevSlash) {
      sb.append(ch);
    }
    return true;
  }

  /** Resolves {@code .} and {@code ..} segments strictly within root boundaries. */
  public static String collapseDotSegments(final String uri) {
    final String[] parts = uri.split(CommonConstant.SLASH_SEPARATOR);
    final Deque<String> stack = new ArrayDeque<>();
    for (final String part : parts) {
      applyPathSegment(stack, part);
    }
    return CommonConstant.SLASH_SEPARATOR
        + String.join(CommonConstant.SLASH_SEPARATOR, stack);
  }

  /** Pushes or pops a single path segment onto the normalized segment stack. */
  public static void applyPathSegment(final Deque<String> stack, final String part) {
    if (part.isEmpty()) {
      return;
    }
    if (Objects.equals(part, CommonConstant.DOT_STR)) {
      return;
    }
    if (!Objects.equals(part, CommonConstant.DOUBLE_DOT_STR)) {
      stack.addLast(part);
      return;
    }
    if (!stack.isEmpty()) {
      stack.removeLast();
    }
  }

  /** Returns {@code true} when {@code normalizedPath} matches any configured prefix or pattern. */
  public static boolean matchesAnyPrefix(
      final String normalizedPath, final List<String> prefixes) {
    if (Objects.isNull(prefixes)) {
      return false;
    }
    for (final String rawPattern : prefixes) {
      if (matchesSinglePattern(normalizedPath, rawPattern)) {
        return true;
      }
    }
    return false;
  }

  /** Matches a canonical path against a single exact path, prefix, or {@code /**} pattern. */
  public static boolean matchesSinglePattern(
      final String normalizedPath, final String rawPattern) {
    if (Objects.isNull(rawPattern)) {
      return false;
    }
    String pattern = rawPattern.trim();
    if (pattern.isEmpty()) {
      return false;
    }
    if (pattern.endsWith(SecurityConstant.ANT_WILDCARD_DOUBLE_STAR)) {
      pattern =
          pattern.substring(
              CommonConstant.ZERO,
              pattern.length() - SecurityConstant.ANT_WILDCARD_DOUBLE_STAR.length());
    }
    if (Objects.equals(normalizedPath, pattern)) {
      return true;
    }
    return normalizedPath.startsWith(pattern + CommonConstant.SLASH_SEPARATOR);
  }
}
