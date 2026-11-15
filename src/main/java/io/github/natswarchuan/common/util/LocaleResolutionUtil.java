package io.github.natswarchuan.common.util;

import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.common.constant.HttpHeaderConstant;
import io.github.natswarchuan.common.constant.I18nConstant;
import io.github.natswarchuan.common.constant.I18nContextConstant;
import io.github.natswarchuan.common.context.DynamicHttpRequest;
import io.github.natswarchuan.core.bridge.ReflectiveServletHttpRequest;
import java.util.List;
import java.util.Locale;
import java.util.Objects;

/**
 * Stateless utility resolving the optimal supported {@link Locale} from HTTP parameters, custom
 * headers, persisted cookies, and standard {@code Accept-Language} ranges without compile-time
 * Spring Web dependencies.
 *
 * @author NatswarChuan
 * @version 0.0.1
 * @since 2026-11-15
 */
public final class LocaleResolutionUtil {

  private LocaleResolutionUtil() {
    throw new UnsupportedOperationException(CommonConstant.MSG_UTILITY_CLASS);
  }

  /**
   * Resolves the active locale from a pure Java {@link DynamicHttpRequest} using default framework
   * supported languages.
   *
   * @param request active HTTP request abstraction
   * @return resolved supported {@link Locale}
   */
  public static Locale resolveDefaultSupportedLocale(final DynamicHttpRequest request) {
    return resolveBestMatchLocale(
        request, I18nContextConstant.DEFAULT_SUPPORTED_LOCALES, I18nConstant.DEFAULT_LOCALE_TAG);
  }

  /**
   * Resolves the best matching {@link Locale} from native servlet request attributes via reflective
   * wrapper.
   *
   * @param nativeRequest jakarta or javax {@code HttpServletRequest}
   * @param supportedTags configured supported BCP-47 language tags
   * @param defaultTag configured fallback default language tag
   * @return resolved supported {@link Locale}
   */
  public static Locale resolveLocaleFromNativeRequest(
      final Object nativeRequest, final List<String> supportedTags, final String defaultTag) {
    if (Objects.isNull(nativeRequest)) {
      return resolveDefaultLocale(defaultTag);
    }
    return resolveBestMatchLocale(
        new ReflectiveServletHttpRequest(nativeRequest), supportedTags, defaultTag);
  }

  /**
   * Resolves the best matching {@link Locale} using strict priority: query param {@code lang} >
   * header {@code X-Language} > cookie {@code NWVMC_LANG} > header {@code Accept-Language} >
   * configured default.
   *
   * @param request active HTTP request abstraction
   * @param supportedTags configured supported BCP-47 language tags
   * @param defaultTag configured fallback default language tag
   * @return resolved supported {@link Locale}
   */
  public static Locale resolveBestMatchLocale(
      final DynamicHttpRequest request, final List<String> supportedTags, final String defaultTag) {
    if (Objects.isNull(request)) {
      return resolveDefaultLocale(defaultTag);
    }
    final Locale paramMatch =
        resolveMatchTag(request.getParameter(I18nContextConstant.PARAM_LANG), supportedTags);
    if (Objects.nonNull(paramMatch)) {
      return paramMatch;
    }
    final Locale customMatch =
        resolveMatchTag(
            request.getHeader(HttpHeaderConstant.HEADER_CUSTOM_LANGUAGE), supportedTags);
    if (Objects.nonNull(customMatch)) {
      return customMatch;
    }
    final Locale cookieMatch =
        resolveMatchTag(
            LocaleCookieUtil.extractCookieValue(request, I18nContextConstant.COOKIE_LANG),
            supportedTags);
    if (Objects.nonNull(cookieMatch)) {
      return cookieMatch;
    }
    final Locale acceptMatch =
        resolveFromAcceptLanguage(
            request.getHeader(HttpHeaderConstant.HEADER_ACCEPT_LANGUAGE), supportedTags);
    if (Objects.nonNull(acceptMatch)) {
      return acceptMatch;
    }
    return resolveDefaultLocale(defaultTag);
  }

  /**
   * Parses and matches weighted HTTP {@code Accept-Language} header entries in declaration order.
   *
   * @param headerValue raw {@code Accept-Language} header string
   * @param supportedTags supported BCP-47 language tags
   * @return first matching {@link Locale} or null
   */
  public static Locale resolveFromAcceptLanguage(
      final String headerValue, final List<String> supportedTags) {
    if (Objects.isNull(headerValue)) {
      return null;
    }
    if (headerValue.isBlank()) {
      return null;
    }
    final int limit = Math.min(headerValue.length(), I18nContextConstant.MAX_ACCEPT_HEADER_LENGTH);
    final String boundedHeader = headerValue.substring(CommonConstant.ZERO, limit);
    int startIdx = CommonConstant.ZERO;
    int scannedRanges = CommonConstant.ZERO;
    while (startIdx < boundedHeader.length()) {
      if (scannedRanges >= I18nContextConstant.MAX_ACCEPT_RANGES) {
        return null;
      }
      final int commaIdx = boundedHeader.indexOf(I18nContextConstant.COMMA_DELIMITER, startIdx);
      final int endIdx = resolveRangeEndIndex(boundedHeader, commaIdx);
      final Locale matched =
          resolveSingleAcceptRange(boundedHeader.substring(startIdx, endIdx), supportedTags);
      if (Objects.nonNull(matched)) {
        return matched;
      }
      startIdx = endIdx + CommonConstant.ONE;
      scannedRanges = scannedRanges + CommonConstant.ONE;
    }
    return null;
  }

  /**
   * Computes segment end index without ternary operators.
   *
   * @param boundedHeader capped Accept-Language header substring
   * @param commaIdx next comma offset or -1
   * @return end index for the current language range slice
   */
  public static int resolveRangeEndIndex(final String boundedHeader, final int commaIdx) {
    if (commaIdx < CommonConstant.ZERO) {
      return boundedHeader.length();
    }
    return commaIdx;
  }

  /**
   * Strips optional quality weights from a single {@code Accept-Language} range and matches it.
   *
   * @param rawRange range token such as {@code vi-VN;q=0.9}
   * @param supportedTags supported language tags
   * @return matched {@link Locale} or null
   */
  public static Locale resolveSingleAcceptRange(
      final String rawRange, final List<String> supportedTags) {
    if (Objects.isNull(rawRange)) {
      return null;
    }
    final String trimmed = rawRange.trim();
    if (trimmed.isEmpty()) {
      return null;
    }
    final int semicolonIdx = trimmed.indexOf(I18nContextConstant.QUALITY_DELIMITER);
    if (semicolonIdx >= CommonConstant.ZERO) {
      return resolveMatchTag(trimmed.substring(CommonConstant.ZERO, semicolonIdx), supportedTags);
    }
    return resolveMatchTag(trimmed, supportedTags);
  }

  /**
   * Matches an exact or primary subtag against the configured supported locales list.
   *
   * @param rawTag candidate language tag (hyphen or underscore separated)
   * @param supportedTags configured supported language tags
   * @return matched {@link Locale} or null
   */
  public static Locale resolveMatchTag(final String rawTag, final List<String> supportedTags) {
    if (Objects.isNull(rawTag)) {
      return null;
    }
    if (Objects.isNull(supportedTags)) {
      return null;
    }
    if (rawTag.length() > I18nContextConstant.MAX_RAW_TAG_LENGTH) {
      return null;
    }
    final String normalized =
        rawTag
            .trim()
            .replace(I18nContextConstant.UNDERSCORE_STR, I18nContextConstant.HYPHEN_STR);
    if (normalized.isEmpty()) {
      return null;
    }
    final Locale exact = findSupportedLocale(normalized, supportedTags);
    if (Objects.nonNull(exact)) {
      return exact;
    }
    final int hyphenIdx = normalized.indexOf(I18nContextConstant.HYPHEN_STR);
    if (hyphenIdx <= CommonConstant.ZERO) {
      return null;
    }
    return findSupportedLocale(
        normalized.substring(CommonConstant.ZERO, hyphenIdx), supportedTags);
  }

  /**
   * Finds a case-insensitive supported locale tag match.
   *
   * @param candidate normalized BCP-47 language tag
   * @param supportedTags supported tags list
   * @return matched {@link Locale} or null
   */
  public static Locale findSupportedLocale(
      final String candidate, final List<String> supportedTags) {
    for (final String supported : supportedTags) {
      if (Objects.isNull(supported)) {
        continue;
      }
      if (supported.equalsIgnoreCase(candidate)) {
        return getOrCacheLocale(supported.trim().toLowerCase(Locale.ROOT));
      }
    }
    return null;
  }

  /**
   * Builds the default {@link Locale} from a configured fallback tag.
   *
   * @param defaultTag configured default BCP-47 language tag
   * @return resolved fallback {@link Locale}
   */
  public static Locale resolveDefaultLocale(final String defaultTag) {
    if (Objects.isNull(defaultTag)) {
      return getOrCacheLocale(I18nConstant.DEFAULT_LOCALE_TAG);
    }
    if (defaultTag.isBlank()) {
      return getOrCacheLocale(I18nConstant.DEFAULT_LOCALE_TAG);
    }
    if (defaultTag.length() > I18nContextConstant.MAX_RAW_TAG_LENGTH) {
      return getOrCacheLocale(I18nConstant.DEFAULT_LOCALE_TAG);
    }
    return getOrCacheLocale(defaultTag.trim().toLowerCase(Locale.ROOT));
  }

  /**
   * Returns a cached immutable {@link Locale} instance for a canonicalized lowercase BCP-47 tag.
   *
   * @param canonicalTag lowercase trimmed BCP-47 language tag
   * @return cached {@link Locale}
   */
  public static Locale getOrCacheLocale(final String canonicalTag) {
    final Locale existing = I18nContextConstant.SUPPORTED_LOCALE_CACHE.get(canonicalTag);
    if (Objects.nonNull(existing)) {
      return existing;
    }
    final Locale built = Locale.forLanguageTag(canonicalTag);
    if (I18nContextConstant.SUPPORTED_LOCALE_CACHE.size()
        < I18nContextConstant.MAX_TRANSLATION_CACHE_SIZE) {
      I18nContextConstant.SUPPORTED_LOCALE_CACHE.putIfAbsent(canonicalTag, built);
    }
    return built;
  }

  /**
   * Validates that an inbound i18n message key matches strict allowlist characters with zero
   * traversal or template injection tokens.
   *
   * @param code candidate message bundle key
   * @return {@code true} if safe for cache lookup and resource bundle resolution
   */
  public static boolean isSafeMessageKey(final String code) {
    if (Objects.isNull(code)) {
      return false;
    }
    if (code.isBlank()) {
      return false;
    }
    if (code.length() > I18nContextConstant.MAX_MESSAGE_CODE_LENGTH) {
      return false;
    }
    if (code.contains(I18nContextConstant.DOT_DOT_SEQUENCE)) {
      return false;
    }
    return I18nContextConstant.PATTERN_SAFE_MESSAGE_KEY.matcher(code).matches();
  }
}
