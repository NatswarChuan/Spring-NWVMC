package io.github.natswarchuan.module.studio.util;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import io.github.natswarchuan.common.constant.I18nContextConstant;
import io.github.natswarchuan.common.helper.MessageHelper;
import io.github.natswarchuan.common.util.LocaleContextUtil;
import io.github.natswarchuan.config.properties.ControllerToApiProperties;
import java.lang.reflect.Constructor;
import java.lang.reflect.InvocationTargetException;
import java.util.Locale;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * Unit tests verifying bounded missing-key telemetry and HTML DX strip rendering in {@link
 * DevStudioDiagnosticsUtil}.
 *
 * @author NatswarChuan
 * @version 0.0.2
 * @since 2026-11-15
 */
class DevStudioDiagnosticsUtilTest {

  @BeforeEach
  void setUp() {
    DevStudioDiagnosticsUtil.clearMissingI18nKeys();
    LocaleContextUtil.setLocale(Locale.forLanguageTag("ar"));
  }

  @AfterEach
  void tearDown() {
    DevStudioDiagnosticsUtil.clearMissingI18nKeys();
    LocaleContextUtil.clearLocale();
  }

  @Test
  @DisplayName("Should forbid reflective instantiation of DevStudioDiagnosticsUtil")
  void shouldForbidUtilityInstantiation() throws NoSuchMethodException {
    final Constructor<DevStudioDiagnosticsUtil> ctor =
        DevStudioDiagnosticsUtil.class.getDeclaredConstructor();
    ctor.setAccessible(true);
    assertThatThrownBy(ctor::newInstance)
        .isInstanceOf(InvocationTargetException.class)
        .hasCauseInstanceOf(UnsupportedOperationException.class);
  }

  @Test
  @DisplayName("Should bound missing i18n key registry to MAX_MISSING_KEY_RECORDS capacity")
  void shouldEnforceBoundedMissingKeyRegistry() {
    DevStudioDiagnosticsUtil.recordMissingI18nKey(null);
    assertThat(DevStudioDiagnosticsUtil.snapshotMissingI18nKeys()).isEmpty();

    for (int i = 0; i < I18nContextConstant.MAX_MISSING_KEY_RECORDS + 25; i++) {
      DevStudioDiagnosticsUtil.recordMissingI18nKey("studio.missing.key." + i);
    }
    assertThat(DevStudioDiagnosticsUtil.snapshotMissingI18nKeys())
        .hasSize(I18nContextConstant.MAX_MISSING_KEY_RECORDS);
  }

  @Test
  @DisplayName("Should omit diagnostics bar when disabled and render escaped warning strip when enabled")
  void shouldRenderI18nDiagnosticsBannerConditionally() {
    final ControllerToApiProperties props = new ControllerToApiProperties();
    final MessageHelper helper = new MessageHelper();
    final StringBuilder disabledBuffer = new StringBuilder();

    DevStudioDiagnosticsUtil.appendI18nDiagnosticsBanner(disabledBuffer, helper, props);
    assertThat(disabledBuffer.toString()).isEmpty();

    props.getStudio().setShowI18nDiagnostics(true);
    final StringBuilder cleanBuffer = new StringBuilder();
    DevStudioDiagnosticsUtil.appendI18nDiagnosticsBanner(cleanBuffer, helper, props);
    assertThat(cleanBuffer.toString())
        .contains("id=\"studioI18nDiagBar\"")
        .contains("ar")
        .contains("rtl")
        .contains(": <strong>0</strong></span>")
        .doesNotContain("Missing keys:");

    DevStudioDiagnosticsUtil.recordMissingI18nKey("<script>alert(1)</script>");
    final StringBuilder warnBuffer = new StringBuilder();
    DevStudioDiagnosticsUtil.appendI18nDiagnosticsBanner(warnBuffer, helper, props);
    assertThat(warnBuffer.toString())
        .contains("(1):")
        .contains("&lt;script&gt;alert(1)&lt;/script&gt;")
        .doesNotContain("<script>alert(1)</script>");

    LocaleContextUtil.setLocale(Locale.ENGLISH);
    final StringBuilder enBuffer = new StringBuilder();
    DevStudioDiagnosticsUtil.appendI18nDiagnosticsBanner(enBuffer, helper, props);
    assertThat(enBuffer.toString())
        .contains("Missing keys (1):")
        .contains("i18n DX")
        .contains("Bundles");
  }
}
