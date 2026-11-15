package io.github.natswarchuan.common.util;

import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.common.constant.I18nContextConstant;
import java.util.Locale;
import java.util.Objects;

/**
 * Pure Java thread-local holder utility for sharing resolved request {@link Locale} across filters,
 * controllers, and helpers without Spring static dependencies.
 *
 * @author NatswarChuan
 * @version 0.0.1
 * @since 2026-11-15
 */
public final class LocaleContextUtil {

  private LocaleContextUtil() {
    throw new UnsupportedOperationException(CommonConstant.MSG_UTILITY_CLASS);
  }

  /**
   * Binds the active locale for the current execution thread or clears it when null.
   *
   * @param locale resolved target locale, or null to clear
   */
  public static void setLocale(final Locale locale) {
    if (Objects.isNull(locale)) {
      I18nContextConstant.CURRENT_LOCALE_CONTEXT.remove();
      return;
    }
    I18nContextConstant.CURRENT_LOCALE_CONTEXT.set(locale);
  }

  /**
   * Retrieves the active locale bound to the current execution thread.
   *
   * @return bound {@link Locale}, or null if none is set
   */
  public static Locale getLocale() {
    return I18nContextConstant.CURRENT_LOCALE_CONTEXT.get();
  }

  /** Clears the active thread-local locale to prevent thread pool contamination. */
  public static void clearLocale() {
    I18nContextConstant.CURRENT_LOCALE_CONTEXT.remove();
  }
}

