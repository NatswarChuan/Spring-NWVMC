package io.github.natswarchuan.common.helper;

import io.github.natswarchuan.common.constant.BridgeConstant;
import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.core.annotation.AutoComponent;
import java.lang.reflect.Method;
import java.text.MessageFormat;
import java.util.Locale;
import java.util.Objects;
import java.util.ResourceBundle;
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

  private static final ThreadLocal<Locale> THREAD_LOCALE = new ThreadLocal<>();
  private final Object hostMessageSource;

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
  public static void setLocale(final Locale locale) {
    if (Objects.nonNull(locale)) {
      THREAD_LOCALE.set(locale);
      return;
    }
    THREAD_LOCALE.remove();
  }

  /**
   * Gets the active thread's locale.
   *
   * @return current locale
   */
  public static Locale getLocale() {
    final Locale local = THREAD_LOCALE.get();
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
   * Resolves a localized message by key, arguments, and explicit target Locale.
   *
   * @param code message key in {@code messages*.properties}
   * @param args interpolation arguments array
   * @param locale explicit target locale
   * @return localized message string
   */
  public String getMessageForLocale(final String code, final String[] args, final Locale locale) {
    if (Objects.isNull(code)) {
      return CommonConstant.EMPTY_STRING;
    }
    final Locale targetLocale = resolveTargetLocale(locale);
    if (Objects.nonNull(this.hostMessageSource)) {
      final String hostResult = resolveViaHostMessageSource(code, args, targetLocale);
      if (Objects.nonNull(hostResult)) {
        return hostResult;
      }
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
    try {
      final Method method = this.hostMessageSource.getClass().getMethod(
          "getMessage",
          String.class,
          Object[].class,
          String.class,
          Locale.class
      );
      final Object result = method.invoke(this.hostMessageSource, code, args, code, locale);
      if (Objects.nonNull(result)) {
        return result.toString();
      }
    } catch (final Exception ex) {
      log.debug("Host MessageSource resolution failed: {}", ex.getMessage());
    }
    return null;
  }

  /**
   * Resolves localized message via standard Java ResourceBundle.
   *
   * @param code message key
   * @param args format arguments
   * @param locale target locale
   * @return resolved message or fallback code
   */
  public String resolveViaResourceBundle(final String code, final String[] args, final Locale locale) {
    try {
      final ResourceBundle bundle = ResourceBundle.getBundle("messages", locale);
      if (!bundle.containsKey(code)) {
        return code;
      }
      final String rawPattern = bundle.getString(code);
      if (Objects.isNull(args)) {
        return rawPattern;
      }
      if (args.length > CommonConstant.ZERO) {
        return MessageFormat.format(rawPattern, (Object[]) args);
      }
      return rawPattern;
    } catch (final Exception ignored) {
      return code;
    }
  }

  /**
   * Reflectively resolves Locale from host LocaleContextHolder if present on classpath.
   *
   * @return resolved Locale or system default Locale
   */
  public static Locale resolveSpringLocaleIfPresent() {
    try {
      final Class<?> holderClass = Class.forName(BridgeConstant.CLASS_LOCALE_CONTEXT_HOLDER);
      final Method getLocaleMethod = holderClass.getMethod("getLocale");
      final Object loc = getLocaleMethod.invoke(null);
      if (loc instanceof Locale resolvedLocale) {
        return resolvedLocale;
      }
    } catch (final Exception ignored) {
      // Host LocaleContextHolder not present
    }
    return Locale.getDefault();
  }
}
