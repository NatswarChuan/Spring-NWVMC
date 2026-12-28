package io.github.natswarchuan.module.studio.util;

import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.common.helper.MessageHelper;
import io.github.natswarchuan.module.studio.constant.DevStudioConstant;
import io.github.natswarchuan.module.studio.constant.DevStudioHtmlMarkupConstant;
import io.github.natswarchuan.module.studio.constant.DevStudioI18nConstant;
import io.github.natswarchuan.module.studio.constant.DevStudioScriptConstant;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * Pure Java utility rendering Developer Live Studio section headings, dynamic primary-resource
 * presets, and HTTP-status-checked JavaScript runtime handlers.
 *
 * @author NatswarChuan
 * @version 0.1.2
 * @since 2026-12-08
 */
public final class DevStudioScriptAndPresetUtil {

  private DevStudioScriptAndPresetUtil() {
    throw new UnsupportedOperationException(CommonConstant.MSG_UTILITY_CLASS);
  }

  /**
   * Resolves the first sorted registered auto-controller route or falls back to telemetry route.
   *
   * @param controllers map of controller base path to entity simple name
   * @return deterministic primary route path
   */
  public static String resolvePrimaryResourcePath(final Map<String, String> controllers) {
    if (Objects.isNull(controllers)) {
      return DevStudioConstant.URL_TELEMETRY;
    }
    if (controllers.isEmpty()) {
      return DevStudioConstant.URL_TELEMETRY;
    }
    return controllers.keySet().stream().sorted().findFirst().orElse(DevStudioConstant.URL_TELEMETRY);
  }

  /** Counts registered OpenAPI paths matching {@code basePath}, falling back to default count. */
  public static String resolveControllerEndpointCount(final String basePath) {
    if (Objects.isNull(basePath)) {
      return DevStudioI18nConstant.DEF_CARD_ENDPOINT_COUNT;
    }
    final String normalized = basePath.trim();
    if (normalized.isEmpty()) {
      return DevStudioI18nConstant.DEF_CARD_ENDPOINT_COUNT;
    }
    int matched = CommonConstant.ZERO;
    final String prefix = normalized + CommonConstant.SLASH_SEPARATOR;
    for (final java.util.Map.Entry<String, io.swagger.v3.oas.models.PathItem> entry :
        io.github.natswarchuan.common.constant.OpenApiConstant.DYNAMIC_OPENAPI_PATHS.entrySet()) {
      final String pathKey = entry.getKey();
      if (!isMatchingOpenApiPath(pathKey, normalized, prefix)) {
        continue;
      }
      final io.swagger.v3.oas.models.PathItem item = entry.getValue();
      if (Objects.nonNull(item)) {
        matched = matched + item.readOperations().size();
      } else {
        matched = matched + CommonConstant.ONE;
      }
    }
    if (matched > CommonConstant.ZERO) {
      return String.valueOf(matched);
    }
    return DevStudioI18nConstant.DEF_CARD_ENDPOINT_COUNT;
  }

  /** Returns {@code true} when an OpenAPI path key matches {@code normalized} or its prefix. */
  public static boolean isMatchingOpenApiPath(
      final String pathKey, final String normalized, final String prefix) {
    if (Objects.equals(pathKey, normalized)) {
      return true;
    }
    return pathKey.startsWith(prefix);
  }

  /**
   * Appends the controller grid section heading displaying localized title and entity count badge.
   *
   * @param sb destination HTML buffer
   * @param heading localized section heading
   * @param entityCount number of registered auto-controllers
   */
  public static void appendSectionHeading(
      final StringBuilder sb, final String heading, final int entityCount) {
    sb.append(DevStudioHtmlMarkupConstant.H2_SECTION_OPEN)
        .append(DevStudioHeadUtil.escapeHtml(heading))
        .append(DevStudioHtmlMarkupConstant.SECTION_COUNT_BADGE_OPEN)
        .append(entityCount)
        .append(DevStudioHtmlMarkupConstant.SPAN_CLOSE)
        .append(DevStudioHtmlMarkupConstant.H2_CLOSE);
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
    final String primaryPath = resolvePrimaryResourcePath(controllers);
    final int count = DevStudioHtmlMarkupConstant.PRESET_ATTRS.size();
    for (int idx = CommonConstant.ZERO; idx < count; idx++) {
      final String key = DevStudioI18nConstant.PRESET_KEYS.get(idx);
      final String fallback = DevStudioI18nConstant.PRESET_DEFAULTS.get(idx);
      final String attr = resolvePresetAttr(idx, primaryPath, controllers);
      appendPresetButton(sb, attr, DevStudioTemplateUtil.msg(messageHelper, key, fallback));
    }
  }

  /**
   * Resolves preset button ID and click handler dynamically for host resource list and policy paths.
   *
   * @param idx preset slot index
   * @param primaryPath primary host controller route
   * @param controllers registered controller map (nullable)
   * @return safe element ID and onclick attribute fragment
   */
  public static String resolvePresetAttr(
      final int idx, final String primaryPath, final Map<String, String> controllers) {
    final String defaultAttr = DevStudioHtmlMarkupConstant.PRESET_ATTRS.get(idx);
    if (Objects.isNull(controllers)) {
      return defaultAttr;
    }
    if (controllers.isEmpty()) {
      return defaultAttr;
    }
    final String escapedJsPath =
        DevStudioHeadUtil.escapeHtml(DevStudioHeadUtil.escapeJsSingleQuote(primaryPath));
    if (defaultAttr.startsWith(DevStudioHtmlMarkupConstant.PRESET_PRODUCTS_ID)) {
      return DevStudioHtmlMarkupConstant.PRESET_PRODUCTS_ID
          + DevStudioHtmlMarkupConstant.PRESET_ONCLICK_GET_PREFIX
          + escapedJsPath
          + DevStudioHtmlMarkupConstant.PRESET_ONCLICK_GET_SUFFIX;
    }
    if (defaultAttr.startsWith(DevStudioHtmlMarkupConstant.PRESET_POLICY_ID)) {
      return DevStudioHtmlMarkupConstant.PRESET_POLICY_ID
          + DevStudioHtmlMarkupConstant.PRESET_ONCLICK_GET_PREFIX
          + escapedJsPath
          + DevStudioHtmlMarkupConstant.POLICY_SUMMARY_SUFFIX
          + DevStudioHtmlMarkupConstant.PRESET_ONCLICK_GET_SUFFIX;
    }
    return defaultAttr;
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
    sb.append(DevStudioHtmlMarkupConstant.BTN_PRESET_PREFIX)
        .append(idAndOnclickAttr)
        .append(DevStudioHtmlMarkupConstant.BTN_PRESET_CLASS)
        .append(DevStudioHeadUtil.escapeHtml(label))
        .append(DevStudioHtmlMarkupConstant.BUTTON_CLOSE);
  }

  /**
   * Appends localized JS configuration variables and browser interaction handlers (default path).
   *
   * @param sb destination HTML buffer
   * @param activeLang active BCP-47 language code
   * @param jsMsgs ordered list of localized runtime status messages
   */
  public static void appendScriptGlobalsAndHandlers(
      final StringBuilder sb, final String activeLang, final List<String> jsMsgs) {
    sb.append(CommonConstant.STR_SCRIPT);
    appendJsGlobals(sb, activeLang, jsMsgs);
    appendPrimaryPathAndHandlers(sb, DevStudioConstant.URL_TELEMETRY);
    sb.append(CommonConstant.STR_SCRIPT_2);
  }

  /**
   * Appends localized JS global message variables inside an open {@code <script>} tag.
   *
   * @param sb destination HTML buffer
   * @param activeLang active BCP-47 language code
   * @param jsMsgs ordered list [generating, jwtActive, jwtBanner, tokenError, executing, error]
   */
  public static void appendJsGlobals(
      final StringBuilder sb, final String activeLang, final List<String> jsMsgs) {
    final Iterator<String> it = jsMsgs.iterator();
    sb.append(DevStudioScriptConstant.JS_GLOBALS_PREFIX)
        .append(DevStudioHeadUtil.escapeJsSingleQuote(activeLang))
        .append(DevStudioScriptConstant.JS_GLOBAL_GENERATING)
        .append(DevStudioHeadUtil.escapeJsSingleQuote(DevStudioTemplateUtil.nextText(it)))
        .append(DevStudioScriptConstant.JS_GLOBAL_JWT_ACTIVE)
        .append(DevStudioHeadUtil.escapeJsSingleQuote(DevStudioTemplateUtil.nextText(it)))
        .append(DevStudioScriptConstant.JS_GLOBAL_JWT_BANNER)
        .append(DevStudioHeadUtil.escapeJsSingleQuote(DevStudioTemplateUtil.nextText(it)))
        .append(DevStudioScriptConstant.JS_GLOBAL_TOKEN_ERR)
        .append(DevStudioHeadUtil.escapeJsSingleQuote(DevStudioTemplateUtil.nextText(it)))
        .append(DevStudioScriptConstant.JS_GLOBAL_EXECUTING)
        .append(DevStudioHeadUtil.escapeJsSingleQuote(DevStudioTemplateUtil.nextText(it)))
        .append(DevStudioScriptConstant.JS_GLOBAL_ERROR)
        .append(DevStudioHeadUtil.escapeJsSingleQuote(DevStudioTemplateUtil.nextText(it)))
        .append(DevStudioScriptConstant.JS_GLOBAL_COPIED)
        .append(DevStudioHeadUtil.escapeJsSingleQuote(DevStudioTemplateUtil.nextText(it)))
        .append(DevStudioScriptConstant.JS_GLOBAL_END);
  }

  /** Appends localized tester heading, instructions, and Dev JWT authentication strip. */
  public static void appendTesterHeaderAndAuthBar(
      final StringBuilder sb, final MessageHelper messageHelper) {
    DevStudioControlsMarkupUtil.appendTesterHeaderAndAuthBar(sb, messageHelper);
  }

  /** Appends HTTP method selector, URL box, Execute button, request body area, and output panel. */
  public static void appendRequestExecutorControls(
      final StringBuilder sb, final MessageHelper messageHelper) {
    DevStudioControlsMarkupUtil.appendRequestExecutorControls(sb, messageHelper);
  }

  /**
   * Appends resolved primary resource global and interactive Studio JS handler definitions.
   *
   * @param sb destination HTML buffer
   * @param primaryPath primary host controller route
   */
  public static void appendPrimaryPathAndHandlers(
      final StringBuilder sb, final String primaryPath) {
    sb.append(DevStudioScriptConstant.JS_GLOBAL_PRIMARY_PATH)
        .append(DevStudioHeadUtil.escapeJsSingleQuote(primaryPath))
        .append(DevStudioScriptConstant.JS_GLOBAL_END);
    sb.append(DevStudioScriptConstant.JS_SWITCH_LANGUAGE);
    sb.append(DevStudioScriptConstant.JS_INTERACTIVE_FUNCTIONS);
  }
}
