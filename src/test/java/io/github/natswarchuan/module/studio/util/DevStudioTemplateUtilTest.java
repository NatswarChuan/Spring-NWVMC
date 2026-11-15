package io.github.natswarchuan.module.studio.util;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import io.github.natswarchuan.common.helper.MessageHelper;
import io.github.natswarchuan.common.util.LocaleContextUtil;
import java.lang.reflect.Constructor;
import java.lang.reflect.InvocationTargetException;
import java.util.Iterator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * Unit tests verifying {@link DevStudioTemplateUtil} card formatting, presets, and localized script
 * globals.
 *
 * @author NatswarChuan
 * @version 0.0.1
 * @since 2026-11-15
 */
class DevStudioTemplateUtilTest {

  @AfterEach
  void tearDown() {
    LocaleContextUtil.clearLocale();
  }

  @Test
  @DisplayName("Should throw UnsupportedOperationException when instantiated via reflection")
  void shouldRejectUtilityInstantiation() throws NoSuchMethodException {
    final Constructor<DevStudioTemplateUtil> ctor =
        DevStudioTemplateUtil.class.getDeclaredConstructor();
    ctor.setAccessible(true);
    assertThatThrownBy(ctor::newInstance)
        .isInstanceOf(InvocationTargetException.class)
        .hasCauseInstanceOf(UnsupportedOperationException.class);
  }

  @Test
  @DisplayName("Should resolve active language tags with safe fallbacks")
  void shouldResolveActiveLanguageTag() {
    assertThat(DevStudioTemplateUtil.resolveActiveLanguageTag(null)).isEqualTo("en");

    final MessageHelper helper = new MessageHelper();
    LocaleContextUtil.setLocale(Locale.forLanguageTag("ja"));
    assertThat(DevStudioTemplateUtil.resolveActiveLanguageTag(helper)).isEqualTo("ja");

    LocaleContextUtil.setLocale(Locale.forLanguageTag("zz"));
    assertThat(DevStudioTemplateUtil.resolveActiveLanguageTag(helper)).isEqualTo("en");
  }

  @Test
  @DisplayName("Should render controller cards, all 8 presets, and X-Language JS handlers cleanly")
  void shouldRenderCardsPresetsAndScripts() {
    final MessageHelper helper = new MessageHelper();
    LocaleContextUtil.setLocale(Locale.forLanguageTag("vi"));
    final StringBuilder sb = new StringBuilder();
    final Map<String, String> sample = Map.of("/api/v1/orders", "Order");
    DevStudioTemplateUtil.appendControllerCard(
        sb, sample.entrySet().iterator().next(), DevStudioTemplateUtil.buildCardLabels(helper));
    DevStudioTemplateUtil.appendAllPresetButtons(sb, helper);
    DevStudioTemplateUtil.appendScriptGlobalsAndHandlers(
        sb, "vi", DevStudioTemplateUtil.buildJsMessages(helper));

    final String html = sb.toString();
    assertThat(html).contains("/api/v1/orders").contains("Trang Truy Vấn");
    assertThat(html).contains("executeStudioLink(event,this.getAttribute('href'))");
    assertThat(html).contains("loadCreateProductPreset()");
    assertThat(html).doesNotContain("\\\"skuCode\\\"");
    assertThat(html).contains("id=\"presetPolicy\"").contains("window.__STUDIO_LANG__ = 'vi'");
    assertThat(html).contains("'X-Language': window.__STUDIO_LANG__");

    final Iterator<String> exhausted = List.<String>of().iterator();
    assertThat(DevStudioTemplateUtil.nextText(exhausted)).isEmpty();
    assertThat(DevStudioTemplateUtil.nextText(null)).isEmpty();
  }
}

