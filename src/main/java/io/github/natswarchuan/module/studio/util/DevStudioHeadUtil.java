package io.github.natswarchuan.module.studio.util;

import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.common.constant.I18nContextConstant;
import io.github.natswarchuan.module.studio.constant.DevStudioConstant;
import io.github.natswarchuan.module.studio.constant.DevStudioHtmlMarkupConstant;
import io.github.natswarchuan.module.studio.constant.DevStudioI18nConstant;
import java.util.Objects;

/**
 * Pure Java HTML document head, dark stylesheet, escaping, and language selector utility for
 * Developer Live Studio.
 *
 * @author NatswarChuan
 * @version 0.0.1
 * @since 2026-11-15
 */
public final class DevStudioHeadUtil {

  private DevStudioHeadUtil() {
    throw new UnsupportedOperationException(CommonConstant.MSG_UTILITY_CLASS);
  }

  /**
   * Determines HTML reading direction ({@code rtl} vs {@code ltr}) for the selected language.
   *
   * @param langTag normalized language tag
   * @return {@code rtl} for Arabic/Urdu/Persian, {@code ltr} otherwise
   */
  public static String resolveDirection(final String langTag) {
    if (Objects.isNull(langTag)) {
      return I18nContextConstant.DIR_LTR;
    }
    if (I18nContextConstant.RTL_LANGUAGES.contains(langTag)) {
      return I18nContextConstant.DIR_RTL;
    }
    return I18nContextConstant.DIR_LTR;
  }

  /**
   * Escapes special HTML characters to prevent markup injection from dynamic labels or messages.
   *
   * @param raw untrusted or localized text
   * @return HTML-escaped string
   */
  public static String escapeHtml(final String raw) {
    if (Objects.isNull(raw)) {
      return CommonConstant.EMPTY_STRING;
    }
    return raw
        .replace(DevStudioHtmlMarkupConstant.RAW_AMP, DevStudioHtmlMarkupConstant.ESC_AMP)
        .replace(DevStudioHtmlMarkupConstant.RAW_LT, DevStudioHtmlMarkupConstant.ESC_LT)
        .replace(DevStudioHtmlMarkupConstant.RAW_GT, DevStudioHtmlMarkupConstant.ESC_GT)
        .replace(DevStudioHtmlMarkupConstant.RAW_QUOT, DevStudioHtmlMarkupConstant.ESC_QUOT)
        .replace(DevStudioHtmlMarkupConstant.RAW_APOS, DevStudioHtmlMarkupConstant.ESC_HTML_APOS);
  }

  /**
   * Escapes strings embedded inside single-quoted JavaScript literals.
   *
   * @param raw localized text
   * @return JS-safe single-quoted literal body
   */
  public static String escapeJsSingleQuote(final String raw) {
    if (Objects.isNull(raw)) {
      return CommonConstant.EMPTY_STRING;
    }
    return raw
        .replace(
            DevStudioHtmlMarkupConstant.RAW_BACKSLASH, DevStudioHtmlMarkupConstant.ESC_BACKSLASH)
        .replace(DevStudioHtmlMarkupConstant.RAW_APOS, DevStudioHtmlMarkupConstant.ESC_APOS)
        .replace(DevStudioHtmlMarkupConstant.RAW_QUOT, DevStudioHtmlMarkupConstant.ESC_JS_QUOT)
        .replace(DevStudioHtmlMarkupConstant.RAW_CR, DevStudioHtmlMarkupConstant.ESC_CR)
        .replace(DevStudioHtmlMarkupConstant.RAW_NEWLINE, DevStudioHtmlMarkupConstant.ESC_NEWLINE)
        .replace(DevStudioHtmlMarkupConstant.RAW_LT, DevStudioHtmlMarkupConstant.ESC_JS_LT)
        .replace(DevStudioHtmlMarkupConstant.RAW_GT, DevStudioHtmlMarkupConstant.ESC_JS_GT)
        .replace(DevStudioHtmlMarkupConstant.RAW_AMP, DevStudioHtmlMarkupConstant.ESC_JS_AMP)
        .replace(
            DevStudioHtmlMarkupConstant.RAW_LINE_SEPARATOR,
            DevStudioHtmlMarkupConstant.ESC_LINE_SEPARATOR)
        .replace(
            DevStudioHtmlMarkupConstant.RAW_PARAGRAPH_SEPARATOR,
            DevStudioHtmlMarkupConstant.ESC_PARAGRAPH_SEPARATOR);
  }

  /**
   * Appends localized HTML document head and dark-mode CSS styles.
   *
   * @param sb destination buffer
   * @param langTag active language code
   * @param title localized page title
   */
  public static void appendDocumentHead(
      final StringBuilder sb, final String langTag, final String title) {
    sb.append(DevStudioHtmlMarkupConstant.DOC_HTML_LANG_OPEN).append(escapeHtml(langTag));
    sb.append(DevStudioHtmlMarkupConstant.DOC_DIR_OPEN).append(resolveDirection(langTag));
    sb.append(DevStudioHtmlMarkupConstant.DOC_HEAD_META);
    sb.append(CommonConstant.STR_META_NAME_VIEWPORT_CONTENT_WIDTH_DEV);
    sb.append(CommonConstant.STR_TITLE)
        .append(escapeHtml(title))
        .append(CommonConstant.STR_TITLE_2);
    appendInlineStyles(sb);
  }

  /**
   * Appends standard Studio dark-theme CSS stylesheet block.
   *
   * @param sb destination buffer
   */
  public static void appendInlineStyles(final StringBuilder sb) {
    sb.append(CommonConstant.STR_STYLE);
    sb.append(CommonConstant.STR_BODY_MARGIN_0_PADDING_0_BACKGROUND_0)
        .append(DevStudioConstant.CSS_FONT_FAMILY)
        .append(CommonConstant.STR_SYMBOL_24);
    sb.append(CommonConstant.STR_NAVBAR_BACKGROUND_0F172A_BORDER_BOTT);
    sb.append(CommonConstant.STR_BRAND_DISPLAY_FLEX_ALIGN_ITEMS_CENTE);
    sb.append(CommonConstant.STR_LOGO_BACKGROUND_LINEAR_GRADIENT_135D);
    sb.append(CommonConstant.STR_BADGE_ONLINE_BACKGROUND_RGBA_16_185);
    sb.append(CommonConstant.STR_CONTAINER_MAX_WIDTH_1200PX_MARGIN_2R);
    sb.append(CommonConstant.STR_GRID_DISPLAY_GRID_GRID_TEMPLATE_COLU);
    sb.append(CommonConstant.STR_CARD_BACKGROUND_0F172A_BORDER_1PX_SO);
    sb.append(CommonConstant.STR_CARD_HOVER_BORDER_COLOR_10B981);
    sb.append(CommonConstant.STR_BTN_DISPLAY_INLINE_FLEX_ALIGN_ITEMS);
    sb.append(CommonConstant.STR_BTN_PRIMARY_BACKGROUND_10B981_COLOR);
    sb.append(CommonConstant.STR_BTN_SECONDARY_BACKGROUND_1E293B_COLO);
    sb.append(CommonConstant.STR_TESTER_BOX_BACKGROUND_0F172A_BORDER);
    sb.append(CommonConstant.STR_PRE_BACKGROUND_030712_PADDING_1REM_B);
    sb.append(CommonConstant.STR_INPUT_BACKGROUND_030712_BORDER_1PX_S);
    sb.append(DevStudioHtmlMarkupConstant.CSS_CODE_LTR);
    sb.append(DevStudioHtmlMarkupConstant.CSS_WCAG_RESPONSIVE_OVERRIDE);
    sb.append(CommonConstant.STR_STYLE_HEAD);
  }

  /**
   * Appends navbar heading and subtitle block safely escaped for HTML output.
   *
   * @param sb destination buffer
   * @param title localized studio title
   * @param tagline localized studio subtitle
   */
  public static void appendNavbarTitle(
      final StringBuilder sb, final String title, final String tagline) {
    sb.append(CommonConstant.STR_DIV);
    sb.append(CommonConstant.STR_DIV_STYLE_FONT_WEIGHT_700_FONT_SIZE)
        .append(escapeHtml(title))
        .append(CommonConstant.STR_DIV_2);
    sb.append(CommonConstant.STR_DIV_STYLE_FONT_SIZE_0_8REM_COLOR_94A)
        .append(escapeHtml(tagline))
        .append(CommonConstant.STR_DIV_2);
    sb.append(CommonConstant.STR_DIV_DIV);
  }

  /**
   * Appends interactive 20-language selector dropdown to the navbar.
   *
   * @param sb destination buffer
   * @param activeLang active ISO language code
   * @param ariaLabel localized accessibility label
   */
  public static void appendLanguageSelector(
      final StringBuilder sb, final String activeLang, final String ariaLabel) {
    sb.append(DevStudioHtmlMarkupConstant.LANG_SELECT_OPEN)
        .append(escapeHtml(ariaLabel))
        .append(DevStudioHtmlMarkupConstant.LANG_SELECT_STYLE);
    final int count = DevStudioI18nConstant.STUDIO_LANG_CODES.size();
    for (int idx = CommonConstant.ZERO; idx < count; idx++) {
      appendLanguageOption(sb, idx, activeLang);
    }
    sb.append(DevStudioHtmlMarkupConstant.SELECT_CLOSE);
  }

  /**
   * Appends a single localized option inside the Studio language selector.
   *
   * @param sb destination buffer
   * @param index language list index
   * @param activeLang active ISO language code
   */
  public static void appendLanguageOption(
      final StringBuilder sb, final int index, final String activeLang) {
    final String code = DevStudioI18nConstant.STUDIO_LANG_CODES.get(index);
    final String label = DevStudioI18nConstant.STUDIO_LANG_LABELS.get(index);
    sb.append(DevStudioHtmlMarkupConstant.OPTION_VALUE_OPEN).append(escapeHtml(code));
    if (code.equals(activeLang)) {
      sb.append(DevStudioHtmlMarkupConstant.OPTION_SELECTED);
    } else {
      sb.append(DevStudioHtmlMarkupConstant.OPTION_UNSELECTED);
    }
    sb.append(escapeHtml(label)).append(DevStudioHtmlMarkupConstant.OPTION_CLOSE);
  }
}

