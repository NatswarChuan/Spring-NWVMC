package io.github.natswarchuan.module.studio.helper;

import io.github.natswarchuan.common.constant.BridgeConstant;
import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.common.helper.MessageHelper;
import io.github.natswarchuan.common.util.FrameworkVersionUtil;
import io.github.natswarchuan.config.properties.ControllerToApiProperties;
import io.github.natswarchuan.core.annotation.AutoComponent;
import io.github.natswarchuan.module.devex.util.DevExBannerUtil;
import io.github.natswarchuan.module.studio.constant.DevStudioConstant;
import io.github.natswarchuan.module.studio.constant.DevStudioHtmlMarkupConstant;
import io.github.natswarchuan.module.studio.constant.DevStudioI18nConstant;
import io.github.natswarchuan.module.studio.util.DevStudioDiagnosticsUtil;
import io.github.natswarchuan.module.studio.util.DevStudioHeadUtil;
import io.github.natswarchuan.module.studio.util.DevStudioScriptAndPresetUtil;
import io.github.natswarchuan.module.studio.util.DevStudioTemplateUtil;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * Helper constructing the multilingual, dark-themed, zero-dependency Developer Live Studio HTML
 * interface across all 20 supported framework languages.
 *
 * @author NatswarChuan
 * @version 0.1.2
 * @since 2026-11-07
 */
@AutoComponent
public final class DevStudioHtmlBuilderHelper {

  private final MessageHelper messageHelper;
  private final ControllerToApiProperties frameworkProperties;

  /** Initializes Studio HTML builder helper with default dependencies. */
  public DevStudioHtmlBuilderHelper() {
    this(null, null);
  }

  /**
   * Initializes Studio HTML builder helper with default MessageHelper and bound properties.
   *
   * @param frameworkProperties bound framework configuration properties
   */
  public DevStudioHtmlBuilderHelper(final ControllerToApiProperties frameworkProperties) {
    this(null, frameworkProperties);
  }

  /**
   * Primary constructor injecting shared i18n {@link MessageHelper} and runtime configuration.
   *
   * @param messageHelper active message helper
   * @param frameworkProperties bound framework configuration properties
   */
  public DevStudioHtmlBuilderHelper(
      final MessageHelper messageHelper, final ControllerToApiProperties frameworkProperties) {
    this.messageHelper = Objects.requireNonNullElseGet(messageHelper, MessageHelper::new);
    this.frameworkProperties =
        Objects.requireNonNullElseGet(frameworkProperties, ControllerToApiProperties::new);
  }

  /**
   * Builds the complete localized Developer Live Studio HTML page.
   *
   * @param controllers map of controller route path to entity class name
   * @return full localized HTML document string
   */
  public String buildStudioHtml(final Map<String, String> controllers) {
    final StringBuilder sb = new StringBuilder();
    appendHtmlHeader(sb);
    sb.append(CommonConstant.STR_BODY_2);
    appendNavbar(sb);
    appendMainContainerStart(sb, controllers);
    appendControllerCards(sb, controllers);
    appendInteractiveTesterSection(sb, controllers);
    sb.append(DevStudioHtmlMarkupConstant.TAG_MAIN_CLOSE);
    appendScriptSection(sb, controllers);
    sb.append(CommonConstant.STR_BODY_HTML);
    return sb.toString();
  }

  /**
   * Appends localized HTML document head and inline CSS styling.
   *
   * @param sb destination HTML buffer
   */
  public void appendHtmlHeader(final StringBuilder sb) {
    final String activeLang = DevStudioTemplateUtil.resolveActiveLanguageTag(this.messageHelper);
    final String title = msgText(DevStudioI18nConstant.KEY_TITLE, DevStudioConstant.STUDIO_TITLE);
    DevStudioHeadUtil.appendDocumentHead(sb, activeLang, title);
  }

  /**
   * Appends localized top navigation bar including interactive 20-language selector dropdown.
   *
   * @param sb destination HTML buffer
   */
  public void appendNavbar(final StringBuilder sb) {
    final String activeLang = DevStudioTemplateUtil.resolveActiveLanguageTag(this.messageHelper);
    final String title = msgText(DevStudioI18nConstant.KEY_TITLE, DevStudioConstant.STUDIO_TITLE);
    final String tagline =
        msgText(DevStudioI18nConstant.KEY_TAGLINE, DevStudioConstant.STUDIO_TAGLINE);
    sb.append(
            CommonConstant.STR_DIV_CLASS_NAVBAR.replace(
                DevStudioHtmlMarkupConstant.TAG_DIV_OPEN_SPACE,
                DevStudioHtmlMarkupConstant.TAG_HEADER_OPEN_SPACE))
        .append(CommonConstant.STR_DIV_CLASS_BRAND);
    sb.append(CommonConstant.STR_SPAN_CLASS_LOGO_NWVMC_SPAN);
    DevStudioHeadUtil.appendNavbarTitle(sb, title, tagline);
    appendNavbarActions(sb, activeLang);
    sb.append(DevStudioHtmlMarkupConstant.TAG_HEADER_CLOSE);
  }

  /**
   * Appends navbar online status badge, language switcher, Swagger link, and Telemetry link.
   *
   * @param sb destination HTML buffer
   * @param activeLang active BCP-47 short language code
   */
  public void appendNavbarActions(final StringBuilder sb, final String activeLang) {
    final String status =
        msgText(DevStudioI18nConstant.KEY_STATUS_ONLINE, DevStudioConstant.STUDIO_STATUS_ONLINE);
    final String langLabel =
        msgText(DevStudioI18nConstant.KEY_LANG_LABEL, DevStudioI18nConstant.DEF_LANG_LABEL);
    final String swagger =
        msgText(DevStudioI18nConstant.KEY_NAV_SWAGGER, DevStudioConstant.BTN_OPEN_SWAGGER);
    final String telemetry =
        msgText(DevStudioI18nConstant.KEY_NAV_TELEMETRY, DevStudioConstant.BTN_OPEN_TELEMETRY);
    sb.append(CommonConstant.STR_DIV_STYLE_DISPLAY_FLEX_ALIGN_ITEMS_C);
    if (!this.frameworkProperties.getStudio().isHideFrameworkFingerprint()) {
      final String versionBadge =
          DevStudioConstant.STUDIO_VERSION_PREFIX
              + FrameworkVersionUtil.resolveVersion()
              + DevStudioConstant.STUDIO_VERSION_SUFFIX;
      sb.append(DevStudioHtmlMarkupConstant.CARD_BADGE_OPEN)
          .append(DevStudioHeadUtil.escapeHtml(versionBadge))
          .append(DevStudioHtmlMarkupConstant.SPAN_CLOSE);
    }
    sb.append(CommonConstant.STR_SPAN_CLASS_BADGE_ONLINE)
        .append(DevStudioHeadUtil.escapeHtml(status))
        .append(CommonConstant.STR_SPAN);
    DevStudioHeadUtil.appendLanguageSelector(sb, activeLang, langLabel);
    if (DevExBannerUtil.isSwaggerUiEnabled(BridgeConstant.ACTIVE_ENVIRONMENT.get())) {
      appendNavButton(sb, DevStudioConstant.URL_SWAGGER_UI, swagger);
    }
    appendNavButton(sb, DevStudioConstant.URL_TELEMETRY, telemetry);
    sb.append(CommonConstant.STR_DIV_2);
  }

  /**
   * Appends a secondary target-blank navigation button in the header.
   *
   * @param sb destination HTML buffer
   * @param href target URL
   * @param label localized button label
   */
  public void appendNavButton(final StringBuilder sb, final String href, final String label) {
    sb.append(CommonConstant.STR_A_HREF)
        .append(DevStudioHeadUtil.escapeHtml(href))
        .append(
            CommonConstant.STR_CLASS_BTN_BTN_SECONDARY_TARGET_BLANK.replace(
                DevStudioHtmlMarkupConstant.ATTR_TARGET_BLANK,
                DevStudioHtmlMarkupConstant.ATTR_TARGET_BLANK_SAFE))
        .append(DevStudioHeadUtil.escapeHtml(label))
        .append(CommonConstant.STR_A);
  }

  /**
   * Appends opening container div and localized controller grid section heading.
   *
   * @param sb destination HTML buffer
   */
  public void appendMainContainerStart(final StringBuilder sb) {
    appendMainContainerStart(sb, null);
  }

  /**
   * Appends container div and localized controller heading displaying active entity count.
   *
   * @param sb destination HTML buffer
   * @param controllers registered controller map (nullable)
   */
  public void appendMainContainerStart(
      final StringBuilder sb, final Map<String, String> controllers) {
    final String heading =
        msgText(
            DevStudioI18nConstant.KEY_SECTION_CONTROLLERS,
            DevStudioI18nConstant.DEF_SECTION_CONTROLLERS);
    int entityCount = CommonConstant.ZERO;
    if (Objects.nonNull(controllers)) {
      entityCount = controllers.size();
    }
    sb.append(DevStudioHtmlMarkupConstant.TAG_MAIN_OPEN);
    DevStudioScriptAndPresetUtil.appendSectionHeading(sb, heading, entityCount);
    sb.append(CommonConstant.STR_DIV_CLASS_GRID);
  }

  /**
   * Appends localized cards for each registered auto-rest controller.
   *
   * @param sb destination HTML buffer
   * @param controllers map of route path to entity class name
   */
  public void appendControllerCards(
      final StringBuilder sb, final Map<String, String> controllers) {
    if (Objects.isNull(controllers)) {
      return;
    }
    final List<String> cardLabels = DevStudioTemplateUtil.buildCardLabels(this.messageHelper);
    for (final Map.Entry<String, String> entry : controllers.entrySet()) {
      final List<String> scopedLabels = new ArrayList<>(cardLabels);
      scopedLabels.set(
          CommonConstant.ZERO, DevStudioTemplateUtil.formatCardBadge(this.messageHelper, entry.getKey()));
      DevStudioTemplateUtil.appendControllerCard(sb, entry, scopedLabels);
    }
  }

  /**
   * Appends localized interactive live query tester box with default presets.
   *
   * @param sb destination HTML buffer
   */
  public void appendInteractiveTesterSection(final StringBuilder sb) {
    appendInteractiveTesterSection(sb, null);
  }

  /**
   * Appends localized interactive live query tester box bound to registered host routes.
   *
   * @param sb destination HTML buffer
   * @param controllers registered controller map (nullable)
   */
  public void appendInteractiveTesterSection(
      final StringBuilder sb, final Map<String, String> controllers) {
    sb.append(CommonConstant.STR_DIV_2).append(CommonConstant.STR_DIV_CLASS_TESTER_BOX);
    appendTesterHeaderAndAuthBar(sb);
    DevStudioDiagnosticsUtil.appendI18nDiagnosticsBanner(
        sb, this.messageHelper, this.frameworkProperties);
    sb.append(CommonConstant.STR_DIV_STYLE_DISPLAY_FLEX_FLEX_WRAP_WRA_2);
    DevStudioScriptAndPresetUtil.appendAllPresetButtons(sb, this.messageHelper, controllers);
    sb.append(CommonConstant.STR_DIV_2);
    appendRequestExecutorControls(sb);
    sb.append(CommonConstant.STR_DIV_2);
  }

  /**
   * Appends localized tester heading, instructions, and Dev JWT authentication strip.
   *
   * @param sb destination HTML buffer
   */
  public void appendTesterHeaderAndAuthBar(final StringBuilder sb) {
    DevStudioScriptAndPresetUtil.appendTesterHeaderAndAuthBar(sb, this.messageHelper);
  }

  /**
   * Appends HTTP method selector, URL box, Execute button, request body area, and output panel.
   *
   * @param sb destination HTML buffer
   */
  public void appendRequestExecutorControls(final StringBuilder sb) {
    DevStudioScriptAndPresetUtil.appendRequestExecutorControls(sb, this.messageHelper);
  }

  /**
   * Appends localized browser JavaScript globals and handlers with default route fallback.
   *
   * @param sb destination HTML buffer
   */
  public void appendScriptSection(final StringBuilder sb) {
    appendScriptSection(sb, null);
  }

  /**
   * Appends localized browser JS globals, resolved host primary path, and handlers.
   *
   * @param sb destination HTML buffer
   * @param controllers registered controller map (nullable)
   */
  public void appendScriptSection(final StringBuilder sb, final Map<String, String> controllers) {
    final String activeLang = DevStudioTemplateUtil.resolveActiveLanguageTag(this.messageHelper);
    final List<String> jsMsgs = DevStudioTemplateUtil.buildJsMessages(this.messageHelper);
    sb.append(CommonConstant.STR_SCRIPT);
    DevStudioScriptAndPresetUtil.appendJsGlobals(sb, activeLang, jsMsgs);
    DevStudioScriptAndPresetUtil.appendPrimaryPathAndHandlers(
        sb, DevStudioScriptAndPresetUtil.resolvePrimaryResourcePath(controllers));
    sb.append(CommonConstant.STR_SCRIPT_2);
  }

  /**
   * Resolves a localized Studio text entry using the helper's configured MessageHelper.
   *
   * @param key i18n message key
   * @param fallback default English string
   * @return resolved text
   */
  public String msgText(final String key, final String fallback) {
    return DevStudioTemplateUtil.msg(this.messageHelper, key, fallback);
  }
}
