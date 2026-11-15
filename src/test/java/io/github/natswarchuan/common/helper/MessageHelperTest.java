package io.github.natswarchuan.common.helper;

import static org.assertj.core.api.Assertions.assertThat;

import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.common.constant.I18nContextConstant;
import io.github.natswarchuan.common.util.LocaleContextUtil;
import io.github.natswarchuan.module.studio.constant.DevStudioI18nConstant;
import io.github.natswarchuan.module.studio.util.DevStudioDiagnosticsUtil;
import java.util.Locale;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.context.support.ReloadableResourceBundleMessageSource;

/**
 * Unit tests verifying {@link MessageHelper} across all 20 packaged locales, thread-local binding,
 * reflective host MessageSource resolution, and deterministic fallback behavior.
 *
 * @author NatswarChuan
 * @version 0.0.1
 * @since 2026-11-15
 */
class MessageHelperTest {

  @AfterEach
  void tearDown() {
    DevStudioDiagnosticsUtil.clearMissingI18nKeys();
    LocaleContextUtil.clearLocale();
  }

  @Test
  @DisplayName("Should resolve Studio and container error keys across all 20 supported languages")
  void shouldResolveAll20LanguagesFromPackagedBundles() {
    final MessageHelper helper = new MessageHelper();
    for (final String tag : DevStudioI18nConstant.STUDIO_LANG_CODES) {
      helper.setLocale(Locale.forLanguageTag(tag));
      final String title =
          helper.getMessage(DevStudioI18nConstant.KEY_TITLE, new String[CommonConstant.ZERO]);
      final String err404 =
          helper.getMessage(
              I18nContextConstant.KEY_ERR_CONTAINER_404, new String[CommonConstant.ZERO]);
      assertThat(title).isNotBlank().isNotEqualTo(DevStudioI18nConstant.KEY_TITLE);
      assertThat(err404).isNotBlank().isNotEqualTo(I18nContextConstant.KEY_ERR_CONTAINER_404);
    }
  }

  @Test
  @DisplayName("Should share thread-local Locale via LocaleContextUtil across distinct MessageHelper instances")
  void shouldShareLocaleAcrossHelperInstances() {
    final MessageHelper filterScopeHelper = new MessageHelper();
    final MessageHelper viewScopeHelper = new MessageHelper();
    filterScopeHelper.setLocale(Locale.forLanguageTag("vi"));

    final String viTitle =
        viewScopeHelper.getMessageOrDefault(
            DevStudioI18nConstant.KEY_TITLE, new String[CommonConstant.ZERO], "fallback");
    assertThat(viTitle).contains("Trực Tiếp");

    filterScopeHelper.clearLocale();
    final String enTitle =
        viewScopeHelper.getMessageOrDefault(
            DevStudioI18nConstant.KEY_TITLE, new String[CommonConstant.ZERO], "fallback");
    assertThat(enTitle).isEqualTo("Spring-NWVMC Developer Live Studio");
  }

  @Test
  @DisplayName("Should resolve parameterized messages via host MessageSource reflection and return fallback on unknown keys")
  void shouldDelegateHostMessageSourceAndReturnFallback() {
    final ReloadableResourceBundleMessageSource source = new ReloadableResourceBundleMessageSource();
    source.setBasename("classpath:i18n/messages");
    source.setDefaultEncoding("UTF-8");
    final MessageHelper helper = new MessageHelper(source);

    final String jaErr =
        helper.getMessageForLocale(
            "error.resource.not.found", new String[] {"Order", "99"}, Locale.JAPANESE);
    assertThat(jaErr).contains("Order").contains("99");

    assertThat(helper.getMessageOrDefault("missing.key.999", null, "Default Fallback"))
        .isEqualTo("Default Fallback");
    assertThat(helper.getMessageOrDefault(null, null, "Null Fallback")).isEqualTo("Null Fallback");
    assertThat(helper.getMessageOrDefault("../secrets.yml", null, "Safe Fallback"))
        .isEqualTo("Safe Fallback");
    assertThat(helper.getMessageForLocale("${user.dir}", null, Locale.ENGLISH)).isEmpty();
  }

  @Test
  @DisplayName("Should record unresolved safe bundle keys into DevStudioDiagnosticsUtil registry")
  void shouldRecordMissingSafeKeysForStudioDiagnostics() {
    DevStudioDiagnosticsUtil.clearMissingI18nKeys();
    final MessageHelper helper = new MessageHelper();

    final String result =
        helper.getMessageForLocale("studio.dx.missing.telemetry.key", null, Locale.ENGLISH);

    assertThat(result).isEqualTo("studio.dx.missing.telemetry.key");
    assertThat(DevStudioDiagnosticsUtil.snapshotMissingI18nKeys())
        .contains("studio.dx.missing.telemetry.key");
  }
}

