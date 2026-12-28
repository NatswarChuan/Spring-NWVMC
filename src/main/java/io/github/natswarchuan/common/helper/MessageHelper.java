package io.github.natswarchuan.common.helper;

import io.github.natswarchuan.common.constant.BridgeConstant;
import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.common.constant.I18nConstant;
import io.github.natswarchuan.common.constant.I18nContextConstant;
import io.github.natswarchuan.common.dto.RuntimeDispatchContextDto;
import io.github.natswarchuan.common.util.HostMessageSourceLookupUtil;
import io.github.natswarchuan.common.util.LocaleContextUtil;
import io.github.natswarchuan.common.util.LocaleResolutionUtil;
import io.github.natswarchuan.common.util.ReflectionMetadataCacheUtil;
import io.github.natswarchuan.core.annotation.AutoComponent;
import io.github.natswarchuan.core.bridge.RuntimeContext;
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
 * <p>Resolves localized strings via standard Java {@link ResourceBundle} or delegates reflectively
 * to host {@code MessageSource} when available, avoiding double {@link MessageFormat} evaluation.
 *
 * @author NatswarChuan
 * @version 0.1.5
 * @since 2026-11-02
 */
@Slf4j
@AutoComponent
public final class MessageHelper {

  private final Object hostMessageSource;
  private final RuntimeContext runtimeContext;
  private volatile Object lazyResolvedMessageSource;
  private final ConcurrentHashMap<String, String> hostTranslationCache = new ConcurrentHashMap<>();

  /** Initializes pure Java message helper using standard ResourceBundle resolution. */
  public MessageHelper() {
    this.hostMessageSource = null;
    this.runtimeContext = null;
  }

  /** Initializes message helper with an optional host message source. */
  public MessageHelper(final Object hostMessageSource) {
    this.hostMessageSource = hostMessageSource;
    this.runtimeContext = null;
  }

  /** Primary DI constructor lazily resolving the host {@code MessageSource} reflectively. */
  public MessageHelper(final RuntimeContext runtimeContext) {
    this.hostMessageSource = null;
    this.runtimeContext = runtimeContext;
  }

  /** Returns explicit or lazily resolved host {@code MessageSource}, or {@code null}. */
  public Object resolveHostMessageSource() {
    if (Objects.nonNull(this.hostMessageSource)) {
      return this.hostMessageSource;
    }
    final Object cached = this.lazyResolvedMessageSource;
    if (Objects.nonNull(cached)) {
      return cached;
    }
    final Object resolved = HostMessageSourceLookupUtil.findHostMessageSourceBean(this.runtimeContext);
    if (Objects.nonNull(resolved)) {
      this.lazyResolvedMessageSource = resolved;
    }
    return resolved;
  }

  /** Sets the active thread's locale. */
  public void setLocale(final Locale locale) {
    LocaleContextUtil.setLocale(locale);
  }

  /** Clears the active thread's locale context. */
  public void clearLocale() {
    LocaleContextUtil.clearLocale();
  }

  /** Gets the active thread's locale. */
  public Locale getLocale() {
    final Locale local = LocaleContextUtil.getLocale();
    if (Objects.nonNull(local)) {
      return local;
    }
    return resolveSpringLocaleIfPresent();
  }

  /** Resolves a localized message by key and arguments using the active thread's Locale. */
  public String getMessage(final String code, final String[] args) {
    return getMessageForLocale(code, args, getLocale());
  }

  /** Resolves a localized message by key or returns a deterministic fallback when missing. */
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

  /** Resolves a localized message by key, arguments, and explicit target Locale. */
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

  /** Resolves the effective target locale or falls back to the active thread locale. */
  public Locale resolveTargetLocale(final Locale locale) {
    if (Objects.nonNull(locale)) {
      return locale;
    }
    return getLocale();
  }

  /** Resolves localized message via host {@code MessageSource} without double formatting. */
  public String resolveViaHostMessageSource(
      final String code, final String[] args, final Locale locale) {
    final Object messageSource = resolveHostMessageSource();
    if (Objects.isNull(messageSource)) {
      return null;
    }
    final boolean hasArgs = Objects.nonNull(HostMessageSourceLookupUtil.resolveInvokeArgs(args));
    final String cacheKey = HostMessageSourceLookupUtil.buildCacheKey(locale, code);
    final String cached = lookupHostCacheIfNoArgs(hasArgs, cacheKey);
    if (Objects.nonNull(cached)) {
      return cached;
    }
    final String resolved =
        HostMessageSourceLookupUtil.invokeGetMessage(
            RuntimeDispatchContextDto.builder()
                .target(messageSource)
                .messageCode(code)
                .messageArgs(args)
                .locale(locale)
                .build());
    if (Objects.isNull(resolved)) {
      return null;
    }
    if (!hasArgs) {
      storeInBoundedCache(this.hostTranslationCache, cacheKey, resolved);
    }
    return resolved;
  }

  /** Returns cached host translation when call has no interpolation arguments. */
  public String lookupHostCacheIfNoArgs(final boolean hasArgs, final String cacheKey) {
    if (hasArgs) {
      return null;
    }
    return this.hostTranslationCache.get(cacheKey);
  }

  /** Resolves localized message via standard Java ResourceBundle with thread-safe bounded cache. */
  public String resolveViaResourceBundle(
      final String code, final String[] args, final Locale locale) {
    final String cacheKey = HostMessageSourceLookupUtil.buildCacheKey(locale, code);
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

  /** Formats a cached translation template with positional arguments only when provided. */
  public String formatMessagePattern(final String rawPattern, final String[] args) {
    if (Objects.isNull(args)) {
      return rawPattern;
    }
    if (args.length > CommonConstant.ZERO) {
      return MessageFormat.format(rawPattern, (Object[]) args);
    }
    return rawPattern;
  }

  /** Stores a resolved message pattern into a thread-safe map up to the configured max entry cap. */
  public void storeInBoundedCache(
      final ConcurrentHashMap<String, String> targetCache,
      final String cacheKey,
      final String pattern) {
    if (targetCache.size() < I18nContextConstant.MAX_TRANSLATION_CACHE_SIZE) {
      targetCache.putIfAbsent(cacheKey, pattern);
    }
  }

  /** Reflectively resolves Locale from host {@code LocaleContextHolder} if present on classpath. */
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
      log.trace(CommonConstant.STR_HOST_MESSAGE_SOURCE_RESOLUTION_FAILE, ignored.getMessage());
    }
    return Locale.forLanguageTag(I18nConstant.DEFAULT_LOCALE_TAG);
  }
}
