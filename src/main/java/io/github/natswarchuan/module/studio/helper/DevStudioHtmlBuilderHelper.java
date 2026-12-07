package io.github.natswarchuan.module.studio.helper;

import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.common.helper.MessageHelper;
import io.github.natswarchuan.config.properties.ControllerToApiProperties;
import io.github.natswarchuan.core.annotation.AutoComponent;
import io.github.natswarchuan.module.studio.constant.DevStudioConstant;
import io.github.natswarchuan.module.studio.constant.DevStudioHtmlMarkupConstant;
import io.github.natswarchuan.module.studio.constant.DevStudioI18nConstant;
import io.github.natswarchuan.module.studio.util.DevStudioDiagnosticsUtil;
import io.github.natswarchuan.module.studio.util.DevStudioHeadUtil;
import io.github.natswarchuan.module.studio.util.DevStudioTemplateUtil;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * Helper constructing the multilingual, dark-themed, zero-dependency Developer Live Studio HTML
 * interface across all 20 supported framework languages.
 *
 * @author NatswarChuan
 * @version 0.0.1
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
      final MessageHelper messageHelper,
      final ControllerToApiProperties frameworkProperties) {
    this.messageHelper = Objects.requireNonNullElseGet(messageHelper, MessageHelper::new);
    this.frameworkProperties =
        Objects.requireNonNullElseGet(frameworkProperties, ControllerToApiProperties::new);
  }

  /**
   * Builds the complete localized Developer Live Studio HTML page.
   *
   * @param controllers list of controller metadata entries (path to entity class name)
   * @return full localized HTML document string
   */
  public String buildStudioHtml(final Map<String, String> controllers) {
    final StringBuilder sb = new StringBuilder();
    appendHtmlHeader(sb);
    sb.append(CommonConstant.STR_BODY_2);
    appendNavbar(sb);
    appendMainContainerStart(sb);
    appendControllerCards(sb, controllers);
    appendInteractiveTesterSection(sb);
    sb.append(CommonConstant.STR_DIV_2);
    appendScriptSection(sb);
    sb.append(CommonConstant.STR_BODY_HTML);
    return sb.toString();
  }

  /**
   * Appends localized HTML document head and inline CSS styling.
   *
   * @param sb destination buffer
   */
  public void appendHtmlHeader(final StringBuilder sb) {
    final String activeLang = DevStudioTemplateUtil.resolveActiveLanguageTag(this.messageHelper);
    final String title =
        DevStudioTemplateUtil.msg(
            this.messageHelper, DevStudioI18nConstant.KEY_TITLE, DevStudioConstant.STUDIO_TITLE);
    DevStudioHeadUtil.appendDocumentHead(sb, activeLang, title);
  }

  /**
   * Appends localized top navigation bar including interactive 20-language selector dropdown.
   *
   * @param sb destination buffer
   */
  public void appendNavbar(final StringBuilder sb) {
    final String activeLang = DevStudioTemplateUtil.resolveActiveLanguageTag(this.messageHelper);
    final String title =
        msgText(DevStudioI18nConstant.KEY_TITLE, DevStudioConstant.STUDIO_TITLE);
    final String tagline =
        msgText(DevStudioI18nConstant.KEY_TAGLINE, DevStudioConstant.STUDIO_TAGLINE);
    sb.append(CommonConstant.STR_DIV_CLASS_NAVBAR);
    sb.append(CommonConstant.STR_DIV_CLASS_BRAND);
    sb.append(CommonConstant.STR_SPAN_CLASS_LOGO_NWVMC_SPAN);
    DevStudioHeadUtil.appendNavbarTitle(sb, title, tagline);
    appendNavbarActions(sb, activeLang);
    sb.append(CommonConstant.STR_DIV_2);
  }

  /**
   * Appends navbar online status badge, language switcher, Swagger link, and Telemetry link.
   *
   * @param sb destination buffer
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
    sb.append(DevStudioHtmlMarkupConstant.CARD_BADGE_OPEN)
        .append(DevStudioHeadUtil.escapeHtml(DevStudioConstant.STUDIO_VERSION_BADGE))
        .append(DevStudioHtmlMarkupConstant.SPAN_CLOSE);
    sb.append(CommonConstant.STR_SPAN_CLASS_BADGE_ONLINE)
        .append(DevStudioHeadUtil.escapeHtml(status))
        .append(CommonConstant.STR_SPAN);
    DevStudioHeadUtil.appendLanguageSelector(sb, activeLang, langLabel);
    appendNavButton(sb, DevStudioConstant.URL_SWAGGER_UI, swagger);
    appendNavButton(sb, DevStudioConstant.URL_TELEMETRY, telemetry);
    sb.append(CommonConstant.STR_DIV_2);
  }

  /**
   * Appends a secondary target-blank navigation button in the header.
   *
   * @param sb destination buffer
   * @param href target URL
   * @param label localized button label
   */
  public void appendNavButton(final StringBuilder sb, final String href, final String label) {
    sb.append(CommonConstant.STR_A_HREF)
        .append(DevStudioHeadUtil.escapeHtml(href))
        .append(CommonConstant.STR_CLASS_BTN_BTN_SECONDARY_TARGET_BLANK)
        .append(DevStudioHeadUtil.escapeHtml(label))
        .append(CommonConstant.STR_A);
  }

  /**
   * Appends opening container div and localized controller grid section heading.
   *
   * @param sb destination buffer
   */
  public void appendMainContainerStart(final StringBuilder sb) {
    final String heading =
        DevStudioTemplateUtil.msg(
            this.messageHelper,
            DevStudioI18nConstant.KEY_SECTION_CONTROLLERS,
            DevStudioI18nConstant.DEF_SECTION_CONTROLLERS);
    sb.append(CommonConstant.STR_DIV_CLASS_CONTAINER);
    sb.append(DevStudioHtmlMarkupConstant.H2_SECTION_OPEN)
        .append(DevStudioHeadUtil.escapeHtml(heading))
        .append(DevStudioHtmlMarkupConstant.H2_CLOSE);
    sb.append(CommonConstant.STR_DIV_CLASS_GRID);
  }

  /**
   * Appends localized cards for each registered auto-rest controller.
   *
   * @param sb destination buffer
   * @param controllers map of path to entity class name
   */
  public void appendControllerCards(
      final StringBuilder sb, final Map<String, String> controllers) {
    if (Objects.isNull(controllers)) {
      return;
    }
    final List<String> cardLabels = DevStudioTemplateUtil.buildCardLabels(this.messageHelper);
    for (final Map.Entry<String, String> entry : controllers.entrySet()) {
      DevStudioTemplateUtil.appendControllerCard(sb, entry, cardLabels);
    }
  }

  /**
   * Appends the localized interactive live query tester box.
   *
   * @param sb destination buffer
   */
  public void appendInteractiveTesterSection(final StringBuilder sb) {
    sb.append(CommonConstant.STR_DIV_2);
    sb.append(CommonConstant.STR_DIV_CLASS_TESTER_BOX);
    appendTesterHeaderAndAuthBar(sb);
    DevStudioDiagnosticsUtil.appendI18nDiagnosticsBanner(
        sb, this.messageHelper, this.frameworkProperties);
    sb.append(CommonConstant.STR_DIV_STYLE_DISPLAY_FLEX_FLEX_WRAP_WRA_2);
    DevStudioTemplateUtil.appendAllPresetButtons(sb, this.messageHelper);
    sb.append(CommonConstant.STR_DIV_2);
    appendRequestExecutorControls(sb);
    sb.append(CommonConstant.STR_DIV_2);
  }

  /**
   * Appends localized tester heading, instructions, and Dev JWT authentication strip.
   *
   * @param sb destination buffer
   */
  public void appendTesterHeaderAndAuthBar(final StringBuilder sb) {
    final String title =
        msgText(DevStudioI18nConstant.KEY_TESTER_TITLE, DevStudioI18nConstant.DEF_TESTER_TITLE);
    final String desc =
        msgText(DevStudioI18nConstant.KEY_TESTER_DESC, DevStudioI18nConstant.DEF_TESTER_DESC);
    final String btnJwt =
        msgText(DevStudioI18nConstant.KEY_TESTER_BTN_JWT, DevStudioI18nConstant.DEF_TESTER_BTN_JWT);
    final String phJwt =
        msgText(DevStudioI18nConstant.KEY_TESTER_PH_JWT, DevStudioI18nConstant.DEF_TESTER_PH_JWT);
    sb.append(DevStudioHtmlMarkupConstant.H3_TESTER_OPEN)
        .append(DevStudioHeadUtil.escapeHtml(title))
        .append(DevStudioHtmlMarkupConstant.H3_CLOSE);
    sb.append(DevStudioHtmlMarkupConstant.P_DESC_OPEN)
        .append(DevStudioHeadUtil.escapeHtml(desc))
        .append(DevStudioHtmlMarkupConstant.P_CLOSE);
    sb.append(CommonConstant.STR_DIV_STYLE_DISPLAY_FLEX_FLEX_WRAP_WRA_2);
    sb.append(DevStudioHtmlMarkupConstant.BTN_JWT_OPEN)
        .append(DevStudioHeadUtil.escapeHtml(btnJwt))
        .append(DevStudioHtmlMarkupConstant.BUTTON_CLOSE);
    sb.append(DevStudioHtmlMarkupConstant.INPUT_JWT_OPEN)
        .append(DevStudioHeadUtil.escapeHtml(phJwt))
        .append(DevStudioHtmlMarkupConstant.INPUT_JWT_CLOSE);
    sb.append(CommonConstant.STR_SPAN_ID_JWT_STATUS_BADGE_STYLE_FONT).append(CommonConstant.STR_DIV_2);
  }

  /**
   * Appends HTTP method selector, URL box, Execute button, request body area, and output panel.
   *
   * @param sb destination buffer
   */
  public void appendRequestExecutorControls(final StringBuilder sb) {
    final String phUrl =
        msgText(DevStudioI18nConstant.KEY_TESTER_PH_URL, DevStudioI18nConstant.DEF_TESTER_PH_URL);
    final String btnExec =
        msgText(DevStudioI18nConstant.KEY_TESTER_EXECUTE, DevStudioI18nConstant.DEF_TESTER_EXECUTE);
    final String phBody =
        msgText(DevStudioI18nConstant.KEY_TESTER_PH_BODY, DevStudioI18nConstant.DEF_TESTER_PH_BODY);
    final String outInit =
        msgText(
            DevStudioI18nConstant.KEY_TESTER_OUTPUT_INIT,
            DevStudioI18nConstant.DEF_TESTER_OUTPUT_INIT);
    sb.append(CommonConstant.STR_DIV_STYLE_DISPLAY_FLEX_GAP_0_75REM_M);
    sb.append(CommonConstant.STR_SELECT_ID_HTTP_METHOD_SELECT_STYLE_B);
    sb.append(DevStudioHtmlMarkupConstant.INPUT_TEST_OPEN)
        .append(DevStudioHeadUtil.escapeHtml(phUrl))
        .append(DevStudioHtmlMarkupConstant.INPUT_TEST_CLOSE);
    sb.append(DevStudioHtmlMarkupConstant.BTN_EXECUTE_OPEN)
        .append(DevStudioHeadUtil.escapeHtml(btnExec))
        .append(DevStudioHtmlMarkupConstant.BUTTON_CLOSE)
        .append(CommonConstant.STR_DIV_2);
    sb.append(CommonConstant.STR_DIV_STYLE_MARGIN_BOTTOM_1REM);
    sb.append(DevStudioHtmlMarkupConstant.TEXTAREA_BODY_OPEN)
        .append(DevStudioHeadUtil.escapeHtml(phBody))
        .append(DevStudioHtmlMarkupConstant.TEXTAREA_BODY_CLOSE)
        .append(CommonConstant.STR_DIV_2);
    sb.append(DevStudioHtmlMarkupConstant.PRE_OUTPUT_OPEN)
        .append(DevStudioHeadUtil.escapeHtml(outInit))
        .append(DevStudioHtmlMarkupConstant.PRE_OUTPUT_CLOSE);
  }

  /**
   * Appends localized browser JavaScript globals and interactive request/language switcher code.
   *
   * @param sb destination buffer
   */
  public void appendScriptSection(final StringBuilder sb) {
    final String activeLang = DevStudioTemplateUtil.resolveActiveLanguageTag(this.messageHelper);
    final List<String> jsMsgs = DevStudioTemplateUtil.buildJsMessages(this.messageHelper);
    DevStudioTemplateUtil.appendScriptGlobalsAndHandlers(sb, activeLang, jsMsgs);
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
