package io.github.natswarchuan.common.constant;

import java.util.List;
import java.util.Locale;
import java.util.concurrent.ConcurrentHashMap;
import java.util.regex.Pattern;

/**
 * Constants supporting thread-scoped locale binding, parameter/cookie extraction, and container
 * error localization keys.
 *
 * @author NatswarChuan
 * @version 0.0.1
 * @since 2026-11-15
 */
public final class I18nContextConstant {

  private I18nContextConstant() {
    throw new UnsupportedOperationException(CommonConstant.MSG_UTILITY_CLASS);
  }

  /** Thread-local carrier holding the resolved Locale for the active request thread. */
  public static final ThreadLocal<Locale> CURRENT_LOCALE_CONTEXT = new ThreadLocal<>();

  /** Query parameter name allowing explicit per-request locale override. */
  public static final String PARAM_LANG = "lang";

  /** Cookie name persisting user-selected locale across page loads and API calls. */
  public static final String COOKIE_LANG = "NWVMC_LANG";

  /** HTTP request Cookie header name. */
  public static final String HEADER_COOKIE = "Cookie";

  /** Java ResourceBundle base name pointing to packaged i18n properties under resources/i18n. */
  public static final String RESOURCE_BUNDLE_NAME = "i18n.messages";

  /** Cookie header entry delimiter. */
  public static final String COOKIE_DELIMITER = ";";

  /** Cookie key-value delimiter. */
  public static final String EQUALS_DELIMITER = "=";

  /** HTTP Accept-Language header entry delimiter. */
  public static final String COMMA_DELIMITER = ",";

  /** Quality weight separator inside Accept-Language ranges. */
  public static final String QUALITY_DELIMITER = ";";

  /** Underscore separator normalized to BCP-47 hyphen. */
  public static final String UNDERSCORE_STR = "_";

  /** Hyphen separator for BCP-47 language tags. */
  public static final String HYPHEN_STR = "-";

  /** Reflective servlet method name returning Cookie array. */
  public static final String METHOD_GET_COOKIES = "getCookies";

  /** Reflective Cookie method name returning cookie name. */
  public static final String METHOD_GET_NAME = "getName";

  /** Reflective Cookie method name returning cookie value. */
  public static final String METHOD_GET_VALUE = "getValue";

  /** Localized text direction attribute for left-to-right locales. */
  public static final String DIR_LTR = "ltr";

  /** Localized text direction attribute for right-to-left locales. */
  public static final String DIR_RTL = "rtl";

  /** Right-to-left ISO-639 language codes among supported locales. */
  public static final List<String> RTL_LANGUAGES =
      List.of(I18nConstant.LANG_AR, I18nConstant.LANG_UR, I18nConstant.LANG_FA);

  /** Default ordered list of the 20 supported framework language tags. */
  public static final List<String> DEFAULT_SUPPORTED_LOCALES =
      List.of(
          I18nConstant.LANG_EN,
          I18nConstant.LANG_ZH,
          I18nConstant.LANG_HI,
          I18nConstant.LANG_ES,
          I18nConstant.LANG_FR,
          I18nConstant.LANG_AR,
          I18nConstant.LANG_BN,
          I18nConstant.LANG_PT,
          I18nConstant.LANG_RU,
          I18nConstant.LANG_UR,
          I18nConstant.LANG_ID,
          I18nConstant.LANG_DE,
          I18nConstant.LANG_JA,
          I18nConstant.LANG_VI,
          I18nConstant.LANG_KO,
          I18nConstant.LANG_TR,
          I18nConstant.LANG_IT,
          I18nConstant.LANG_TH,
          I18nConstant.LANG_FA,
          I18nConstant.LANG_PL);

  /** Message key for HTTP 400 container errors. */
  public static final String KEY_ERR_CONTAINER_400 = "error.container.400";

  /** Message key for HTTP 404 container errors. */
  public static final String KEY_ERR_CONTAINER_404 = "error.container.404";

  /** Message key for HTTP 405 container errors. */
  public static final String KEY_ERR_CONTAINER_405 = "error.container.405";

  /** Message key for HTTP 413 container errors. */
  public static final String KEY_ERR_CONTAINER_413 = "error.container.413";

  /** Message key for HTTP 431 container errors. */
  public static final String KEY_ERR_CONTAINER_431 = "error.container.431";

  /** Message key for HTTP 500 container errors. */
  public static final String KEY_ERR_CONTAINER_500 = "error.container.500";

  /** Debug log format when cookie reflection lookup fails gracefully. */
  public static final String LOG_COOKIE_EXTRACT_FAILED = "Reflective cookie lookup skipped: {}";

  /** Maximum accepted length for single incoming language tags and cookies. */
  public static final int MAX_RAW_TAG_LENGTH = 64;

  /** Maximum accepted length for HTTP Accept-Language negotiation headers. */
  public static final int MAX_ACCEPT_HEADER_LENGTH = 256;

  /** Maximum comma-delimited Accept-Language ranges inspected per request. */
  public static final int MAX_ACCEPT_RANGES = 16;

  /** Maximum permitted length for an i18n message bundle lookup key. */
  public static final int MAX_MESSAGE_CODE_LENGTH = 128;

  /** Maximum cached entries permitted in in-memory translation caches. */
  public static final int MAX_TRANSLATION_CACHE_SIZE = 8192;

  /** Delimiter separating locale tag and message key in translation caches. */
  public static final String PIPE_DELIMITER = "|";

  /** Parent traversal token explicitly forbidden in message bundle keys. */
  public static final String DOT_DOT_SEQUENCE = "..";

  /** Strict allowlist pattern matching safe i18n message bundle keys. */
  public static final String REGEX_SAFE_MESSAGE_KEY = "^[A-Za-z0-9._-]+$";

  /** Pre-compiled allowlist matcher protecting resource bundle lookups from injection. */
  public static final Pattern PATTERN_SAFE_MESSAGE_KEY =
      Pattern.compile(REGEX_SAFE_MESSAGE_KEY);

  /** Thread-safe L1 cache storing pre-built Locale instances per normalized BCP-47 tag. */
  public static final ConcurrentHashMap<String, Locale> SUPPORTED_LOCALE_CACHE =
      new ConcurrentHashMap<>();

  /** Thread-safe bounded in-memory translation cache shared across ResourceBundle lookups. */
  public static final ConcurrentHashMap<String, String> BUNDLE_TRANSLATION_CACHE =
      new ConcurrentHashMap<>();

  /** Upper bound for tracked missing translation keys to guarantee bounded memory under fuzzing. */
  public static final int MAX_MISSING_KEY_RECORDS = 128;

  /** Thread-safe bounded registry recording missing bundle keys surfaced to Studio Dev Diagnostics. */
  public static final java.util.Set<String> RECORDED_MISSING_I18N_KEYS =
      ConcurrentHashMap.newKeySet();

  /** Prefix identifying quality factor parameter inside RFC 9110 Accept-Language weights. */
  public static final String QUALITY_PARAM_PREFIX = "q=";

  /** Minimum RFC 9110 Accept-Language quality weight indicating explicit rejection. */
  public static final double MIN_QUALITY_WEIGHT = 0.0d;

  /** Maximum RFC 9110 Accept-Language quality weight indicating default top preference. */
  public static final double MAX_QUALITY_WEIGHT = 1.0d;

  /** Sentinel quality value marking malformed or unmatched Accept-Language quality parameters. */
  public static final double INVALID_QUALITY_WEIGHT = -1.0d;
}

