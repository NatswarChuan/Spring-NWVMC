package io.github.natswarchuan.common.constant;

/**
 * Standardized constants for internationalization (i18n), resource bundles, and BCP 47 language tags.
 *
 * @author NatswarChuan
 * @version 0.0.1
 * @since 2026-11-02
 */
public final class I18nConstant {

  private I18nConstant() {
    throw new UnsupportedOperationException(CommonConstant.MSG_UTILITY_CLASS);
  }

  /** Base resource path for localized message bundles. */
  public static final String MESSAGE_BUNDLE_BASENAME = "classpath:i18n/messages";

  /** Cache expiration duration for reloaded message properties in seconds. */
  public static final int MESSAGE_CACHE_SECONDS = 3600;

  /** Default language tag when the client does not specify language preferences. */
  public static final String DEFAULT_LOCALE_TAG = "en";

  /** Language tag for English. */
  public static final String LANG_EN = "en";

  /** Language tag for Mandarin Chinese. */
  public static final String LANG_ZH = "zh";

  /** Language tag for Hindi. */
  public static final String LANG_HI = "hi";

  /** Language tag for Spanish. */
  public static final String LANG_ES = "es";

  /** Language tag for French. */
  public static final String LANG_FR = "fr";

  /** Language tag for Arabic. */
  public static final String LANG_AR = "ar";

  /** Language tag for Bengali. */
  public static final String LANG_BN = "bn";

  /** Language tag for Portuguese. */
  public static final String LANG_PT = "pt";

  /** Language tag for Russian. */
  public static final String LANG_RU = "ru";

  /** Language tag for Urdu. */
  public static final String LANG_UR = "ur";

  /** Language tag for Indonesian. */
  public static final String LANG_ID = "id";

  /** Language tag for German. */
  public static final String LANG_DE = "de";

  /** Language tag for Japanese. */
  public static final String LANG_JA = "ja";

  /** Language tag for Vietnamese. */
  public static final String LANG_VI = "vi";

  /** Language tag for Korean. */
  public static final String LANG_KO = "ko";

  /** Language tag for Turkish. */
  public static final String LANG_TR = "tr";

  /** Language tag for Italian. */
  public static final String LANG_IT = "it";

  /** Language tag for Thai. */
  public static final String LANG_TH = "th";

  /** Language tag for Persian (Farsi). */
  public static final String LANG_FA = "fa";

  /** Language tag for Polish. */
  public static final String LANG_PL = "pl";
}
