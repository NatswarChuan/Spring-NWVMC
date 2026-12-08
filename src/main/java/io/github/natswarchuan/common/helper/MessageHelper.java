package io.github.natswarchuan.common.helper;

import io.github.natswarchuan.common.constant.BridgeConstant;
import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.common.constant.I18nConstant;
import io.github.natswarchuan.common.constant.I18nContextConstant;
import io.github.natswarchuan.common.util.LocaleContextUtil;
import io.github.natswarchuan.common.util.LocaleResolutionUtil;
import io.github.natswarchuan.common.util.ReflectionMetadataCacheUtil;
import io.github.natswarchuan.core.annotation.AutoComponent;
import io.github.natswarchuan.module.studio.util.DevStudioDiagnosticsUtil;
import java.lang.reflect.Method;
import java.text.MessageFormat;
import java.util.Locale;
import java.util.Objects;
import java.util.ResourceBundle;
import java.util.concurrent.ConcurrentHashMap;
import lombok.extern.slf4j.Slf4j;

/**
 * Enterprise pure Java helper for resolving multilingual localized messages (i18n).
 *
 * <p>Resolves localized strings via standard Java {@link ResourceBundle} or delegates
 * reflectively to host {@code MessageSource} when available.
 *
 * @author NatswarChuan
 * @version 0.0.1
 * @since 2026-11-02
 */
@Slf4j
@AutoComponent
public final class MessageHelper {

  private final Object hostMessageSource;
  private final ConcurrentHashMap<String, String> hostTranslationCache = new ConcurrentHashMap<>();

  /**
   * Initializes pure Java message helper using standard ResourceBundle resolution.
   */
  public MessageHelper() {
    this.hostMessageSource = null;
  }

  /**
   * Initializes message helper with an optional host message source.
   *
   * @param hostMessageSource host message source instance
   */
  public MessageHelper(final Object hostMessageSource) {
    this.hostMessageSource = hostMessageSource;
  }

  /**
   * Sets the active thread's locale.
   *
   * @param locale active locale
   */
  public void setLocale(final Locale locale) {
    LocaleContextUtil.setLocale(locale);
  }

  /**
   * Clears the active thread's locale context.
   */
  public void clearLocale() {
    LocaleContextUtil.clearLocale();
  }

  /**
   * Gets the active thread's locale.
   *
   * @return current locale
   */
  public Locale getLocale() {
    final Locale local = LocaleContextUtil.getLocale();
    if (Objects.nonNull(local)) {
      return local;
    }
    return resolveSpringLocaleIfPresent();
  }

  /**
   * Resolves a localized message by key and arguments using the active thread's Locale.
   *
   * @param code message key in {@code messages*.properties}
   * @param args interpolation arguments array
   * @return localized message string
   */
  public String getMessage(final String code, final String[] args) {
    return getMessageForLocale(code, args, getLocale());
  }

  /**
   * Resolves a localized message by key or returns a deterministic fallback when missing.
   *
   * @param code message key in {@code messages*.properties}
   * @param args optional interpolation arguments array
   * @param defaultValue fallback text if key is unresolved or blank
   * @return localized message string or default fallback
   */
  public String getMessageOrDefault(
      final String code, final String[] args, final String defaultValue) {
    if (Objects.isNull(code)) {
      return defaultValue;
    }
    final String resolved = getMessageForLocale(code, args, getLocale());
    if (Objects.isNull(resolved)) {
      return defaultValue;
    }
    if (resolved.equals(code)) {
      return defaultValue;
    }
    if (resolved.isBlank()) {
      return defaultValue;
    }
    return resolved;
  }

  /**
   * Resolves a localized message by key, arguments, and explicit target Locale.
   *
   * @param code message key in {@code messages*.properties}
   * @param args interpolation arguments array
   * @param locale explicit target locale
   * @return localized message string
   */
  public String getMessageForLocale(final String code, final String[] args, final Locale locale) {
    if (!LocaleResolutionUtil.isSafeMessageKey(code)) {
      return CommonConstant.EMPTY_STRING;
    }
    final Locale targetLocale = resolveTargetLocale(locale);
    final String hostResult = resolveViaHostMessageSource(code, args, targetLocale);
    if (Objects.nonNull(hostResult)) {
      return hostResult;
    }
    return resolveViaResourceBundle(code, args, targetLocale);
  }

  /**
   * Resolves the effective target locale or falls back to the active thread locale.
   *
   * @param locale candidate locale
   * @return non-null target locale
   */
  public Locale resolveTargetLocale(final Locale locale) {
    if (Objects.nonNull(locale)) {
      return locale;
    }
    return getLocale();
  }

  /**
   * Resolves localized message via host MessageSource reflection.
   *
   * @param code message key
   * @param args format arguments
   * @param locale target locale
   * @return resolved message or null
   */
  public String resolveViaHostMessageSource(final String code, final String[] args, final Locale locale) {
    if (Objects.isNull(this.hostMessageSource)) {
      return null;
    }
    final String cacheKey = locale.toLanguageTag() + I18nContextConstant.PIPE_DELIMITER + code;
    final String cachedPattern = this.hostTranslationCache.get(cacheKey);
    if (Objects.nonNull(cachedPattern)) {
      return formatMessagePattern(cachedPattern, args);
    }
    try {
      final Method method = ReflectionMetadataCacheUtil.resolveMethod(
          this.hostMessageSource.getClass(),
          CommonConstant.STR_GET_MESSAGE,
          String.class,
          Object[].class,
          String.class,
          Locale.class
      );
      if (Objects.isNull(method)) {
        return null;
      }
      final Object result = method.invoke(this.hostMessageSource, code, null, code, locale);
      if (Objects.nonNull(result)) {
        final String pattern = result.toString();
        if (pattern.equals(code)) {
          return null;
        }
        storeInBoundedCache(this.hostTranslationCache, cacheKey, pattern);
        return formatMessagePattern(pattern, args);
      }
    } catch (final Exception ex) {
      log.debug(CommonConstant.STR_HOST_MESSAGE_SOURCE_RESOLUTION_FAILE, ex.getMessage(), ex);
    }
    return null;
  }

  /**
   * Resolves localized message via standard Java ResourceBundle with thread-safe in-memory cache.
   *
   * @param code message key
   * @param args format arguments
   * @param locale target locale
   * @return resolved message or fallback code
   */
  public String resolveViaResourceBundle(final String code, final String[] args, final Locale locale) {
    final String cacheKey = locale.toLanguageTag() + I18nContextConstant.PIPE_DELIMITER + code;
    final String cachedPattern = I18nContextConstant.BUNDLE_TRANSLATION_CACHE.get(cacheKey);
    if (Objects.nonNull(cachedPattern)) {
      return formatMessagePattern(cachedPattern, args);
    }
    try {
      final ResourceBundle.Control noFallback =
          ResourceBundle.Control.getNoFallbackControl(ResourceBundle.Control.FORMAT_PROPERTIES);
      final ResourceBundle bundle =
          ResourceBundle.getBundle(I18nContextConstant.RESOURCE_BUNDLE_NAME, locale, noFallback);
      if (!bundle.containsKey(code)) {
        DevStudioDiagnosticsUtil.recordMissingI18nKey(code);
        storeInBoundedCache(I18nContextConstant.BUNDLE_TRANSLATION_CACHE, cacheKey, code);
        return code;
      }
      final String rawPattern = bundle.getString(code);
      storeInBoundedCache(I18nContextConstant.BUNDLE_TRANSLATION_CACHE, cacheKey, rawPattern);
      return formatMessagePattern(rawPattern, args);
    } catch (final Exception ignored) {
      return code;
    }
  }

  /**
   * Formats a cached translation template with positional arguments only when provided.
   *
   * @param rawPattern cached translation pattern
   * @param args optional interpolation arguments
   * @return formatted localized string
   */
  public String formatMessagePattern(final String rawPattern, final String[] args) {
    if (Objects.isNull(args)) {
      return rawPattern;
    }
    if (args.length > CommonConstant.ZERO) {
      return MessageFormat.format(rawPattern, (Object[]) args);
    }
    return rawPattern;
  }

  /**
   * Stores a resolved message pattern into a thread-safe map up to the configured max entry cap.
   *
   * @param targetCache target translation cache
   * @param cacheKey composite locale-and-key identifier
   * @param pattern resolved message template
   */
  public void storeInBoundedCache(
      final ConcurrentHashMap<String, String> targetCache,
      final String cacheKey,
      final String pattern) {
    if (targetCache.size() < I18nContextConstant.MAX_TRANSLATION_CACHE_SIZE) {
      targetCache.putIfAbsent(cacheKey, pattern);
    }
  }

  /**
   * Reflectively resolves Locale from host LocaleContextHolder if present on classpath.
   *
   * @return resolved Locale or configured default English Locale
   */
  public Locale resolveSpringLocaleIfPresent() {
    try {
      final Class<?> holderClass =
          ReflectionMetadataCacheUtil.resolveClass(BridgeConstant.CLASS_LOCALE_CONTEXT_HOLDER);
      if (Objects.isNull(holderClass)) {
        return Locale.forLanguageTag(I18nConstant.DEFAULT_LOCALE_TAG);
      }
      final Method getLocaleMethod =
          ReflectionMetadataCacheUtil.resolveMethod(holderClass, BridgeConstant.METHOD_GET_LOCALE);
      if (Objects.isNull(getLocaleMethod)) {
        return Locale.forLanguageTag(I18nConstant.DEFAULT_LOCALE_TAG);
      }
      final Object loc = getLocaleMethod.invoke(null);
      if (loc instanceof Locale resolvedLocale) {
        return resolvedLocale;
      }
    } catch (final Exception ignored) {
      // Host LocaleContextHolder not present
    }
    return Locale.forLanguageTag(I18nConstant.DEFAULT_LOCALE_TAG);
  }
}
