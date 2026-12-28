package io.github.natswarchuan.module.studio.util;

import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.common.constant.I18nConstant;
import io.github.natswarchuan.common.helper.MessageHelper;
import io.github.natswarchuan.module.schema.constant.SchemaConstant;
import io.github.natswarchuan.module.studio.constant.DevStudioHtmlMarkupConstant;
import io.github.natswarchuan.module.studio.constant.DevStudioI18nConstant;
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
 * @version 0.1.2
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
   * @param fallback default English text
   * @return resolved message string
   */
  public static String msg(final MessageHelper helper, final String key, final String fallback) {
    if (Objects.isNull(helper)) {
      return fallback;
    }
    return helper.getMessageOrDefault(key, new String[CommonConstant.ZERO], fallback);
  }

  /**
   * Formats card endpoint badge label substituting the framework endpoint count argument.
   *
   * @param helper active message helper
   * @return formatted endpoint count badge label
   */
  public static String formatCardBadge(final MessageHelper helper) {
    return formatCardBadge(helper, null);
  }

  /** Formats card endpoint badge using discovered OpenAPI route count for {@code basePath}. */
  public static String formatCardBadge(final MessageHelper helper, final String basePath) {
    if (Objects.isNull(helper)) {
      return DevStudioI18nConstant.DEF_CARD_BADGE_FALLBACK;
    }
    final String count = DevStudioScriptAndPresetUtil.resolveControllerEndpointCount(basePath);
    return helper.getMessageOrDefault(
        DevStudioI18nConstant.KEY_CARD_BADGE,
        new String[] {count},
        DevStudioI18nConstant.DEF_CARD_BADGE_FALLBACK);
  }

  /**
   * Resolves the normalized active language code matching the 20 Studio locales.
   *
   * @param helper active message helper
   * @return matched BCP-47 language tag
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
    final String lower = lang.toLowerCase(Locale.ROOT);
    if (DevStudioI18nConstant.STUDIO_LANG_CODES.contains(lower)) {
      return lower;
    }
    return I18nConstant.DEFAULT_LOCALE_TAG;
  }

  /**
   * Resolves the primary controller route deterministically from registered controllers.
   *
   * @param controllers map of route path to entity name
   * @return deterministic primary route path
   */
  public static String resolvePrimaryResourcePath(final Map<String, String> controllers) {
    return DevStudioScriptAndPresetUtil.resolvePrimaryResourcePath(controllers);
  }

  /**
   * Builds the localized label list for controller cards from active i18n bundles.
   *
   * @param helper active message helper
   * @return ordered list [badge, queryPage, healthCheck, typescript, jsonSchema, zod, client]
   */
  public static List<String> buildCardLabels(final MessageHelper helper) {
    return List.of(
        formatCardBadge(helper),
        msg(helper, DevStudioI18nConstant.KEY_CARD_QUERY, DevStudioI18nConstant.DEF_CARD_QUERY),
        msg(helper, DevStudioI18nConstant.KEY_CARD_HEALTH, DevStudioI18nConstant.DEF_CARD_HEALTH),
        msg(helper, DevStudioI18nConstant.KEY_CARD_TS, DevStudioI18nConstant.DEF_CARD_TS),
        msg(helper, DevStudioI18nConstant.KEY_CARD_JSON, DevStudioI18nConstant.DEF_CARD_JSON),
        msg(helper, DevStudioI18nConstant.KEY_CARD_ZOD, DevStudioI18nConstant.DEF_CARD_ZOD),
        msg(helper, DevStudioI18nConstant.KEY_CARD_CLIENT, DevStudioI18nConstant.DEF_CARD_CLIENT),
        msg(helper, DevStudioI18nConstant.KEY_BTN_EJECT, DevStudioI18nConstant.DEF_BTN_EJECT));
  }

  /**
   * Builds the localized JS status strings list from active i18n bundles.
   *
   * @param helper active message helper
   * @return ordered list [generating, jwtActive, jwtBanner, tokenError, executing, error, copied]
   */
  public static List<String> buildJsMessages(final MessageHelper helper) {
    return List.of(
        msg(helper, DevStudioI18nConstant.KEY_JS_GENERATING, DevStudioI18nConstant.DEF_JS_GENERATING),
        msg(helper, DevStudioI18nConstant.KEY_JS_JWT_ACTIVE, DevStudioI18nConstant.DEF_JS_JWT_ACTIVE),
        msg(helper, DevStudioI18nConstant.KEY_JS_JWT_BANNER, DevStudioI18nConstant.DEF_JS_JWT_BANNER),
        msg(helper, DevStudioI18nConstant.KEY_JS_TOKEN_ERROR, DevStudioI18nConstant.DEF_JS_TOKEN_ERROR),
        msg(helper, DevStudioI18nConstant.KEY_JS_EXECUTING, DevStudioI18nConstant.DEF_JS_EXECUTING),
        msg(helper, DevStudioI18nConstant.KEY_JS_ERROR, DevStudioI18nConstant.DEF_JS_ERROR),
        msg(helper, DevStudioI18nConstant.KEY_JS_COPIED, DevStudioI18nConstant.DEF_JS_COPIED));
  }

  /**
   * Appends an auto-API controller summary card using localized button and badge labels.
   *
   * @param sb destination HTML buffer
   * @param entry route path to entity name entry
   * @param cardLabels localized button and badge labels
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
    sb.append(DevStudioHtmlMarkupConstant.CARD_PATH_OPEN)
        .append(DevStudioHeadUtil.escapeHtml(path))
        .append(CommonConstant.STR_DIV_2);
    sb.append(CommonConstant.STR_DIV_STYLE_DISPLAY_FLEX_FLEX_WRAP_WRA);
    appendCardLink(sb, path, nextText(labels));
    appendCardLink(sb, path + DevStudioHtmlMarkupConstant.HEALTH_SUFFIX, nextText(labels));
    appendPrimaryCardLink(sb, path + SchemaConstant.PATH_SCHEMA_TYPESCRIPT, nextText(labels));
    appendCardLink(sb, path + SchemaConstant.PATH_SCHEMA_JSON, nextText(labels));
    appendCardLink(sb, path + SchemaConstant.PATH_SCHEMA_ZOD, nextText(labels));
    appendCardLink(sb, path + SchemaConstant.PATH_SCHEMA_CLIENT, nextText(labels));
    sb.append(CommonConstant.STR_A_HREF)
        .append(DevStudioHeadUtil.escapeHtml(DevStudioHtmlMarkupConstant.PATH_EJECT_PREFIX + entityName))
        .append(DevStudioHtmlMarkupConstant.LINK_WARN_OPEN)
        .append(DevStudioHeadUtil.escapeHtml(nextText(labels)))
        .append(DevStudioHtmlMarkupConstant.LINK_CLOSE);
    sb.append(CommonConstant.STR_DIV_2).append(CommonConstant.STR_DIV_2);
  }

  /**
   * Appends a secondary action link button on a controller card.
   *
   * @param sb destination HTML buffer
   * @param href target endpoint href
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
   * Appends a primary action link button on a controller card.
   *
   * @param sb destination HTML buffer
   * @param href target endpoint href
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
   * Renders all preset buttons using fallback paths when no controller map is supplied.
   *
   * @param sb destination HTML buffer
   * @param messageHelper active i18n message helper
   */
  public static void appendAllPresetButtons(
      final StringBuilder sb, final MessageHelper messageHelper) {
    DevStudioScriptAndPresetUtil.appendAllPresetButtons(sb, messageHelper, null);
  }

  /**
   * Renders all quick-launch preset buttons with dynamic host primary resource routes.
   *
   * @param sb destination HTML buffer
   * @param messageHelper active i18n message helper
   * @param controllers registered controller map (nullable)
   */
  public static void appendAllPresetButtons(
      final StringBuilder sb,
      final MessageHelper messageHelper,
      final Map<String, String> controllers) {
    DevStudioScriptAndPresetUtil.appendAllPresetButtons(sb, messageHelper, controllers);
  }

  /**
   * Appends a preset tester button with preserved ID/onclick action and localized label.
   *
   * @param sb destination HTML buffer
   * @param idAndOnclickAttr element ID plus onclick invocation fragment
   * @param label localized button label
   */
  public static void appendPresetButton(
      final StringBuilder sb, final String idAndOnclickAttr, final String label) {
    DevStudioScriptAndPresetUtil.appendPresetButton(sb, idAndOnclickAttr, label);
  }

  /**
   * Appends localized JS configuration variables and browser interaction handlers (default path).
   *
   * @param sb destination HTML buffer
   * @param activeLang active BCP-47 language code
   * @param jsMsgs ordered list [generating, jwtActive, jwtBanner, tokenError, executing, error]
   */
  public static void appendScriptGlobalsAndHandlers(
      final StringBuilder sb, final String activeLang, final List<String> jsMsgs) {
    DevStudioScriptAndPresetUtil.appendScriptGlobalsAndHandlers(sb, activeLang, jsMsgs);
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
