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
    final String title =
        DevStudioTemplateUtil.msg(
            messageHelper,
            DevStudioI18nConstant.KEY_TESTER_TITLE,
            DevStudioI18nConstant.DEF_TESTER_TITLE);
    final String desc =
        DevStudioTemplateUtil.msg(
            messageHelper,
            DevStudioI18nConstant.KEY_TESTER_DESC,
            DevStudioI18nConstant.DEF_TESTER_DESC);
    final String btnJwt =
        DevStudioTemplateUtil.msg(
            messageHelper,
            DevStudioI18nConstant.KEY_TESTER_BTN_JWT,
            DevStudioI18nConstant.DEF_TESTER_BTN_JWT);
    final String phJwt =
        DevStudioTemplateUtil.msg(
            messageHelper,
            DevStudioI18nConstant.KEY_TESTER_PH_JWT,
            DevStudioI18nConstant.DEF_TESTER_PH_JWT);
    final String btnCopyToken =
        DevStudioTemplateUtil.msg(
            messageHelper,
            DevStudioI18nConstant.KEY_BTN_COPY_TOKEN,
            DevStudioI18nConstant.DEF_BTN_COPY_TOKEN);
    final String btnCopyCurl =
        DevStudioTemplateUtil.msg(
            messageHelper,
            DevStudioI18nConstant.KEY_BTN_COPY_CURL,
            DevStudioI18nConstant.DEF_BTN_COPY_CURL);
    final String ariaJwt =
        DevStudioTemplateUtil.msg(
            messageHelper, DevStudioI18nConstant.KEY_ARIA_JWT, DevStudioI18nConstant.DEF_ARIA_JWT);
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
    sb.append(DevStudioHtmlMarkupConstant.BTN_COPY_TOKEN_OPEN)
        .append(DevStudioHeadUtil.escapeHtml(btnCopyToken))
        .append(DevStudioHtmlMarkupConstant.BUTTON_CLOSE);
    sb.append(DevStudioHtmlMarkupConstant.BTN_COPY_CURL_OPEN)
        .append(DevStudioHeadUtil.escapeHtml(btnCopyCurl))
        .append(DevStudioHtmlMarkupConstant.BUTTON_CLOSE);
    sb.append(DevStudioHtmlMarkupConstant.INPUT_JWT_OPEN)
        .append(DevStudioHeadUtil.escapeHtml(phJwt))
        .append(DevStudioHtmlMarkupConstant.ATTR_ARIA_LABEL_CLOSE)
        .append(DevStudioHtmlMarkupConstant.ATTR_ARIA_LABEL_OPEN)
        .append(DevStudioHeadUtil.escapeHtml(ariaJwt))
        .append(DevStudioHtmlMarkupConstant.INPUT_JWT_CLOSE);
    sb.append(CommonConstant.STR_SPAN_ID_JWT_STATUS_BADGE_STYLE_FONT)
        .append(CommonConstant.STR_DIV_2);
  }

  /** Appends HTTP method selector, URL box, Execute button, request body area, and output panel. */
  public static void appendRequestExecutorControls(
      final StringBuilder sb, final MessageHelper messageHelper) {
    final String phUrl =
        DevStudioTemplateUtil.msg(
            messageHelper,
            DevStudioI18nConstant.KEY_TESTER_PH_URL,
            DevStudioI18nConstant.DEF_TESTER_PH_URL);
    final String btnExec =
        DevStudioTemplateUtil.msg(
            messageHelper,
            DevStudioI18nConstant.KEY_TESTER_EXECUTE,
            DevStudioI18nConstant.DEF_TESTER_EXECUTE);
    final String phBody =
        DevStudioTemplateUtil.msg(
            messageHelper,
            DevStudioI18nConstant.KEY_TESTER_PH_BODY,
            DevStudioI18nConstant.DEF_TESTER_PH_BODY);
    final String outInit =
        DevStudioTemplateUtil.msg(
            messageHelper,
            DevStudioI18nConstant.KEY_TESTER_OUTPUT_INIT,
            DevStudioI18nConstant.DEF_TESTER_OUTPUT_INIT);
    final String ariaUrl =
        DevStudioTemplateUtil.msg(
            messageHelper, DevStudioI18nConstant.KEY_ARIA_URL, DevStudioI18nConstant.DEF_ARIA_URL);
    final String ariaBody =
        DevStudioTemplateUtil.msg(
            messageHelper,
            DevStudioI18nConstant.KEY_ARIA_BODY,
            DevStudioI18nConstant.DEF_ARIA_BODY);
    sb.append(CommonConstant.STR_DIV_STYLE_DISPLAY_FLEX_GAP_0_75REM_M)
        .append(CommonConstant.STR_SELECT_ID_HTTP_METHOD_SELECT_STYLE_B);
    sb.append(DevStudioHtmlMarkupConstant.INPUT_TEST_OPEN)
        .append(DevStudioHeadUtil.escapeHtml(phUrl))
        .append(DevStudioHtmlMarkupConstant.ATTR_ARIA_LABEL_CLOSE)
        .append(DevStudioHtmlMarkupConstant.ATTR_ARIA_LABEL_OPEN)
        .append(DevStudioHeadUtil.escapeHtml(ariaUrl))
        .append(DevStudioHtmlMarkupConstant.INPUT_TEST_CLOSE);
    sb.append(DevStudioHtmlMarkupConstant.BTN_EXECUTE_OPEN)
        .append(DevStudioHeadUtil.escapeHtml(btnExec))
        .append(DevStudioHtmlMarkupConstant.BUTTON_CLOSE)
        .append(CommonConstant.STR_DIV_2);
    sb.append(CommonConstant.STR_DIV_STYLE_MARGIN_BOTTOM_1REM);
    sb.append(DevStudioHtmlMarkupConstant.TEXTAREA_BODY_OPEN)
        .append(DevStudioHeadUtil.escapeHtml(phBody))
        .append(DevStudioHtmlMarkupConstant.ATTR_ARIA_LABEL_CLOSE)
        .append(DevStudioHtmlMarkupConstant.ATTR_ARIA_LABEL_OPEN)
        .append(DevStudioHeadUtil.escapeHtml(ariaBody))
        .append(DevStudioHtmlMarkupConstant.TEXTAREA_BODY_CLOSE)
        .append(CommonConstant.STR_DIV_2);
    sb.append(DevStudioHtmlMarkupConstant.PRE_OUTPUT_OPEN)
        .append(DevStudioHeadUtil.escapeHtml(outInit))
        .append(DevStudioHtmlMarkupConstant.PRE_OUTPUT_CLOSE);
  }
}
