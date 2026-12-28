package io.github.natswarchuan.module.studio.util;

import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.common.constant.I18nContextConstant;
import io.github.natswarchuan.common.helper.MessageHelper;
import io.github.natswarchuan.config.properties.ControllerToApiProperties;
import io.github.natswarchuan.module.studio.constant.DevStudioHtmlMarkupConstant;
import io.github.natswarchuan.module.studio.constant.DevStudioI18nConstant;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * Pure Java utility recording missing translation key misses in bounded memory and rendering
 * non-intrusive developer localization diagnostics inside {@code /system/studio}.
 *
 * @author NatswarChuan
 * @version 0.0.1
 * @since 2026-11-15
 */
public final class DevStudioDiagnosticsUtil {

  private DevStudioDiagnosticsUtil() {
    throw new UnsupportedOperationException(CommonConstant.MSG_UTILITY_CLASS);
  }

  /**
   * Records a safe unresolved bundle key inside bounded Studio diagnostic memory.
   *
   * @param safeCode validated bundle key missing from active locale bundle
   */
  public static void recordMissingI18nKey(final String safeCode) {
    if (Objects.isNull(safeCode)) {
      return;
    }
    if (I18nContextConstant.RECORDED_MISSING_I18N_KEYS.size()
        >= I18nContextConstant.MAX_MISSING_KEY_RECORDS) {
      return;
    }
    I18nContextConstant.RECORDED_MISSING_I18N_KEYS.add(safeCode);
  }

  /**
   * Returns a defensive snapshot of recorded missing translation keys.
   *
   * @return list of missing bundle keys recorded since startup
   */
  public static List<String> snapshotMissingI18nKeys() {
    return new ArrayList<>(I18nContextConstant.RECORDED_MISSING_I18N_KEYS);
  }

  /**
   * Clears recorded missing translation keys (intended for deterministic unit test isolation).
   */
  public static void clearMissingI18nKeys() {
    I18nContextConstant.RECORDED_MISSING_I18N_KEYS.clear();
  }

  /**
   * Appends the localization DX status bar inside Studio when {@code showI18nDiagnostics} is true.
   *
   * @param sb destination HTML buffer
   * @param messageHelper active message helper
   * @param frameworkProperties bound framework properties
   */
  public static void appendI18nDiagnosticsBanner(
      final StringBuilder sb,
      final MessageHelper messageHelper,
      final ControllerToApiProperties frameworkProperties) {
    if (Objects.isNull(sb)) {
      return;
    }
    if (Objects.isNull(frameworkProperties)) {
      return;
    }
    if (!frameworkProperties.getStudio().isShowI18nDiagnostics()) {
      return;
    }
    final String activeLang = DevStudioTemplateUtil.resolveActiveLanguageTag(messageHelper);
    final List<String> missingKeys = snapshotMissingI18nKeys();
    final String lblMissing =
        DevStudioTemplateUtil.msg(
            messageHelper,
            DevStudioI18nConstant.KEY_DIAG_MISSING,
            DevStudioI18nConstant.DEF_DIAG_MISSING);
    sb.append(DevStudioHtmlMarkupConstant.DIAG_BAR_OPEN);
    appendDiagLocaleAndDirection(sb, messageHelper, activeLang);
    appendMissingKeysSummary(sb, missingKeys, lblMissing);
    sb.append(DevStudioHtmlMarkupConstant.DIAG_BAR_CLOSE);
  }

  /** Appends escaped locale, text direction, and bundle-count badges to the diagnostics bar. */
  public static void appendDiagLocaleAndDirection(
      final StringBuilder sb, final MessageHelper messageHelper, final String activeLang) {
    final String direction = DevStudioHeadUtil.resolveDirection(activeLang);
    final String lblLocale =
        DevStudioTemplateUtil.msg(
            messageHelper,
            DevStudioI18nConstant.KEY_DIAG_LOCALE,
            DevStudioI18nConstant.DEF_DIAG_LOCALE);
    final String lblDir =
        DevStudioTemplateUtil.msg(
            messageHelper, DevStudioI18nConstant.KEY_DIAG_DIR, DevStudioI18nConstant.DEF_DIAG_DIR);
    final String lblBundles =
        DevStudioTemplateUtil.msg(
            messageHelper,
            DevStudioI18nConstant.KEY_DIAG_BUNDLES,
            DevStudioI18nConstant.DEF_DIAG_BUNDLES);
    sb.append(DevStudioHtmlMarkupConstant.DIAG_BAR_LOCALE_PREFIX)
        .append(DevStudioHeadUtil.escapeHtml(lblLocale))
        .append(DevStudioHtmlMarkupConstant.DIAG_BAR_LABEL_VALUE_OPEN)
        .append(DevStudioHeadUtil.escapeHtml(activeLang))
        .append(DevStudioHtmlMarkupConstant.DIAG_BAR_DIR_PREFIX)
        .append(DevStudioHeadUtil.escapeHtml(lblDir))
        .append(DevStudioHtmlMarkupConstant.DIAG_BAR_DIR_VALUE_OPEN)
        .append(DevStudioHeadUtil.escapeHtml(direction))
        .append(DevStudioHtmlMarkupConstant.DIAG_BAR_DIR_PREFIX)
        .append(DevStudioHeadUtil.escapeHtml(lblBundles))
        .append(DevStudioHtmlMarkupConstant.DIAG_BAR_LOCALES_VALUE);
  }

  /**
   * Appends either a zero-missing badge or an escaped missing-key list inside the DX telemetry
   * strip using default English missing label.
   *
   * @param sb destination HTML buffer
   * @param missingKeys snapshot of missing i18n keys
   */
  public static void appendMissingKeysSummary(
      final StringBuilder sb, final List<String> missingKeys) {
    appendMissingKeysSummary(sb, missingKeys, DevStudioI18nConstant.DEF_DIAG_MISSING);
  }

  /**
   * Appends either a zero-missing badge or an escaped missing-key list with localized label.
   *
   * @param sb destination HTML buffer
   * @param missingKeys snapshot of missing i18n keys
   * @param missingLabel localized label text
   */
  public static void appendMissingKeysSummary(
      final StringBuilder sb, final List<String> missingKeys, final String missingLabel) {
    if (missingKeys.isEmpty()) {
      sb.append(DevStudioHtmlMarkupConstant.DIAG_BAR_MISSING_ZERO_OPEN)
          .append(DevStudioHeadUtil.escapeHtml(missingLabel))
          .append(DevStudioHtmlMarkupConstant.DIAG_BAR_MISSING_ZERO_CLOSE);
      return;
    }
    final String joined =
        String.join(DevStudioHtmlMarkupConstant.DIAG_BAR_COMMA_SPACE, missingKeys);
    sb.append(DevStudioHtmlMarkupConstant.DIAG_BAR_MISSING_WARN_PREFIX)
        .append(DevStudioHeadUtil.escapeHtml(missingLabel))
        .append(DevStudioHtmlMarkupConstant.DIAG_BAR_MISSING_WARN_OPEN_COUNT)
        .append(missingKeys.size())
        .append(DevStudioHtmlMarkupConstant.DIAG_BAR_MISSING_WARN_MID)
        .append(DevStudioHeadUtil.escapeHtml(joined))
        .append(DevStudioHtmlMarkupConstant.DIAG_BAR_MISSING_WARN_CLOSE);
  }
}
