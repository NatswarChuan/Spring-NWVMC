package io.github.natswarchuan.common.util;

import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.common.constant.HttpHeaderConstant;
import io.github.natswarchuan.common.constant.I18nConstant;
import io.github.natswarchuan.common.constant.I18nContextConstant;
import io.github.natswarchuan.common.context.DynamicHttpRequest;
import io.github.natswarchuan.config.properties.ControllerToApiProperties;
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
   * Resolves active locale using configured {@code supportedLocales} and {@code defaultLocale}
   * from {@link ControllerToApiProperties}, falling back to default 20-language settings.
   *
   * @param request active HTTP request abstraction
   * @param frameworkProperties bound framework configuration properties (nullable)
   * @return resolved supported {@link Locale}
   */
  public static Locale resolveConfiguredRequestLocale(
      final DynamicHttpRequest request, final ControllerToApiProperties frameworkProperties) {
    return resolveBestMatchLocale(
        request,
        resolveConfiguredSupportedTags(frameworkProperties),
        resolveConfiguredDefaultTag(frameworkProperties));
  }

  /**
   * Resolves configured supported language tags with fallback to all 20 framework locales.
   *
   * @param frameworkProperties bound framework configuration properties (nullable)
   * @return non-null list of supported BCP-47 tags
   */
  public static List<String> resolveConfiguredSupportedTags(
      final ControllerToApiProperties frameworkProperties) {
    if (Objects.isNull(frameworkProperties)) {
      return I18nContextConstant.DEFAULT_SUPPORTED_LOCALES;
    }
    if (Objects.isNull(frameworkProperties.getI18n())) {
      return I18nContextConstant.DEFAULT_SUPPORTED_LOCALES;
    }
    final List<String> configured = frameworkProperties.getI18n().getSupportedLocales();
    if (Objects.isNull(configured)) {
      return I18nContextConstant.DEFAULT_SUPPORTED_LOCALES;
    }
    if (configured.isEmpty()) {
      return I18nContextConstant.DEFAULT_SUPPORTED_LOCALES;
    }
    return configured;
  }

  /**
   * Resolves configured default locale BCP-47 tag with fallback to {@code en}.
   *
   * @param frameworkProperties bound framework configuration properties (nullable)
   * @return default language tag
   */
  public static String resolveConfiguredDefaultTag(
      final ControllerToApiProperties frameworkProperties) {
    if (Objects.isNull(frameworkProperties)) {
      return I18nConstant.DEFAULT_LOCALE_TAG;
    }
    if (Objects.isNull(frameworkProperties.getI18n())) {
      return I18nConstant.DEFAULT_LOCALE_TAG;
    }
    return frameworkProperties.getI18n().getDefaultLocale();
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
   * Parses and matches weighted HTTP {@code Accept-Language} header entries by RFC 9110 {@code q=}
   * preference weight descending.
   *
   * @param headerValue raw {@code Accept-Language} header string
   * @param supportedTags supported BCP-47 language tags
   * @return highest-weighted matching {@link Locale} or {@code null}
   */
  public static Locale resolveFromAcceptLanguage(
      final String headerValue, final List<String> supportedTags) {
    return AcceptLanguageQualityUtil.resolveBestWeightedLocale(headerValue, supportedTags);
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
    final Locale strippedMatch = resolveStrippedLocaleMatch(normalized, supportedTags);
    if (Objects.nonNull(strippedMatch)) {
      return strippedMatch;
    }
    return findBySupportedPrimarySubtag(normalized, supportedTags);
  }

  /** Matches the language subtag before the first hyphen when regional match is absent. */
  public static Locale resolveStrippedLocaleMatch(
      final String normalized, final List<String> supportedTags) {
    final int hyphenIdx = normalized.indexOf(I18nContextConstant.HYPHEN_STR);
    if (hyphenIdx <= CommonConstant.ZERO) {
      return null;
    }
    return findSupportedLocale(normalized.substring(CommonConstant.ZERO, hyphenIdx), supportedTags);
  }

  /**
   * Matches an incoming tag against supported regional tags whose primary subtag matches.
   *
   * @param candidate normalized incoming language tag
   * @param supportedTags configured supported language tags
   * @return matched {@link Locale} or {@code null}
   */
  public static Locale findBySupportedPrimarySubtag(
      final String candidate, final List<String> supportedTags) {
    return LocaleTagMatcherUtil.findBySupportedPrimarySubtag(candidate, supportedTags);
  }

  /**
   * Extracts the lowercase primary language subtag preceding any hyphen or underscore delimiter.
   *
   * @param tag raw language tag
   * @return primary subtag string
   */
  public static String extractPrimarySubtag(final String tag) {
    return LocaleTagMatcherUtil.extractPrimarySubtag(tag);
  }

  /**
   * Finds a case-insensitive supported locale tag match.
   *
   * @param candidate normalized BCP-47 language tag
   * @param supportedTags supported tags list
   * @return matched {@link Locale} or {@code null}
   */
  public static Locale findSupportedLocale(
      final String candidate, final List<String> supportedTags) {
    return LocaleTagMatcherUtil.findSupportedLocale(candidate, supportedTags);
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
    return LocaleTagMatcherUtil.isSafeMessageKey(code);
  }
}
