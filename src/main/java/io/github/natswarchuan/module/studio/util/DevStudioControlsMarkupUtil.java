package io.github.natswarchuan.module.studio.util;

import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.common.helper.MessageHelper;
import io.github.natswarchuan.module.studio.constant.DevStudioHtmlMarkupConstant;
import io.github.natswarchuan.module.studio.constant.DevStudioI18nConstant;

/**
 * Pure Java utility rendering Developer Live Studio authentication strip, copy controls, and
 * request executor form controls with accessible {@code aria-label} attributes.
 *
 * @author NatswarChuan
 * @version 0.1.4
 * @since 2026-12-21
 */
public final class DevStudioControlsMarkupUtil {

  private DevStudioControlsMarkupUtil() {
    throw new UnsupportedOperationException(CommonConstant.MSG_UTILITY_CLASS);
  }

  /** Appends localized tester heading, instructions, JWT strip, and Copy Token/cURL controls. */
  public static void appendTesterHeaderAndAuthBar(
      final StringBuilder sb, final MessageHelper messageHelper) {
    final String title = msg(messageHelper, DevStudioI18nConstant.KEY_TESTER_TITLE, DevStudioI18nConstant.DEF_TESTER_TITLE);
    final String desc = msg(messageHelper, DevStudioI18nConstant.KEY_TESTER_DESC, DevStudioI18nConstant.DEF_TESTER_DESC);
    sb.append(DevStudioHtmlMarkupConstant.H3_TESTER_OPEN).append(esc(title)).append(DevStudioHtmlMarkupConstant.H3_CLOSE);
    sb.append(DevStudioHtmlMarkupConstant.P_DESC_OPEN).append(esc(desc)).append(DevStudioHtmlMarkupConstant.P_CLOSE);
    appendAuthActionButtons(sb, messageHelper);
  }

  /** Appends JWT generation, copy controls, accessible token input, and status badge. */
  public static void appendAuthActionButtons(
      final StringBuilder sb, final MessageHelper messageHelper) {
    final String btnJwt = msg(messageHelper, DevStudioI18nConstant.KEY_TESTER_BTN_JWT, DevStudioI18nConstant.DEF_TESTER_BTN_JWT);
    final String btnCopyToken = msg(messageHelper, DevStudioI18nConstant.KEY_BTN_COPY_TOKEN, DevStudioI18nConstant.DEF_BTN_COPY_TOKEN);
    final String btnCopyCurl = msg(messageHelper, DevStudioI18nConstant.KEY_BTN_COPY_CURL, DevStudioI18nConstant.DEF_BTN_COPY_CURL);
    final String phJwt = msg(messageHelper, DevStudioI18nConstant.KEY_TESTER_PH_JWT, DevStudioI18nConstant.DEF_TESTER_PH_JWT);
    final String ariaJwt = msg(messageHelper, DevStudioI18nConstant.KEY_ARIA_JWT, DevStudioI18nConstant.DEF_ARIA_JWT);
    sb.append(CommonConstant.STR_DIV_STYLE_DISPLAY_FLEX_FLEX_WRAP_WRA_2);
    sb.append(DevStudioHtmlMarkupConstant.BTN_JWT_OPEN).append(esc(btnJwt)).append(DevStudioHtmlMarkupConstant.BUTTON_CLOSE);
    sb.append(DevStudioHtmlMarkupConstant.BTN_COPY_TOKEN_OPEN).append(esc(btnCopyToken)).append(DevStudioHtmlMarkupConstant.BUTTON_CLOSE);
    sb.append(DevStudioHtmlMarkupConstant.BTN_COPY_CURL_OPEN).append(esc(btnCopyCurl)).append(DevStudioHtmlMarkupConstant.BUTTON_CLOSE);
    sb.append(DevStudioHtmlMarkupConstant.INPUT_JWT_OPEN).append(esc(phJwt))
        .append(DevStudioHtmlMarkupConstant.ATTR_ARIA_LABEL_CLOSE).append(DevStudioHtmlMarkupConstant.ATTR_ARIA_LABEL_OPEN)
        .append(esc(ariaJwt)).append(DevStudioHtmlMarkupConstant.INPUT_JWT_CLOSE);
    sb.append(CommonConstant.STR_SPAN_ID_JWT_STATUS_BADGE_STYLE_FONT)
        .append(DevStudioHtmlMarkupConstant.COPY_TOAST_SPAN)
        .append(CommonConstant.STR_DIV_2);
  }

  /** Appends HTTP method selector, URL box, Execute button, request body area, and output panel. */
  public static void appendRequestExecutorControls(
      final StringBuilder sb, final MessageHelper messageHelper) {
    appendMethodAndUrlRow(sb, messageHelper);
    appendBodyAndOutputPanels(sb, messageHelper);
  }

  /** Appends HTTP method select box, target URL input, and Execute trigger button. */
  public static void appendMethodAndUrlRow(
      final StringBuilder sb, final MessageHelper messageHelper) {
    final String ariaMethod = msg(messageHelper, DevStudioI18nConstant.KEY_ARIA_METHOD, DevStudioI18nConstant.DEF_ARIA_METHOD);
    final String phUrl = msg(messageHelper, DevStudioI18nConstant.KEY_TESTER_PH_URL, DevStudioI18nConstant.DEF_TESTER_PH_URL);
    final String ariaUrl = msg(messageHelper, DevStudioI18nConstant.KEY_ARIA_URL, DevStudioI18nConstant.DEF_ARIA_URL);
    final String btnExec = msg(messageHelper, DevStudioI18nConstant.KEY_TESTER_EXECUTE, DevStudioI18nConstant.DEF_TESTER_EXECUTE);
    final String methodSelect =
        CommonConstant.STR_SELECT_ID_HTTP_METHOD_SELECT_STYLE_B.replace(
            DevStudioHtmlMarkupConstant.ATTR_HTTP_METHOD_SELECT_ID,
            DevStudioHtmlMarkupConstant.ATTR_HTTP_METHOD_SELECT_ARIA_PREFIX
                + esc(ariaMethod)
                + DevStudioHtmlMarkupConstant.ATTR_ARIA_LABEL_CLOSE);
    sb.append(CommonConstant.STR_DIV_STYLE_DISPLAY_FLEX_GAP_0_75REM_M).append(methodSelect);
    sb.append(DevStudioHtmlMarkupConstant.INPUT_TEST_OPEN).append(esc(phUrl))
        .append(DevStudioHtmlMarkupConstant.ATTR_ARIA_LABEL_CLOSE).append(DevStudioHtmlMarkupConstant.ATTR_ARIA_LABEL_OPEN)
        .append(esc(ariaUrl)).append(DevStudioHtmlMarkupConstant.INPUT_TEST_CLOSE);
    sb.append(DevStudioHtmlMarkupConstant.BTN_EXECUTE_OPEN).append(esc(btnExec))
        .append(DevStudioHtmlMarkupConstant.BUTTON_CLOSE).append(CommonConstant.STR_DIV_2);
  }

  /** Appends request JSON textarea and bidi-isolated live output container. */
  public static void appendBodyAndOutputPanels(
      final StringBuilder sb, final MessageHelper messageHelper) {
    final String phBody = msg(messageHelper, DevStudioI18nConstant.KEY_TESTER_PH_BODY, DevStudioI18nConstant.DEF_TESTER_PH_BODY);
    final String ariaBody = msg(messageHelper, DevStudioI18nConstant.KEY_ARIA_BODY, DevStudioI18nConstant.DEF_ARIA_BODY);
    final String outInit = msg(messageHelper, DevStudioI18nConstant.KEY_TESTER_OUTPUT_INIT, DevStudioI18nConstant.DEF_TESTER_OUTPUT_INIT);
    sb.append(CommonConstant.STR_DIV_STYLE_MARGIN_BOTTOM_1REM);
    sb.append(DevStudioHtmlMarkupConstant.TEXTAREA_BODY_OPEN).append(esc(phBody))
        .append(DevStudioHtmlMarkupConstant.ATTR_ARIA_LABEL_CLOSE).append(DevStudioHtmlMarkupConstant.ATTR_ARIA_LABEL_OPEN)
        .append(esc(ariaBody)).append(DevStudioHtmlMarkupConstant.TEXTAREA_BODY_CLOSE).append(CommonConstant.STR_DIV_2);
    sb.append(DevStudioHtmlMarkupConstant.PRE_OUTPUT_OPEN).append(esc(outInit)).append(DevStudioHtmlMarkupConstant.PRE_OUTPUT_CLOSE);
  }

  /** Resolves a localized Studio label via {@link DevStudioTemplateUtil}. */
  public static String msg(
      final MessageHelper messageHelper, final String key, final String fallback) {
    return DevStudioTemplateUtil.msg(messageHelper, key, fallback);
  }

  /** Escapes HTML special characters for safe attribute and element rendering. */
  public static String esc(final String raw) {
    return DevStudioHeadUtil.escapeHtml(raw);
  }
}
