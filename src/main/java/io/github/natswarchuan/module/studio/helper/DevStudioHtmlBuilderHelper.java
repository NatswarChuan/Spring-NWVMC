package io.github.natswarchuan.module.studio.helper;

import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.common.helper.MessageHelper;
import io.github.natswarchuan.config.properties.ControllerToApiProperties;
import io.github.natswarchuan.core.annotation.AutoComponent;
import io.github.natswarchuan.core.bridge.RuntimeContext;
import io.github.natswarchuan.module.studio.constant.DevStudioConstant;
import io.github.natswarchuan.module.studio.constant.DevStudioHtmlMarkupConstant;
import io.github.natswarchuan.module.studio.constant.DevStudioI18nConstant;
import io.github.natswarchuan.module.studio.dto.DevStudioNavbarContextDto;
import io.github.natswarchuan.module.studio.util.DevStudioDiagnosticsUtil;
import io.github.natswarchuan.module.studio.util.DevStudioHeadUtil;
import io.github.natswarchuan.module.studio.util.DevStudioNavbarUtil;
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
  private final RuntimeContext runtimeContext;

  /** Initializes Studio HTML builder helper with default dependencies. */
  public DevStudioHtmlBuilderHelper() {
    this(null, null, null);
  }

  /**
   * Initializes Studio HTML builder helper with default MessageHelper and bound properties.
   *
   * @param frameworkProperties bound framework configuration properties
   */
  public DevStudioHtmlBuilderHelper(final ControllerToApiProperties frameworkProperties) {
    this(null, frameworkProperties, null);
  }

  /**
   * Constructor injecting shared i18n {@link MessageHelper} and runtime configuration.
   *
   * @param messageHelper active message helper
   * @param frameworkProperties bound framework configuration properties
   */
  public DevStudioHtmlBuilderHelper(
      final MessageHelper messageHelper, final ControllerToApiProperties frameworkProperties) {
    this(messageHelper, frameworkProperties, null);
  }

  /**
   * Primary constructor injecting i18n {@link MessageHelper}, properties, and owning {@link
   * RuntimeContext}.
   *
   * @param messageHelper active message helper
   * @param frameworkProperties bound framework configuration properties
   * @param runtimeContext owning pure Java runtime context (nullable fallback)
   */
  public DevStudioHtmlBuilderHelper(
      final MessageHelper messageHelper,
      final ControllerToApiProperties frameworkProperties,
      final RuntimeContext runtimeContext) {
    this.messageHelper = Objects.requireNonNullElseGet(messageHelper, MessageHelper::new);
    this.frameworkProperties =
        Objects.requireNonNullElseGet(frameworkProperties, ControllerToApiProperties::new);
    this.runtimeContext = runtimeContext;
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

  /** Builds the navbar context bound to this helper's owning {@link RuntimeContext}. */
  public DevStudioNavbarContextDto buildNavbarContext() {
    return DevStudioNavbarContextDto.builder()
        .messageHelper(this.messageHelper)
        .frameworkProperties(this.frameworkProperties)
        .swaggerUiEnabled(DevStudioNavbarUtil.resolveSwaggerUiEnabled(this.runtimeContext))
        .build();
  }

  /** Appends localized top navigation bar including interactive 20-language selector dropdown. */
  public void appendNavbar(final StringBuilder sb) {
    DevStudioNavbarUtil.appendNavbar(sb, buildNavbarContext());
  }

  /** Appends navbar online status badge, language switcher, Swagger link, and Telemetry link. */
  public void appendNavbarActions(final StringBuilder sb, final String activeLang) {
    DevStudioNavbarUtil.appendNavbarActions(sb, buildNavbarContext());
  }

  /** Appends a secondary target-blank navigation button in the header. */
  public void appendNavButton(final StringBuilder sb, final String href, final String label) {
    DevStudioNavbarUtil.appendNavButton(sb, href, label);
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
