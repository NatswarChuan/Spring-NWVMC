package io.github.natswarchuan.config.resolver;

import io.github.natswarchuan.common.constant.I18nConstant;
import io.github.natswarchuan.common.constant.I18nContextConstant;
import io.github.natswarchuan.common.util.LocaleResolutionUtil;
import io.github.natswarchuan.common.util.ReflectionMetadataCacheUtil;


import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.common.constant.BridgeConstant;
import io.github.natswarchuan.common.constant.HttpHeaderConstant;
import io.github.natswarchuan.config.properties.ControllerToApiProperties;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.lang.reflect.Proxy;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

/**
 * Enterprise HTTP Header-based LocaleResolver supporting the top 20 global languages.
 *
 * <p>Resolves active locale by inspecting:
 * <ol>
 *   <li>The custom header {@code X-Language} (highest priority for client explicit override).</li>
 *   <li>The standard HTTP header {@code Accept-Language} (RFC 9110 content negotiation).</li>
 *   <li>The configurable fallback default locale from {@link ControllerToApiProperties}.</li>
 * </ol>
 *
 * <p>Pure Java component declaring zero compile-time Spring imports.
 *
 * @author NatswarChuan
 * @version 0.0.1
 * @since 2026-11-07
 */
@Slf4j
@RequiredArgsConstructor
public class HeaderLocaleResolver {

  private final ControllerToApiProperties frameworkProperties;

  /**
   * Resolves active locale from request headers.
   *
   * @param request HTTP servlet request
   * @return resolved Locale
   */
  public Locale resolveLocale(final HttpServletRequest request) {
    final List<String> supportedTags = resolveConfiguredTagsList();
    final String defaultTag = resolveConfiguredDefaultTag();
    return LocaleResolutionUtil.resolveLocaleFromNativeRequest(request, supportedTags, defaultTag);
  }

  /**
   * Resolves configured supported language tags with default 20-language fallback.
   *
   * @return non-null list of supported language tags
   */
  public List<String> resolveConfiguredTagsList() {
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
    return configured;
  }

  /**
   * Resolves configured default locale language tag.
   *
   * @return BCP-47 default language tag
   */
  public String resolveConfiguredDefaultTag() {
    if (Objects.isNull(frameworkProperties)) {
      return I18nConstant.DEFAULT_LOCALE_TAG;
    }
    if (Objects.isNull(frameworkProperties.getI18n())) {
      return I18nConstant.DEFAULT_LOCALE_TAG;
    }
    return frameworkProperties.getI18n().getDefaultLocale();
  }

  /**
   * Header-based locale cannot be dynamically modified via request state.
   *
   * @param request servlet request
   * @param response servlet response
   * @param locale target locale
   */
  public void setLocale(
      final HttpServletRequest request,
      final HttpServletResponse response,
      final Locale locale) {
    throw new UnsupportedOperationException(CommonConstant.STR_HEADER_BASED_LOCALE_CANNOT_BE_DYNAMI);
  }

  /**
   * Creates a dynamic proxy adapting this resolver into Spring's {@code LocaleResolver}.
   *
   * @param resolver resolver instance
   * @return proxy object implementing Spring LocaleResolver
   */
  public static Object createProxy(final HeaderLocaleResolver resolver) {
    try {
      final Class<?> targetInterface =
          ReflectionMetadataCacheUtil.resolveClass(BridgeConstant.CLASS_LOCALE_RESOLVER);
      if (Objects.isNull(targetInterface)) {
        return null;
      }
      return Proxy.newProxyInstance(
          targetInterface.getClassLoader(),
          new Class<?>[]{targetInterface},
          (proxy, method, args) -> {
            if (CommonConstant.STR_RESOLVE_LOCALE.equals(method.getName())) {
              return resolver.resolveLocale((HttpServletRequest) args[0]);
            }
            if (CommonConstant.STR_SET_LOCALE.equals(method.getName())) {
              resolver.setLocale((HttpServletRequest) args[0], (HttpServletResponse) args[1], (Locale) args[2]);
              return null;
            }
            return method.invoke(resolver, args);
          }
      );
    } catch (final Exception ex) {
      log.warn(CommonConstant.STR_FAILED_TO_CREATE_SPRING_LOCALE_RESOL, ex.getMessage(), ex);
      return resolver;
    }
  }

  /**
   * Resolves the configured default locale from framework properties.
   *
   * @return default locale
   */
  public Locale resolveConfiguredDefaultLocale() {
    if (Objects.isNull(frameworkProperties)) {
      return Locale.ENGLISH;
    }
    if (Objects.isNull(frameworkProperties.getI18n())) {
      return Locale.ENGLISH;
    }
    final String defaultTag = frameworkProperties.getI18n().getDefaultLocale();
    if (Objects.isNull(defaultTag)) {
      return Locale.ENGLISH;
    }
    if (defaultTag.isBlank()) {
      return Locale.ENGLISH;
    }
    return Locale.forLanguageTag(defaultTag.trim());
  }

  /**
   * Parses Accept-Language header (e.g. "vi-VN,vi;q=0.9,en-US;q=0.8,en;q=0.7") and finds first supported locale.
   *
   * @param acceptLanguageHeader raw Accept-Language header value
   * @return matched supported locale or null if none match
   */
  public Locale matchFromAcceptLanguage(final String acceptLanguageHeader) {
    if (Objects.isNull(acceptLanguageHeader)) {
      return null;
    }
    final List<Locale.LanguageRange> ranges = parseLanguageRangesSafe(acceptLanguageHeader);
    if (ranges.isEmpty()) {
      return null;
    }
    final List<Locale> supported = getSupportedLocalesList();
    return Locale.lookup(ranges, supported);
  }

  /**
   * Safely parses LanguageRange list avoiding exceptions on malformed header values.
   *
   * @param headerValue raw header
   * @return list of language ranges
   */
  public List<Locale.LanguageRange> parseLanguageRangesSafe(final String headerValue) {
    try {
      return Locale.LanguageRange.parse(headerValue);
    } catch (final IllegalArgumentException ex) {
      log.debug(CommonConstant.STR_FAILED_TO_PARSE_LANGUAGE_RANGE_FROM, headerValue);
      return List.of();
    }
  }

  /**
   * Matches an explicit language tag against the list of supported locales.
   *
   * @param langTag language tag (e.g. "vi", "ja", "fr", "pt-BR")
   * @return matching supported locale or null
   */
  public Locale matchSupportedLocale(final String langTag) {
    if (Objects.isNull(langTag)) {
      return null;
    }
    if (langTag.isBlank()) {
      return null;
    }
    final Locale target = Locale.forLanguageTag(langTag);
    final String targetLang = target.getLanguage().toLowerCase();
    for (final Locale supported : getSupportedLocalesList()) {
      if (supported.getLanguage().equalsIgnoreCase(targetLang)) {
        return supported;
      }
    }
    return null;
  }

  /**
   * Retrieves the list of supported Locales configured in properties.
   *
   * @return list of Locale objects
   */
  public List<Locale> getSupportedLocalesList() {
    if (Objects.isNull(frameworkProperties)) {
      return List.of(Locale.ENGLISH);
    }
    if (Objects.isNull(frameworkProperties.getI18n())) {
      return List.of(Locale.ENGLISH);
    }
    final List<String> tags = frameworkProperties.getI18n().getSupportedLocales();
    if (Objects.isNull(tags)) {
      return List.of(Locale.ENGLISH);
    }
    final List<Locale> locales = new ArrayList<>();
    for (final String tag : tags) {
      addLocaleIfValid(locales, tag);
    }
    if (locales.isEmpty()) {
      locales.add(Locale.ENGLISH);
    }
    return locales;
  }

  /**
   * Parses and appends a valid non-blank language tag into the target locale list.
   *
   * @param locales target accumulator list
   * @param tag candidate language tag
   */
  public void addLocaleIfValid(final List<Locale> locales, final String tag) {
    if (Objects.isNull(tag)) {
      return;
    }
    if (tag.isBlank()) {
      return;
    }
    locales.add(Locale.forLanguageTag(tag.trim()));
  }
}
