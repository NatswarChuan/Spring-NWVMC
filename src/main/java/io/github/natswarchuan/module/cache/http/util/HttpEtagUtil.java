package io.github.natswarchuan.module.cache.http.util;

import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.module.cache.http.annotation.HttpCacheable;
import io.github.natswarchuan.module.cache.http.constant.HttpCacheConstant;
import java.util.Locale;
import java.util.Objects;

/**
 * Pure stateless RFC 7232 HTTP conditional cache header and ETag normalization utility.
 *
 * @author NatswarChuan
 * @version 0.1.2
 * @since 2026-12-08
 */
public final class HttpEtagUtil {

  private HttpEtagUtil() {
    throw new UnsupportedOperationException(CommonConstant.MSG_UTILITY_CLASS);
  }

  /**
   * Formats the HTTP {@code Cache-Control} directive string for {@link HttpCacheable}.
   *
   * @param cacheable annotation configuration
   * @return directive header value
   */
  public static String buildCacheControlDirective(final HttpCacheable cacheable) {
    final StringBuilder builder = new StringBuilder();
    if (cacheable.isPrivate()) {
      builder.append(HttpCacheConstant.DIRECTIVE_PRIVATE);
    } else {
      builder.append(HttpCacheConstant.DIRECTIVE_PUBLIC);
    }
    builder.append(cacheable.maxAgeSeconds());
    if (cacheable.mustRevalidate()) {
      builder.append(HttpCacheConstant.DIRECTIVE_MUST_REVALIDATE);
    }
    return builder.toString();
  }

  /**
   * Evaluates comma-separated {@code If-None-Match} candidate tags, {@code *}, and weak/strong
   * quoted ETags against {@code computedETag}.
   *
   * @param incomingHeader raw {@code If-None-Match} request header
   * @param computedETag server computed ETag string
   * @return {@code true} if client cache matches current representation (HTTP 304)
   */
  public static boolean isIfNoneMatchMatching(
      final String incomingHeader, final String computedETag) {
    if (Objects.isNull(incomingHeader)) {
      return false;
    }
    if (Objects.isNull(computedETag)) {
      return false;
    }
    final String cleanComputed = stripWeakPrefix(computedETag.trim());
    final String[] candidateTags = incomingHeader.split(CommonConstant.COMMA_SEPARATOR);
    for (final String rawCandidate : candidateTags) {
      if (matchesSingleCandidateTag(rawCandidate, computedETag, cleanComputed)) {
        return true;
      }
    }
    return false;
  }

  /** Evaluates one trimmed {@code If-None-Match} entry against computed strong/weak ETag. */
  public static boolean matchesSingleCandidateTag(
      final String rawCandidate, final String computedETag, final String cleanComputed) {
    if (Objects.isNull(rawCandidate)) {
      return false;
    }
    final String trimmedCandidate = rawCandidate.trim();
    if (trimmedCandidate.isEmpty()) {
      return false;
    }
    if (Objects.equals(trimmedCandidate, CommonConstant.STR_SYMBOL_15)) {
      return true;
    }
    if (Objects.equals(trimmedCandidate, computedETag)) {
      return true;
    }
    return Objects.equals(stripWeakPrefix(trimmedCandidate), cleanComputed);
  }

  /**
   * Strips optional case-insensitive weak ETag prefix ({@code W/"..."}) and surrounding quotes.
   *
   * @param rawTag raw ETag header token
   * @return normalized inner hash token
   */
  public static String stripWeakPrefix(final String rawTag) {
    if (Objects.isNull(rawTag)) {
      return CommonConstant.EMPTY_STRING;
    }
    String tag = rawTag.trim();
    if (tag.toLowerCase(Locale.ROOT).startsWith(HttpCacheConstant.PREFIX_WEAK_ETAG.toLowerCase(Locale.ROOT))) {
      tag = tag.substring(HttpCacheConstant.PREFIX_WEAK_ETAG.length());
    }
    if (tag.startsWith(HttpCacheConstant.SUFFIX_ETAG)) {
      tag = tag.substring(CommonConstant.ONE);
    }
    if (tag.endsWith(HttpCacheConstant.SUFFIX_ETAG)) {
      tag = tag.substring(CommonConstant.ZERO, tag.length() - CommonConstant.ONE);
    }
    return tag;
  }
}
