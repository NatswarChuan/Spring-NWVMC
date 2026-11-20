package io.github.natswarchuan.module.studio.util;

import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.common.constant.I18nConstant;
import io.github.natswarchuan.common.helper.MessageHelper;
import io.github.natswarchuan.module.schema.constant.SchemaConstant;
import io.github.natswarchuan.module.studio.constant.DevStudioHtmlMarkupConstant;
import io.github.natswarchuan.module.studio.constant.DevStudioI18nConstant;
import io.github.natswarchuan.module.studio.constant.DevStudioScriptConstant;
import java.util.Iterator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;

/**
 * Pure Java card, preset button, and script rendering utility supporting multilingual Developer
 * Live Studio markup generation.
 *
 * @author NatswarChuan
 * @version 0.0.1
 * @since 2026-11-15
 */
public final class DevStudioTemplateUtil {

  private DevStudioTemplateUtil() {
    throw new UnsupportedOperationException(CommonConstant.MSG_UTILITY_CLASS);
  }

  /**
   * Resolves a localized Studio message or falls back cleanly to its English default.
   *
   * @param helper active message helper
   * @param key i18n bundle key
   * @param fallback default English string
   * @return resolved localized text
   */
  public static String msg(
      final MessageHelper helper, final String key, final String fallback) {
    if (Objects.isNull(helper)) {
      return fallback;
    }
    return helper.getMessageOrDefault(key, new String[CommonConstant.ZERO], fallback);
  }

  /**
   * Resolves the normalized active language code from {@link MessageHelper} matching the 20 Studio
   * locales.
   *
   * @param helper active message helper
   * @return matched BCP-47 short tag such as {@code en} or {@code vi}
   */
  public static String resolveActiveLanguageTag(final MessageHelper helper) {
    if (Objects.isNull(helper)) {
      return I18nConstant.DEFAULT_LOCALE_TAG;
    }
    final Locale locale = helper.getLocale();
    if (Objects.isNull(locale)) {
      return I18nConstant.DEFAULT_LOCALE_TAG;
    }
    final String lang = locale.getLanguage();
    if (Objects.isNull(lang)) {
      return I18nConstant.DEFAULT_LOCALE_TAG;
    }
    if (lang.isBlank()) {
      return I18nConstant.DEFAULT_LOCALE_TAG;
    }
    if (DevStudioI18nConstant.STUDIO_LANG_CODES.contains(lang.toLowerCase(Locale.ROOT))) {
      return lang.toLowerCase(Locale.ROOT);
    }
    return I18nConstant.DEFAULT_LOCALE_TAG;
  }

  /**
   * Builds the localized label list for controller cards from active i18n bundles.
   *
   * @param helper active message helper
   * @return ordered list [badge, query, health, typescript, json]
   */
  public static List<String> buildCardLabels(final MessageHelper helper) {
    return List.of(
        msg(helper, DevStudioI18nConstant.KEY_CARD_BADGE, DevStudioI18nConstant.DEF_CARD_BADGE),
        msg(helper, DevStudioI18nConstant.KEY_CARD_QUERY, DevStudioI18nConstant.DEF_CARD_QUERY),
        msg(helper, DevStudioI18nConstant.KEY_CARD_HEALTH, DevStudioI18nConstant.DEF_CARD_HEALTH),
        msg(helper, DevStudioI18nConstant.KEY_CARD_TS, DevStudioI18nConstant.DEF_CARD_TS),
        msg(helper, DevStudioI18nConstant.KEY_CARD_JSON, DevStudioI18nConstant.DEF_CARD_JSON),
        msg(helper, DevStudioI18nConstant.KEY_CARD_ZOD, DevStudioI18nConstant.DEF_CARD_ZOD),
        msg(helper, DevStudioI18nConstant.KEY_CARD_CLIENT, DevStudioI18nConstant.DEF_CARD_CLIENT));
  }

  /**
   * Builds the localized JS status strings list from active i18n bundles.
   *
   * @param helper active message helper
   * @return ordered list of localized runtime status strings
   */
  public static List<String> buildJsMessages(final MessageHelper helper) {
    return List.of(
        msg(
            helper,
            DevStudioI18nConstant.KEY_JS_GENERATING,
            DevStudioI18nConstant.DEF_JS_GENERATING),
        msg(
            helper,
            DevStudioI18nConstant.KEY_JS_JWT_ACTIVE,
            DevStudioI18nConstant.DEF_JS_JWT_ACTIVE),
        msg(
            helper,
            DevStudioI18nConstant.KEY_JS_JWT_BANNER,
            DevStudioI18nConstant.DEF_JS_JWT_BANNER),
        msg(
            helper,
            DevStudioI18nConstant.KEY_JS_TOKEN_ERROR,
            DevStudioI18nConstant.DEF_JS_TOKEN_ERROR),
        msg(helper, DevStudioI18nConstant.KEY_JS_EXECUTING, DevStudioI18nConstant.DEF_JS_EXECUTING),
        msg(helper, DevStudioI18nConstant.KEY_JS_ERROR, DevStudioI18nConstant.DEF_JS_ERROR));
  }

  /**
   * Appends an auto-API controller summary card using localized button and badge labels.
   *
   * @param sb destination buffer
   * @param entry path-to-entity map entry
   * @param cardLabels ordered list [badge, queryPage, healthCheck, typescript, jsonSchema]
   */
  public static void appendControllerCard(
      final StringBuilder sb, final Map.Entry<String, String> entry, final List<String> cardLabels) {
    final String path = entry.getKey();
    final String entityName = entry.getValue();
    final Iterator<String> labels = cardLabels.iterator();
    sb.append(CommonConstant.STR_DIV_CLASS_CARD);
    sb.append(CommonConstant.STR_DIV_STYLE_DISPLAY_FLEX_JUSTIFY_CONTE);
    sb.append(CommonConstant.STR_SPAN_STYLE_FONT_WEIGHT_700_FONT_SIZE)
        .append(DevStudioHeadUtil.escapeHtml(entityName))
        .append(CommonConstant.STR_SPAN);
    sb.append(DevStudioHtmlMarkupConstant.CARD_BADGE_OPEN)
        .append(DevStudioHeadUtil.escapeHtml(nextText(labels)))
        .append(DevStudioHtmlMarkupConstant.SPAN_CLOSE)
        .append(CommonConstant.STR_DIV_2);
    sb.append(CommonConstant.STR_DIV_STYLE_FONT_FAMILY_MONOSPACE_FONT)
        .append(DevStudioHeadUtil.escapeHtml(path))
        .append(CommonConstant.STR_DIV_2);
    sb.append(CommonConstant.STR_DIV_STYLE_DISPLAY_FLEX_FLEX_WRAP_WRA);
    appendCardLink(sb, path, nextText(labels));
    appendCardLink(sb, path + DevStudioHtmlMarkupConstant.HEALTH_SUFFIX, nextText(labels));
    appendPrimaryCardLink(sb, path + SchemaConstant.PATH_SCHEMA_TYPESCRIPT, nextText(labels));
    appendCardLink(sb, path + SchemaConstant.PATH_SCHEMA_JSON, nextText(labels));
    appendCardLink(sb, path + SchemaConstant.PATH_SCHEMA_ZOD, nextText(labels));
    appendCardLink(sb, path + SchemaConstant.PATH_SCHEMA_CLIENT, nextText(labels));
    sb.append(CommonConstant.STR_DIV_2).append(CommonConstant.STR_DIV_2);
  }

  /**
   * Appends a secondary target-blank link button on a controller card.
   *
   * @param sb destination buffer
   * @param href target URL
   * @param label localized link label
   */
  public static void appendCardLink(
      final StringBuilder sb, final String href, final String label) {
    sb.append(CommonConstant.STR_A_HREF)
        .append(DevStudioHeadUtil.escapeHtml(href))
        .append(DevStudioHtmlMarkupConstant.LINK_SECONDARY_OPEN)
        .append(DevStudioHeadUtil.escapeHtml(label))
        .append(DevStudioHtmlMarkupConstant.LINK_CLOSE);
  }

  /**
   * Appends a primary target-blank link button on a controller card.
   *
   * @param sb destination buffer
   * @param href target URL
   * @param label localized link label
   */
  public static void appendPrimaryCardLink(
      final StringBuilder sb, final String href, final String label) {
    sb.append(CommonConstant.STR_A_HREF)
        .append(DevStudioHeadUtil.escapeHtml(href))
        .append(DevStudioHtmlMarkupConstant.LINK_PRIMARY_OPEN)
        .append(DevStudioHeadUtil.escapeHtml(label))
        .append(DevStudioHtmlMarkupConstant.LINK_CLOSE);
  }

  /**
   * Renders all quick-launch Studio preset buttons iteratively using localized captions.
   *
   * @param sb destination buffer
   * @param messageHelper active i18n message helper
   */
  public static void appendAllPresetButtons(
      final StringBuilder sb, final MessageHelper messageHelper) {
    final int count = DevStudioHtmlMarkupConstant.PRESET_ATTRS.size();
    for (int idx = CommonConstant.ZERO; idx < count; idx++) {
      final String attr = DevStudioHtmlMarkupConstant.PRESET_ATTRS.get(idx);
      final String key = DevStudioI18nConstant.PRESET_KEYS.get(idx);
      final String fallback = DevStudioI18nConstant.PRESET_DEFAULTS.get(idx);
      appendPresetButton(sb, attr, msg(messageHelper, key, fallback));
    }
  }

  /**
   * Appends a preset tester button with preserved ID/onclick action and localized label.
   *
   * @param sb destination buffer
   * @param idAndOnclickAttr element ID plus onclick invocation fragment
   * @param label localized button label
   */
  public static void appendPresetButton(
      final StringBuilder sb, final String idAndOnclickAttr, final String label) {
    sb.append(DevStudioHtmlMarkupConstant.BTN_PRESET_PREFIX)
        .append(idAndOnclickAttr)
        .append(DevStudioHtmlMarkupConstant.BTN_PRESET_CLASS)
        .append(DevStudioHeadUtil.escapeHtml(label))
        .append(DevStudioHtmlMarkupConstant.BUTTON_CLOSE);
  }

  /**
   * Appends localized JavaScript configuration variables and browser interaction handlers.
   *
   * @param sb destination buffer
   * @param activeLang active BCP-47 language code
   * @param jsMsgs ordered list [generating, jwtActive, jwtBanner, tokenError, executing, error]
   */
  public static void appendScriptGlobalsAndHandlers(
      final StringBuilder sb, final String activeLang, final List<String> jsMsgs) {
    final Iterator<String> it = jsMsgs.iterator();
    sb.append(CommonConstant.STR_SCRIPT);
    sb.append(DevStudioScriptConstant.JS_GLOBALS_PREFIX)
        .append(DevStudioHeadUtil.escapeJsSingleQuote(activeLang))
        .append(DevStudioScriptConstant.JS_GLOBAL_GENERATING)
        .append(DevStudioHeadUtil.escapeJsSingleQuote(nextText(it)))
        .append(DevStudioScriptConstant.JS_GLOBAL_JWT_ACTIVE)
        .append(DevStudioHeadUtil.escapeJsSingleQuote(nextText(it)))
        .append(DevStudioScriptConstant.JS_GLOBAL_JWT_BANNER)
        .append(DevStudioHeadUtil.escapeJsSingleQuote(nextText(it)))
        .append(DevStudioScriptConstant.JS_GLOBAL_TOKEN_ERR)
        .append(DevStudioHeadUtil.escapeJsSingleQuote(nextText(it)))
        .append(DevStudioScriptConstant.JS_GLOBAL_EXECUTING)
        .append(DevStudioHeadUtil.escapeJsSingleQuote(nextText(it)))
        .append(DevStudioScriptConstant.JS_GLOBAL_ERROR)
        .append(DevStudioHeadUtil.escapeJsSingleQuote(nextText(it)))
        .append(DevStudioScriptConstant.JS_GLOBAL_END);
    sb.append(DevStudioScriptConstant.JS_SWITCH_LANGUAGE);
    sb.append(DevStudioScriptConstant.JS_INTERACTIVE_FUNCTIONS);
    sb.append(CommonConstant.STR_SCRIPT_2);
  }

  /**
   * Safely consumes the next element from a label iterator, returning empty string if exhausted.
   *
   * @param iterator label iterator
   * @return next string or empty string
   */
  public static String nextText(final Iterator<String> iterator) {
    if (Objects.isNull(iterator)) {
      return CommonConstant.EMPTY_STRING;
    }
    if (!iterator.hasNext()) {
      return CommonConstant.EMPTY_STRING;
    }
    return iterator.next();
  }
}
