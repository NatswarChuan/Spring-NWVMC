package io.github.natswarchuan.module.studio.util;

import io.github.natswarchuan.common.constant.BridgeConstant;
import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.common.helper.MessageHelper;
import io.github.natswarchuan.common.util.FrameworkVersionUtil;
import io.github.natswarchuan.config.properties.ControllerToApiProperties;
import io.github.natswarchuan.core.bridge.RuntimeContext;
import io.github.natswarchuan.module.devex.util.DevExBannerUtil;
import io.github.natswarchuan.module.studio.constant.DevStudioConstant;
import io.github.natswarchuan.module.studio.constant.DevStudioHtmlMarkupConstant;
import io.github.natswarchuan.module.studio.constant.DevStudioI18nConstant;
import io.github.natswarchuan.module.studio.dto.DevStudioNavbarContextDto;
import java.util.Objects;

/**
 * Pure stateless utility rendering the Developer Live Studio header and navbar actions, extracted
 * from {@code DevStudioHtmlBuilderHelper} while preserving exact HTML/CSS tokens.
 *
 * @author NatswarChuan
 * @version 0.1.6
 * @since 2026-12-28
 */
public final class DevStudioNavbarUtil {

  private DevStudioNavbarUtil() {
    throw new UnsupportedOperationException(CommonConstant.MSG_UTILITY_CLASS);
  }

  /**
   * Resolves Swagger UI availability from the owning {@link RuntimeContext} environment bean,
   * falling back to the deprecated static environment reference only when absent.
   *
   * @param runtimeContext owning runtime context (nullable)
   * @return {@code true} when Swagger UI is present and enabled
   */
  @SuppressWarnings(CommonConstant.SUPPRESS_DEPRECATION)
  public static boolean resolveSwaggerUiEnabled(final RuntimeContext runtimeContext) {
    if (Objects.isNull(runtimeContext)) {
      return DevExBannerUtil.isSwaggerUiEnabled(BridgeConstant.ACTIVE_ENVIRONMENT.get());
    }
    if (!runtimeContext.containsBean(BridgeConstant.BEAN_ENVIRONMENT)) {
      return DevExBannerUtil.isSwaggerUiEnabled(BridgeConstant.ACTIVE_ENVIRONMENT.get());
    }
    return DevExBannerUtil.isSwaggerUiEnabled(
        runtimeContext.getBean(BridgeConstant.BEAN_ENVIRONMENT));
  }

  /** Appends localized top navigation bar using the static fallback {@code Environment}. */
  public static void appendNavbar(
      final StringBuilder sb,
      final MessageHelper messageHelper,
      final ControllerToApiProperties frameworkProperties) {
    final DevStudioNavbarContextDto context =
        DevStudioNavbarContextDto.builder()
            .messageHelper(messageHelper)
            .frameworkProperties(frameworkProperties)
            .swaggerUiEnabled(resolveSwaggerUiEnabled(null))
            .build();
    appendNavbar(sb, context);
  }

  /** Appends localized top navigation bar using an immutable {@link DevStudioNavbarContextDto}. */
  public static void appendNavbar(
      final StringBuilder sb, final DevStudioNavbarContextDto context) {
    final MessageHelper messageHelper = context.getMessageHelper();
    final String title =
        DevStudioTemplateUtil.msg(
            messageHelper, DevStudioI18nConstant.KEY_TITLE, DevStudioConstant.STUDIO_TITLE);
    final String tagline =
        DevStudioTemplateUtil.msg(
            messageHelper, DevStudioI18nConstant.KEY_TAGLINE, DevStudioConstant.STUDIO_TAGLINE);
    sb.append(DevStudioHtmlMarkupConstant.SKIP_TO_MAIN_LINK)
        .append(
            CommonConstant.STR_DIV_CLASS_NAVBAR.replace(
                DevStudioHtmlMarkupConstant.TAG_DIV_OPEN_SPACE,
                DevStudioHtmlMarkupConstant.TAG_HEADER_OPEN_SPACE))
        .append(CommonConstant.STR_DIV_CLASS_BRAND);
    sb.append(CommonConstant.STR_SPAN_CLASS_LOGO_NWVMC_SPAN);
    DevStudioHeadUtil.appendNavbarTitle(sb, title, tagline);
    appendNavbarActions(sb, context);
    sb.append(DevStudioHtmlMarkupConstant.TAG_HEADER_CLOSE);
  }

  /** Appends navbar actions using the static fallback {@code Environment}. */
  public static void appendNavbarActions(
      final StringBuilder sb,
      final MessageHelper messageHelper,
      final ControllerToApiProperties frameworkProperties) {
    final DevStudioNavbarContextDto context =
        DevStudioNavbarContextDto.builder()
            .messageHelper(messageHelper)
            .frameworkProperties(frameworkProperties)
            .swaggerUiEnabled(resolveSwaggerUiEnabled(null))
            .build();
    appendNavbarActions(sb, context);
  }

  /** Appends navbar online status badge, language switcher, Swagger link, and Telemetry link. */
  public static void appendNavbarActions(
      final StringBuilder sb, final DevStudioNavbarContextDto context) {
    final MessageHelper messageHelper = context.getMessageHelper();
    final ControllerToApiProperties frameworkProperties = context.getFrameworkProperties();
    final String activeLang = DevStudioTemplateUtil.resolveActiveLanguageTag(messageHelper);
    final String status =
        DevStudioTemplateUtil.msg(
            messageHelper,
            DevStudioI18nConstant.KEY_STATUS_ONLINE,
            DevStudioConstant.STUDIO_STATUS_ONLINE);
    final String langLabel =
        DevStudioTemplateUtil.msg(
            messageHelper,
            DevStudioI18nConstant.KEY_LANG_LABEL,
            DevStudioI18nConstant.DEF_LANG_LABEL);
    final String swagger =
        DevStudioTemplateUtil.msg(
            messageHelper,
            DevStudioI18nConstant.KEY_NAV_SWAGGER,
            DevStudioConstant.BTN_OPEN_SWAGGER);
    final String telemetry =
        DevStudioTemplateUtil.msg(
            messageHelper,
            DevStudioI18nConstant.KEY_NAV_TELEMETRY,
            DevStudioConstant.BTN_OPEN_TELEMETRY);
    sb.append(CommonConstant.STR_DIV_STYLE_DISPLAY_FLEX_ALIGN_ITEMS_C);
    appendVersionBadgeIfVisible(sb, frameworkProperties);
    sb.append(CommonConstant.STR_SPAN_CLASS_BADGE_ONLINE)
        .append(DevStudioHeadUtil.escapeHtml(status))
        .append(CommonConstant.STR_SPAN);
    DevStudioHeadUtil.appendLanguageSelector(sb, activeLang, langLabel);
    if (context.isSwaggerUiEnabled()) {
      appendNavButton(sb, DevStudioConstant.URL_SWAGGER_UI, swagger);
    }
    appendNavButton(sb, DevStudioConstant.URL_TELEMETRY, telemetry);
    sb.append(CommonConstant.STR_DIV_2);
  }

  /** Appends the framework version badge unless {@code hideFrameworkFingerprint} is enabled. */
  public static void appendVersionBadgeIfVisible(
      final StringBuilder sb, final ControllerToApiProperties frameworkProperties) {
    if (frameworkProperties.getStudio().isHideFrameworkFingerprint()) {
      return;
    }
    final String versionBadge =
        DevStudioConstant.STUDIO_VERSION_PREFIX
            + FrameworkVersionUtil.resolveVersion()
            + DevStudioConstant.STUDIO_VERSION_SUFFIX;
    sb.append(DevStudioHtmlMarkupConstant.CARD_BADGE_OPEN)
        .append(DevStudioHeadUtil.escapeHtml(versionBadge))
        .append(DevStudioHtmlMarkupConstant.SPAN_CLOSE);
  }

  /** Appends a secondary target-blank navigation button in the header. */
  public static void appendNavButton(
      final StringBuilder sb, final String href, final String label) {
    sb.append(CommonConstant.STR_A_HREF)
        .append(DevStudioHeadUtil.escapeHtml(href))
        .append(
            CommonConstant.STR_CLASS_BTN_BTN_SECONDARY_TARGET_BLANK.replace(
                DevStudioHtmlMarkupConstant.ATTR_TARGET_BLANK,
                DevStudioHtmlMarkupConstant.ATTR_TARGET_BLANK_SAFE))
        .append(DevStudioHeadUtil.escapeHtml(label))
        .append(CommonConstant.STR_A);
  }
}
