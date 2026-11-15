package io.github.natswarchuan.module.studio.util;

import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.common.constant.I18nContextConstant;
import io.github.natswarchuan.common.helper.MessageHelper;
import io.github.natswarchuan.config.properties.ControllerToApiProperties;
import io.github.natswarchuan.module.studio.constant.DevStudioHtmlMarkupConstant;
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
    final String direction = DevStudioHeadUtil.resolveDirection(activeLang);
    final List<String> missingKeys = snapshotMissingI18nKeys();

    sb.append(DevStudioHtmlMarkupConstant.DIAG_BAR_OPEN)
        .append(DevStudioHtmlMarkupConstant.DIAG_BAR_LOCALE_PREFIX)
        .append(DevStudioHeadUtil.escapeHtml(activeLang))
        .append(DevStudioHtmlMarkupConstant.DIAG_BAR_DIR_PREFIX)
        .append(DevStudioHeadUtil.escapeHtml(direction))
        .append(DevStudioHtmlMarkupConstant.DIAG_BAR_LOCALES_COUNT);
    appendMissingKeysSummary(sb, missingKeys);
    sb.append(DevStudioHtmlMarkupConstant.DIAG_BAR_CLOSE);
  }

  /**
   * Appends either a zero-missing badge or an escaped missing-key list inside the DX telemetry
   * strip.
   *
   * @param sb destination HTML buffer
   * @param missingKeys snapshot of missing i18n keys
   */
  public static void appendMissingKeysSummary(
      final StringBuilder sb, final List<String> missingKeys) {
    if (missingKeys.isEmpty()) {
      sb.append(DevStudioHtmlMarkupConstant.DIAG_BAR_MISSING_ZERO);
      return;
    }
    final String joined =
        String.join(DevStudioHtmlMarkupConstant.DIAG_BAR_COMMA_SPACE, missingKeys);
    sb.append(DevStudioHtmlMarkupConstant.DIAG_BAR_MISSING_WARN_PREFIX)
        .append(missingKeys.size())
        .append(DevStudioHtmlMarkupConstant.DIAG_BAR_MISSING_WARN_MID)
        .append(DevStudioHeadUtil.escapeHtml(joined))
        .append(DevStudioHtmlMarkupConstant.DIAG_BAR_MISSING_WARN_CLOSE);
  }
}
