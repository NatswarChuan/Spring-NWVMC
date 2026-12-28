package io.github.natswarchuan.module.studio.constant;

import io.github.natswarchuan.common.constant.CommonConstant;
import java.util.List;

/**
 * Parameterized HTML, CSS, and JavaScript markup fragments supporting multilingual rendering inside
 * Developer Live Studio without inline string literals in helpers or utilities.
 *
 * @author NatswarChuan
 * @version 0.0.1
 * @since 2026-11-15
 */
public final class DevStudioHtmlMarkupConstant {

  private DevStudioHtmlMarkupConstant() {
    throw new UnsupportedOperationException(CommonConstant.MSG_UTILITY_CLASS);
  }

  /** Document prologue up to html lang attribute value. */
  public static final String DOC_HTML_LANG_OPEN = "<!DOCTYPE html><html lang=\"";

  /** Text direction attribute opener. */
  public static final String DOC_DIR_OPEN = "\" dir=\"";

  /** Closing head opener, UTF-8 charset, and inline SVG favicon avoiding 401 favicon fetches. */
  public static final String DOC_HEAD_META =
      "\"><head><meta charset=\"UTF-8\">"
          + "<link rel=\"icon\" type=\"image/svg+xml\" href=\"data:image/svg+xml,%3Csvg xmlns='http://www.w3.org/2000/svg' viewBox='0 0 32 32'%3E%3Crect width='32' height='32' rx='8' fill='%2310b981'/%3E%3Ctext x='16' y='22' font-family='sans-serif' font-size='18' font-weight='bold' text-anchor='middle' fill='%23020617'%3EN%3C/text%3E%3C/svg%3E\">";

  /** Language dropdown opener with onchange handler. */
  public static final String LANG_SELECT_OPEN =
      "<select id=\"langSelector\" onchange=\"switchLanguage(this.value)\" aria-label=\"";

  /** Language dropdown inline style closer. */
  public static final String LANG_SELECT_STYLE =
      "\" style=\"background:#1e293b;color:#f8fafc;border:1px solid #334155;padding:0.45rem 0.75rem;border-radius:6px;font-size:0.85rem;font-weight:600;cursor:pointer;\">";

  /** Option opener prefix. */
  public static final String OPTION_VALUE_OPEN = "<option value=\"";

  /** Selected option marker. */
  public static final String OPTION_SELECTED = "\" selected>";

  /** Unselected option marker. */
  public static final String OPTION_UNSELECTED = "\">";

  /** Option closer tag. */
  public static final String OPTION_CLOSE = "</option>";

  /** Select closer tag. */
  public static final String SELECT_CLOSE = "</select>";

  /** Section H2 opener tag. */
  public static final String H2_SECTION_OPEN =
      "<h2 style=\"margin-top:0;font-size:1.5rem;font-weight:700;\">";

  /** Section H2 closer tag. */
  public static final String H2_CLOSE = "</h2>";

  /** Card endpoint badge opener. */
  public static final String CARD_BADGE_OPEN = "<span class=\"studio-card-badge\">";

  /** Card badge closer tag. */
  public static final String SPAN_CLOSE = "</span>";

  /** Secondary card action link mid segment routing through authenticated Studio runner. */
  public static final String LINK_SECONDARY_OPEN =
      "\" class=\"btn btn-secondary\" onclick=\"return executeStudioLink(event,this.getAttribute('href'));\">";

  /** Primary card action link mid segment routing through authenticated Studio runner. */
  public static final String LINK_PRIMARY_OPEN =
      "\" class=\"btn btn-primary\" onclick=\"return executeStudioLink(event,this.getAttribute('href'));\">";

  /** Anchor closer tag. */
  public static final String LINK_CLOSE = "</a>";

  /** Health URL suffix before class attribute. */
  public static final String HEALTH_SUFFIX = "/health";

  /** Tester H3 opener tag. */
  public static final String H3_TESTER_OPEN =
      "<h3 style=\"margin-top:0;font-size:1.2rem;font-weight:700;\">";

  /** Tester H3 closer tag. */
  public static final String H3_CLOSE = "</h3>";

  /** Tester paragraph opener tag. */
  public static final String P_DESC_OPEN = "<p style=\"font-size:0.85rem;color:#94a3b8;margin-bottom:1rem;\">";

  /** Paragraph closer tag. */
  public static final String P_CLOSE = "</p>";

  /** Generate JWT button opener tag. */
  public static final String BTN_JWT_OPEN =
      "<button id=\"btnGenJwt\" onclick=\"generateToken()\" class=\"btn btn-primary\" style=\"border:none;cursor:pointer;\">";

  /** Button closer tag. */
  public static final String BUTTON_CLOSE = "</button>";

  /** JWT input prefix up to placeholder. */
  public static final String INPUT_JWT_OPEN =
      "<input id=\"jwtTokenInput\" type=\"text\" dir=\"ltr\" placeholder=\"";

  /** JWT input closing suffix. */
  public static final String INPUT_JWT_CLOSE = "\" style=\"width:45%;\" />";

  /** Preset button HTML prefix (id + loadPreset call already encoded). */
  public static final String BTN_PRESET_PREFIX = "<button id=\"";

  /** Middle segment before class attribute. */
  public static final String BTN_PRESET_CLASS =
      "\" class=\"btn btn-secondary\" style=\"cursor:pointer;\">";

  /** Presets definition identifiers + onclick fragments. */
  public static final String PRESET_CUSTOMIZERS_ATTR =
      "presetCustomizers\" onclick=\"loadPreset('GET','/api/v1/system/customizers','')";

  /** Circuit breaker preset attribute fragment. */
  public static final String PRESET_CB_ATTR =
      "presetCircuitBreakers\" onclick=\"loadPreset('GET','/api/v1/system/resilience/circuit-breakers','')";

  /** Multi-DB health preset attribute fragment. */
  public static final String PRESET_DB_ATTR =
      "presetDbHealth\" onclick=\"loadPreset('GET','/api/v1/system/databases/health','')";

  /** Trace context preset attribute fragment. */
  public static final String PRESET_TRACE_ATTR =
      "presetTrace\" onclick=\"loadPreset('GET','/api/v1/system/trace-context','')";

  /** GraphQL SDL schema preset attribute fragment. */
  public static final String PRESET_GRAPHQL_ATTR =
      "presetGraphqlSchema\" onclick=\"loadPreset('GET','/api/v1/graphql/schema','')";

  /** List primary resource fallback preset attribute fragment. */
  public static final String PRESET_PRODUCTS_ATTR =
      "presetProducts\" onclick=\"loadPreset('GET','/api/v1/system/customizers','')";

  /** Create primary resource preset attribute fragment invoking quote-safe JS helper. */
  public static final String PRESET_CREATE_ATTR =
      "presetCreateProduct\" onclick=\"loadCreateProductPreset()";

  /** Policy summary fallback preset attribute fragment. */
  public static final String PRESET_POLICY_ATTR =
      "presetPolicy\" onclick=\"loadPreset('GET','/api/v1/system/customizers','')";

  /** Ordered preset button attribute fragments matching {@code DevStudioI18nConstant.PRESET_KEYS}. */
  public static final List<String> PRESET_ATTRS =
      List.of(
          PRESET_CUSTOMIZERS_ATTR,
          PRESET_CB_ATTR,
          PRESET_DB_ATTR,
          PRESET_TRACE_ATTR,
          PRESET_GRAPHQL_ATTR,
          PRESET_PRODUCTS_ATTR,
          PRESET_CREATE_ATTR,
          PRESET_POLICY_ATTR);

  /** URL input prefix up to placeholder. */
  public static final String INPUT_TEST_OPEN =
      "<input id=\"testInput\" type=\"text\" dir=\"ltr\" value=\"/api/v1/system/customizers\" placeholder=\"";

  /** URL input closing suffix. */
  public static final String INPUT_TEST_CLOSE = "\" />";

  /** Execute Query button opener. */
  public static final String BTN_EXECUTE_OPEN =
      "<button id=\"btnExecuteQuery\" onclick=\"runTest()\" class=\"btn btn-primary\" style=\"border:none;cursor:pointer;\">";

  /** Request body textarea opener up to placeholder. */
  public static final String TEXTAREA_BODY_OPEN =
      "<textarea id=\"testBody\" dir=\"ltr\" rows=\"3\" placeholder=\"";

  /** Request body textarea closer. */
  public static final String TEXTAREA_BODY_CLOSE =
      "\" style=\"width:100%;max-width:100%;box-sizing:border-box;background:#030712;border:1px solid #334155;color:#e2e8f0;padding:0.6rem;border-radius:6px;font-family:monospace;font-size:0.85rem;\"></textarea>";

  /** Output pre element opener with bidi plaintext and polite live-region announcements. */
  public static final String PRE_OUTPUT_OPEN =
      "<pre id=\"testOutput\" dir=\"auto\" aria-live=\"polite\">";

  /** Output pre element closer. */
  public static final String PRE_OUTPUT_CLOSE = "</pre>";

  /** HTML escape sequences for ampersand. */
  public static final String RAW_AMP = "&";

  /** HTML entity for ampersand. */
  public static final String ESC_AMP = "&amp;";

  /** HTML raw less-than symbol. */
  public static final String RAW_LT = "<";

  /** HTML entity for less-than symbol. */
  public static final String ESC_LT = "&lt;";

  /** HTML raw greater-than symbol. */
  public static final String RAW_GT = ">";

  /** HTML entity for greater-than symbol. */
  public static final String ESC_GT = "&gt;";

  /** HTML raw double quote. */
  public static final String RAW_QUOT = "\"";

  /** HTML entity for double quote. */
  public static final String ESC_QUOT = "&quot;";

  /** JavaScript single backslash. */
  public static final String RAW_BACKSLASH = "\\";

  /** Escaped JavaScript double backslash. */
  public static final String ESC_BACKSLASH = "\\\\";

  /** JavaScript single quote. */
  public static final String RAW_APOS = "'";

  /** Escaped JavaScript single quote. */
  public static final String ESC_APOS = "\\'";

  /** JavaScript newline character. */
  public static final String RAW_NEWLINE = "\n";

  /** JavaScript escaped newline. */
  public static final String ESC_NEWLINE = "\\n";

  /** Opening HTML markup for Developer Studio i18n telemetry diagnostics strip. */
  public static final String DIAG_BAR_OPEN =
      "<div id=\"studioI18nDiagBar\" style=\"margin-bottom:0.85rem;padding:0.55rem 0.9rem;border-radius:8px;border:1px solid #334155;background:#0f172a;font-size:0.82rem;color:#94a3b8;display:flex;flex-wrap:wrap;gap:0.75rem;align-items:center;\">";

  /** Active locale badge prefix inside Studio i18n diagnostics strip. */
  public static final String DIAG_BAR_LOCALE_PREFIX = "<span>";

  /** Mid markup separating localized label and value badge. */
  public static final String DIAG_BAR_LABEL_VALUE_OPEN = ": <strong class=\"studio-diag-locale\">";

  /** Direction badge mid markup inside Studio i18n diagnostics strip. */
  public static final String DIAG_BAR_DIR_PREFIX = "</strong></span><span>";

  /** Direction value opener inside Studio i18n diagnostics strip. */
  public static final String DIAG_BAR_DIR_VALUE_OPEN = ": <strong class=\"studio-diag-dir\">";

  /** Supported locales badge suffix inside Studio i18n diagnostics strip. */
  public static final String DIAG_BAR_LOCALES_VALUE = ": <strong class=\"studio-diag-count\">20</strong></span>";

  /** Zero missing keys indicator markup inside Studio i18n diagnostics strip. */
  public static final String DIAG_BAR_MISSING_ZERO_OPEN =
      "<span class=\"studio-ok\">";

  /** Zero missing keys strong value closer. */
  public static final String DIAG_BAR_MISSING_ZERO_CLOSE = ": <strong>0</strong></span>";

  /** Missing translation keys warning prefix inside Studio i18n diagnostics strip. */
  public static final String DIAG_BAR_MISSING_WARN_PREFIX =
      "<span class=\"studio-warn\">";

  /** Missing translation keys warning separator inside Studio i18n diagnostics strip. */
  public static final String DIAG_BAR_MISSING_WARN_OPEN_COUNT = " (";

  /** Missing translation keys warning mid markup before code list. */
  public static final String DIAG_BAR_MISSING_WARN_MID = "): <code dir=\"ltr\">";

  /** Copy Token button HTML fragment using 44px touch target. */
  public static final String BTN_COPY_TOKEN_OPEN =
      "<button id=\"btnCopyToken\" type=\"button\" onclick=\"copyToken()\" class=\"btn btn-secondary studio-touch\">";

  /** Copy cURL button HTML fragment using 44px touch target. */
  public static final String BTN_COPY_CURL_OPEN =
      "<button id=\"btnCopyCurl\" type=\"button\" onclick=\"copyCurl()\" class=\"btn btn-secondary studio-touch\">";

  /** Eject Code card link path prefix matching {@code DevEjectionController}. */
  public static final String PATH_EJECT_PREFIX = "/system/studio/eject?target=";

  /** Warning-styled secondary card action link class for Eject Code button. */
  public static final String LINK_WARN_OPEN =
      "\" class=\"btn btn-secondary studio-warn-btn\" onclick=\"return executeStudioLink(event,this.getAttribute('href'));\">";

  /** Accessible label attribute prefix. */
  public static final String ATTR_ARIA_LABEL_OPEN = " aria-label=\"";

  /** Accessible label attribute closing quote. */
  public static final String ATTR_ARIA_LABEL_CLOSE = "\"";

  /** Stitch-verified WCAG 2.2 AA responsive, dual-theme, focus-visible, skip-link, and 44px CSS. */
  public static final String CSS_WCAG_RESPONSIVE_OVERRIDE =
      ".skip-link{position:fixed;top:-120px;inset-inline-start:0.75rem;z-index:9999;background:#0369a1;color:#ffffff;padding:0.65rem 1rem;border-radius:6px;font-weight:700;text-decoration:none;}"
          + ".skip-link:focus{top:0.75rem;outline:2px solid #ffffff;outline-offset:2px;}"
          + ".btn,button,select,input,textarea{min-height:44px;box-sizing:border-box;}"
          + "a:focus-visible,button:focus-visible,input:focus-visible,select:focus-visible,textarea:focus-visible{outline:2px solid #38bdf8;outline-offset:2px;}"
          + ".btn-primary{background:#047857 !important;color:#ffffff !important;}"
          + ".btn-primary:hover{background:#065f46 !important;}"
          + ".studio-touch{min-width:44px;min-height:44px;}"
          + ".studio-card-title{font-weight:700;font-size:1.1rem;color:#ffffff;}"
          + ".studio-tagline{font-size:0.8rem;color:#94a3b8;}"
          + ".studio-card-badge{font-size:0.75rem;font-family:monospace;color:#34d399;background:rgba(16,185,129,0.14);padding:0.2rem 0.5rem;border-radius:4px;}"
          + ".studio-card-path{font-family:monospace;font-size:0.8rem;color:#94a3b8;margin-bottom:0.85rem;}"
          + ".studio-entity-count{font-size:0.82rem;font-family:monospace;color:#38bdf8;background:rgba(56,189,248,0.12);padding:0.18rem 0.55rem;border-radius:999px;vertical-align:middle;}"
          + ".studio-jwt-status{font-size:0.8rem;color:#34d399;align-self:center;}"
          + ".studio-copy-toast{font-size:0.8rem;font-weight:600;color:#38bdf8;align-self:center;min-height:1.1rem;}"
          + ".studio-copy-toast.is-error{color:#fca5a5;}"
          + ".studio-diag-locale{color:#38bdf8;}"
          + ".studio-diag-dir{color:#a78bfa;}"
          + ".studio-diag-count{color:#4ade80;}"
          + ".studio-ok{color:#4ade80;}"
          + ".studio-warn{color:#fbbf24;}"
          + ".studio-warn-btn{border-color:#92400e;color:#fbbf24;}"
          + ".navbar,.panel-title{flex-wrap:wrap;gap:0.75rem;}"
          + "#testBody{width:100%;max-width:100%;box-sizing:border-box;}"
          + "#testOutput{unicode-bidi:plaintext;text-align:start;font-family:monospace;overflow-x:auto;box-shadow:inset -12px 0 12px -12px rgba(15,23,42,0.55);}"
          + "@media (prefers-reduced-motion:reduce){*,*::before,*::after{animation-duration:0.01ms !important;animation-iteration-count:1 !important;transition-duration:0.01ms !important;scroll-behavior:auto !important;}}"
          + "@media (max-width:640px){.navbar{flex-direction:column;gap:0.75rem;align-items:stretch;}.grid{grid-template-columns:1fr;}#jwtTokenInput{width:100% !important;}}"
          + "@media (prefers-color-scheme:light){body{background:#f6f7fb;color:#0f172a;}.navbar,.card,.tester-box,#studioI18nDiagBar{background:#ffffff !important;color:#0f172a !important;border-color:#64748b !important;}a:focus-visible,button:focus-visible,input:focus-visible,select:focus-visible,textarea:focus-visible{outline:2px solid #0369a1;outline-offset:2px;}.btn-primary{background:#af0051 !important;color:#ffffff !important;}.btn-secondary{background:#f1f5f9 !important;color:#0f172a !important;border-color:#64748b !important;}.badge-online{color:#166534 !important;background:rgba(22,101,52,0.10) !important;border-color:rgba(22,101,52,0.35) !important;}.studio-card-title{color:#0f172a;}.studio-tagline{color:#334155;}.studio-card-badge{color:#166534;background:rgba(22,101,52,0.10);}.studio-card-path{color:#334155;}.studio-entity-count{color:#0369a1;background:rgba(3,105,161,0.10);}.studio-jwt-status,.studio-diag-count,.studio-ok{color:#166534;}.studio-copy-toast{color:#0369a1;}.studio-copy-toast.is-error{color:#991b1b;}.studio-diag-locale{color:#0369a1;}.studio-diag-dir{color:#6d28d9;}.studio-warn,.studio-warn-btn{color:#92400e;border-color:#92400e;}pre,#testOutput,textarea,input,select{background:#f8fafc !important;color:#0f172a !important;border-color:#64748b !important;}p{color:#334155 !important;}}";

  /** Dynamic section count badge opener inside Studio controllers heading. */
  public static final String SECTION_COUNT_BADGE_OPEN =
      " <span id=\"studioEntityCount\" dir=\"ltr\" class=\"studio-entity-count\">";

  /** Controller route monospace path div enforcing LTR isolation in RTL locales. */
  public static final String CARD_PATH_OPEN = "<div dir=\"ltr\" class=\"studio-card-path\">";

  /** Skip-to-main-content keyboard navigation link preceding Studio navbar. */
  public static final String SKIP_TO_MAIN_LINK =
      "<a href=\"#main-content\" class=\"skip-link\">Skip to main content</a>";

  /** Dedicated inline copy-feedback live region separate from {@code #jwtStatusBadge}. */
  public static final String COPY_TOAST_SPAN =
      "<span id=\"studioCopyToast\" role=\"status\" aria-live=\"polite\" class=\"studio-copy-toast\"></span>";

  /** Main landmark opening tag replacing generic container div. */
  public static final String TAG_MAIN_OPEN = "<main id=\"main-content\" class=\"container\">";

  /** Main landmark closing tag. */
  public static final String TAG_MAIN_CLOSE = "</main>";

  /** Endpoint suffix for human-policy summary dynamic preset URL. */
  public static final String POLICY_SUMMARY_SUFFIX = "/policy-summary";

  /** Button ID for List Primary Resource preset. */
  public static final String PRESET_PRODUCTS_ID = "presetProducts";

  /** Button ID for Human Policy Summary preset. */
  public static final String PRESET_POLICY_ID = "presetPolicy";

  /** Preset button onclick GET invocation prefix. */
  public static final String PRESET_ONCLICK_GET_PREFIX = "\" onclick=\"loadPreset('GET','";

  /** Preset button onclick GET invocation suffix. */
  public static final String PRESET_ONCLICK_GET_SUFFIX = "','')";

  /** CSS rule isolating inline code elements left-to-right across RTL Studio languages. */
  public static final String CSS_CODE_LTR = "code{direction:ltr;unicode-bidi:isolate;}";

  /** Missing translation keys warning closing tag inside Studio i18n diagnostics strip. */
  public static final String DIAG_BAR_MISSING_WARN_CLOSE = "</code></span>";

  /** Separator used between missing i18n keys rendered in diagnostics strip. */
  public static final String DIAG_BAR_COMMA_SPACE = ", ";

  /** Escaped single quote HTML entity neutralizing single-quoted attribute breakout. */
  public static final String ESC_HTML_APOS = "&#39;";

  /** Carriage return raw character neutralized inside JS literals. */
  public static final String RAW_CR = "\r";

  /** Escaped carriage return sequence inside JS single-quoted string literals. */
  public static final String ESC_CR = "\\r";

  /** Escaped double quote inside JS single-quoted string literals. */
  public static final String ESC_JS_QUOT = "\\\"";

  /** Unicode-escaped less-than inside inline script blocks preventing script tag breakout. */
  public static final String ESC_JS_LT = "\\u003c";

  /** Unicode-escaped greater-than inside inline script blocks preventing script tag breakout. */
  public static final String ESC_JS_GT = "\\u003e";

  /** Unicode-escaped ampersand inside inline script blocks. */
  public static final String ESC_JS_AMP = "\\u0026";

  /** Closing HTML div for Developer Studio i18n telemetry diagnostics strip. */
  public static final String DIAG_BAR_CLOSE = "</div>";

  /** Opening HTML div token replaced with semantic header element in navbar rendering. */
  public static final String TAG_DIV_OPEN_SPACE = "<div ";

  /** Semantic HTML header opening token replacing generic div wrapper. */
  public static final String TAG_HEADER_OPEN_SPACE = "<header ";

  /** Semantic HTML header closing tag. */
  public static final String TAG_HEADER_CLOSE = "</header>";

  /** Target blank attribute token replaced with noopener noreferrer hardening. */
  public static final String ATTR_TARGET_BLANK = "target=\"_blank\"";

  /** Hardened target blank attribute preventing reverse tabnabbing. */
  public static final String ATTR_TARGET_BLANK_SAFE =
      "target=\"_blank\" rel=\"noopener noreferrer\"";

  /** Unicode line separator neutralized inside inline JS single-quoted string literals. */
  public static final String RAW_LINE_SEPARATOR = "\u2028";

  /** Escaped Unicode line separator inside inline JS literals. */
  public static final String ESC_LINE_SEPARATOR = "\\u2028";

  /** Unicode paragraph separator neutralized inside inline JS single-quoted string literals. */
  public static final String RAW_PARAGRAPH_SEPARATOR = "\u2029";

  /** Escaped Unicode paragraph separator inside inline JS literals. */
  public static final String ESC_PARAGRAPH_SEPARATOR = "\\u2029";

  /** Select element id token replaced with accessible aria-label markup. */
  public static final String ATTR_HTTP_METHOD_SELECT_ID = "id=\"httpMethodSelect\"";

  /** Select element id prefix with aria-label opener. */
  public static final String ATTR_HTTP_METHOD_SELECT_ARIA_PREFIX =
      "id=\"httpMethodSelect\" aria-label=\"";
}

