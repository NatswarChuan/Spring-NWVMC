package io.github.natswarchuan.module.studio.constant;

import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.common.constant.I18nConstant;
import java.util.List;

/**
 * Internationalization message keys, English fallbacks, and selector metadata for Developer Live
 * Studio.
 *
 * @author NatswarChuan
 * @version 0.0.1
 * @since 2026-11-15
 */
public final class DevStudioI18nConstant {

  private DevStudioI18nConstant() {
    throw new UnsupportedOperationException(CommonConstant.MSG_UTILITY_CLASS);
  }

  /** Message key for page and navbar title. */
  public static final String KEY_TITLE = "studio.title";

  /** Message key for subtitle tagline. */
  public static final String KEY_TAGLINE = "studio.tagline";

  /** Message key for status badge. */
  public static final String KEY_STATUS_ONLINE = "studio.status.online";

  /** Message key for Swagger navigation button. */
  public static final String KEY_NAV_SWAGGER = "studio.nav.swagger";

  /** Message key for Customizer Telemetry navigation button. */
  public static final String KEY_NAV_TELEMETRY = "studio.nav.telemetry";

  /** Message key for language dropdown accessible label. */
  public static final String KEY_LANG_LABEL = "studio.lang.label";

  /** Message key for registered controllers section title. */
  public static final String KEY_SECTION_CONTROLLERS = "studio.section.controllers";

  /** Message key for controller card badge text. */
  public static final String KEY_CARD_BADGE = "studio.card.badge";

  /** Message key for query page button on controller card. */
  public static final String KEY_CARD_QUERY = "studio.card.btn.query";

  /** Message key for health check button on controller card. */
  public static final String KEY_CARD_HEALTH = "studio.card.btn.health";

  /** Message key for TypeScript schema button on controller card. */
  public static final String KEY_CARD_TS = "studio.card.btn.ts";

  /** Message key for JSON Schema button on controller card. */
  public static final String KEY_CARD_JSON = "studio.card.btn.json";
  /** Message key for Zod Schema button on controller card. */
  public static final String KEY_CARD_ZOD = "studio.card.btn.zod";
  /** Message key for Typed Fetch Client button on controller card. */
  public static final String KEY_CARD_CLIENT = "studio.card.btn.client";

  /** Message key for tester section title. */
  public static final String KEY_TESTER_TITLE = "studio.tester.title";

  /** Message key for tester section description. */
  public static final String KEY_TESTER_DESC = "studio.tester.desc";

  /** Message key for Dev JWT generator button. */
  public static final String KEY_TESTER_BTN_JWT = "studio.tester.btn.jwt";

  /** Message key for JWT text input placeholder. */
  public static final String KEY_TESTER_PH_JWT = "studio.tester.placeholder.jwt";

  /** Message key for preset 1 button. */
  public static final String KEY_PRESET_CUSTOMIZERS = "studio.tester.preset.customizers";

  /** Message key for preset 2 button. */
  public static final String KEY_PRESET_CB = "studio.tester.preset.cb";

  /** Message key for preset 3 button. */
  public static final String KEY_PRESET_DB = "studio.tester.preset.db";

  /** Message key for preset 4 button. */
  public static final String KEY_PRESET_TRACE = "studio.tester.preset.trace";

  /** Message key for preset 5 button. */
  public static final String KEY_PRESET_GRAPHQL = "studio.tester.preset.graphql";

  /** Message key for preset 6 button. */
  public static final String KEY_PRESET_PRODUCTS = "studio.tester.preset.products";

  /** Message key for preset 7 button. */
  public static final String KEY_PRESET_CREATE = "studio.tester.preset.create";

  /** Message key for preset 8 button. */
  public static final String KEY_PRESET_POLICY = "studio.tester.preset.policy";

  /** Message key for Execute Query button. */
  public static final String KEY_TESTER_EXECUTE = "studio.tester.btn.execute";

  /** Message key for request URL placeholder. */
  public static final String KEY_TESTER_PH_URL = "studio.tester.placeholder.url";

  /** Message key for JSON body textarea placeholder. */
  public static final String KEY_TESTER_PH_BODY = "studio.tester.placeholder.body";

  /** Message key for initial response preview text. */
  public static final String KEY_TESTER_OUTPUT_INIT = "studio.tester.output.init";

  /** Message key for JS JWT generating status. */
  public static final String KEY_JS_GENERATING = "studio.js.generating";

  /** Message key for JS JWT active status. */
  public static final String KEY_JS_JWT_ACTIVE = "studio.js.jwt.active";

  /** Message key for JS JWT banner output. */
  public static final String KEY_JS_JWT_BANNER = "studio.js.jwt.banner";

  /** Message key for JS token error status. */
  public static final String KEY_JS_TOKEN_ERROR = "studio.js.token.error";

  /** Message key for JS request execution status. */
  public static final String KEY_JS_EXECUTING = "studio.js.executing";

  /** Message key for JS error prefix. */
  public static final String KEY_JS_ERROR = "studio.js.error";

  /** Message key for JS clipboard copy confirmation. */
  public static final String KEY_JS_COPIED = "studio.js.copied";

  /** Message key for diagnostics bar locale label. */
  public static final String KEY_DIAG_LOCALE = "studio.diag.locale";

  /** Message key for diagnostics bar direction label. */
  public static final String KEY_DIAG_DIR = "studio.diag.dir";

  /** Message key for diagnostics bar bundle count label. */
  public static final String KEY_DIAG_BUNDLES = "studio.diag.bundles";

  /** Message key for diagnostics bar missing keys label. */
  public static final String KEY_DIAG_MISSING = "studio.diag.missing";

  /** Message key for Copy Token action button. */
  public static final String KEY_BTN_COPY_TOKEN = "studio.tester.btn.copy_token";

  /** Message key for Copy cURL action button. */
  public static final String KEY_BTN_COPY_CURL = "studio.tester.btn.copy_curl";

  /** Message key for Eject Code action button. */
  public static final String KEY_BTN_EJECT = "studio.card.btn.eject";

  /** Message key for HTTP method selector aria-label. */
  public static final String KEY_ARIA_METHOD = "studio.aria.method";

  /** Message key for JWT input aria-label. */
  public static final String KEY_ARIA_JWT = "studio.aria.jwt";

  /** Message key for target URL input aria-label. */
  public static final String KEY_ARIA_URL = "studio.aria.url";

  /** Message key for JSON body textarea aria-label. */
  public static final String KEY_ARIA_BODY = "studio.aria.body";

  /** Default English diagnostics locale label. */
  public static final String DEF_DIAG_LOCALE = "i18n DX \u00b7 Locale";

  /** Default English diagnostics direction label. */
  public static final String DEF_DIAG_DIR = "Dir";

  /** Default English diagnostics bundle count label. */
  public static final String DEF_DIAG_BUNDLES = "Bundles";

  /** Default English diagnostics missing keys label. */
  public static final String DEF_DIAG_MISSING = "Missing keys";

  /** Default English Copy Token button label. */
  public static final String DEF_BTN_COPY_TOKEN = "Copy Token";

  /** Default English Copy cURL button label. */
  public static final String DEF_BTN_COPY_CURL = "Copy cURL";

  /** Default English Eject Code button label. */
  public static final String DEF_BTN_EJECT = "Eject Code";

  /** Default English HTTP method aria-label. */
  public static final String DEF_ARIA_METHOD = "HTTP Method";

  /** Default English JWT input aria-label. */
  public static final String DEF_ARIA_JWT = "Bearer JWT Token";

  /** Default English target URL aria-label. */
  public static final String DEF_ARIA_URL = "Endpoint URL";

  /** Default English JSON body aria-label. */
  public static final String DEF_ARIA_BODY = "JSON Request Body";

  /** Default English controller grid section heading. */
  public static final String DEF_SECTION_CONTROLLERS = "Active Controller Proxies & Endpoints";

  /** Default English tester section heading. */
  public static final String DEF_TESTER_TITLE = "Live In-Browser API Tester";

  /** Default English tester section description. */
  public static final String DEF_TESTER_DESC =
      "Authenticate with 1-click JWT, select any subsystem preset or enter any endpoint path to execute real HTTP requests:";

  /** Default English language selector label. */
  public static final String DEF_LANG_LABEL = "Language";

  /** Default endpoint count value interpolated into Studio card badges. */
  public static final String DEF_CARD_ENDPOINT_COUNT = "41";

  /** Formatted fallback English card endpoint badge matching bundle pattern. */
  public static final String DEF_CARD_BADGE_FALLBACK = "41 Endpoints";

  /** Default English card endpoint badge pattern. */
  public static final String DEF_CARD_BADGE = "{0} Endpoints";

  /** Default English card Query Page button label. */
  public static final String DEF_CARD_QUERY = "Query Page";

  /** Default English card Health Check button label. */
  public static final String DEF_CARD_HEALTH = "Health Check";

  /** Default English card TypeScript button label. */
  public static final String DEF_CARD_TS = "TypeScript";

  /** Default English card JSON Schema button label. */
  public static final String DEF_CARD_JSON = "JSON Schema";
  /** Default English card Zod Schema button label. */
  public static final String DEF_CARD_ZOD = "Zod Schema";
  /** Default English card Typed Fetch Client button label. */
  public static final String DEF_CARD_CLIENT = "Typed Client";

  /** Default English JWT generate button label. */
  public static final String DEF_TESTER_BTN_JWT = "1. Generate Admin JWT Token";

  /** Default English JWT input placeholder. */
  public static final String DEF_TESTER_PH_JWT = "Bearer JWT Token (auto-filled on click)";

  /** Default English preset 1 label. */
  public static final String DEF_PRESET_CUSTOMIZERS = "7-Group SPI Telemetry";

  /** Default English preset 2 label. */
  public static final String DEF_PRESET_CB = "CircuitBreaker Telemetry";

  /** Default English preset 3 label. */
  public static final String DEF_PRESET_DB = "Multi-DB Health";

  /** Default English preset 4 label. */
  public static final String DEF_PRESET_TRACE = "UUIDv7 Trace Context";

  /** Default English preset 5 label. */
  public static final String DEF_PRESET_GRAPHQL = "GraphQL SDL Schema";

  /** Default English preset 6 label. */
  public static final String DEF_PRESET_PRODUCTS = "List Primary Resource";

  /** Default English preset 7 label. */
  public static final String DEF_PRESET_CREATE = "Create Primary Resource (POST)";

  /** Default English preset 8 label. */
  public static final String DEF_PRESET_POLICY = "Human Policy Summary";

  /** Default English Execute Query button label. */
  public static final String DEF_TESTER_EXECUTE = "Execute Query";

  /** Default English request URL placeholder. */
  public static final String DEF_TESTER_PH_URL = "e.g. /api/v1/orders";

  /** Default English JSON body textarea placeholder. */
  public static final String DEF_TESTER_PH_BODY =
      "Optional JSON Request Body for POST / PUT / PATCH";

  /** Default English initial response box text. */
  public static final String DEF_TESTER_OUTPUT_INIT =
      "Click 'Execute Query' to inspect response payload in real time...";

  /** Default English JS generating message. */
  public static final String DEF_JS_GENERATING = "Generating...";

  /** Default English JS JWT active message. */
  public static final String DEF_JS_JWT_ACTIVE = "\u2713 JWT Active (ROLE_ADMIN)";

  /** Default English JS JWT ready banner. */
  public static final String DEF_JS_JWT_BANNER =
      "JWT Token generated & attached to Authorization Bearer header!";

  /** Default English JS token error message. */
  public static final String DEF_JS_TOKEN_ERROR = "Token Error";

  /** Default English JS executing message prefix. */
  public static final String DEF_JS_EXECUTING = "Executing";

  /** Default English JS error message prefix. */
  public static final String DEF_JS_ERROR = "Error:";

  /** Default English JS clipboard copy confirmation message. */
  public static final String DEF_JS_COPIED = "Copied!";

  /** Ordered preset message keys matching HTML preset buttons. */
  public static final List<String> PRESET_KEYS =
      List.of(
          KEY_PRESET_CUSTOMIZERS,
          KEY_PRESET_CB,
          KEY_PRESET_DB,
          KEY_PRESET_TRACE,
          KEY_PRESET_GRAPHQL,
          KEY_PRESET_PRODUCTS,
          KEY_PRESET_CREATE,
          KEY_PRESET_POLICY);

  /** Ordered English fallback labels for Studio preset buttons. */
  public static final List<String> PRESET_DEFAULTS =
      List.of(
          DEF_PRESET_CUSTOMIZERS,
          DEF_PRESET_CB,
          DEF_PRESET_DB,
          DEF_PRESET_TRACE,
          DEF_PRESET_GRAPHQL,
          DEF_PRESET_PRODUCTS,
          DEF_PRESET_CREATE,
          DEF_PRESET_POLICY);

  /** Ordered ISO language codes for the Studio language switcher (20 languages). */
  public static final List<String> STUDIO_LANG_CODES =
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

  /** Native-script display labels matching {@link #STUDIO_LANG_CODES} index-for-index. */
  public static final List<String> STUDIO_LANG_LABELS =
      List.of(
          "English (en)",
          "\u4e2d\u6587 (zh)",
          "\u0939\u093f\u0928\u094d\u0926\u0940 (hi)",
          "Espa\u00f1ol (es)",
          "Fran\u00e7ais (fr)",
          "\u0627\u0644\u0639\u0631\u0628\u064a\u0629 (ar)",
          "\u09ac\u09be\u0982\u09b2\u09be (bn)",
          "Portugu\u00eas (pt)",
          "\u0420\u0443\u0441\u0441\u043a\u0438\u0439 (ru)",
          "\u0627\u0631\u062f\u0648 (ur)",
          "Bahasa Indonesia (id)",
          "Deutsch (de)",
          "\u65e5\u672c\u8a9e (ja)",
          "Ti\u1ebfng Vi\u1ec7t (vi)",
          "\ud55c\uad6d\uuc5b4 (ko)",
          "T\u00fcrk\u00e7e (tr)",
          "Italiano (it)",
          "\u0e44\u0e17\u0e22 (th)",
          "\u0641\u0627\u0631\u0633\u06cc (fa)",
          "Polski (pl)");
}

