package io.github.natswarchuan.module.studio.helper;

import static org.assertj.core.api.Assertions.assertThat;

import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.common.util.LocaleContextUtil;
import io.github.natswarchuan.config.properties.ControllerToApiProperties;
import io.github.natswarchuan.module.studio.constant.DevStudioI18nConstant;
import java.util.Locale;
import java.util.Map;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * Unit tests verifying {@link DevStudioHtmlBuilderHelper} multilingual HTML generation across all
 * 20 global languages.
 *
 * @author NatswarChuan
 * @version 0.0.1
 * @since 2026-11-07
 */
class DevStudioHtmlBuilderHelperTest {

  private DevStudioHtmlBuilderHelper htmlBuilderHelper;

  @BeforeEach
  void setUp() {
    LocaleContextUtil.clearLocale();
    htmlBuilderHelper = new DevStudioHtmlBuilderHelper();
  }

  @AfterEach
  void tearDown() {
    LocaleContextUtil.clearLocale();
  }

  @Test
  @DisplayName("Should build comprehensive developer live studio HTML in default English")
  void shouldBuildStudioHtml() {
    final Map<String, String> controllers =
        Map.of(
            "/api/v1/students", "Student",
            "/api/v1/products", "Product");

    final String html = htmlBuilderHelper.buildStudioHtml(controllers);

    assertThat(html).isNotNull();
    assertThat(html).contains("<!DOCTYPE html><html lang=\"en\" dir=\"ltr\">");
    assertThat(html).contains("Spring-NWVMC Developer Live Studio");
    assertThat(html).doesNotContain("v" + CommonConstant.FRAMEWORK_VERSION + " (Java 21 LTS)");
    assertThat(html).contains("ONLINE - READY");
    assertThat(html).contains("id=\"langSelector\"");
    assertThat(html).doesNotContain("/swagger-ui/index.html");
    final org.springframework.mock.env.MockEnvironment env =
        new org.springframework.mock.env.MockEnvironment()
            .withProperty("springdoc.swagger-ui.enabled", "true");
    final io.github.natswarchuan.core.bridge.RuntimeContext runtimeContext =
        org.mockito.Mockito.mock(io.github.natswarchuan.core.bridge.RuntimeContext.class);
    org.mockito.Mockito.when(
            runtimeContext.containsBean(io.github.natswarchuan.common.constant.BridgeConstant.BEAN_ENVIRONMENT))
        .thenReturn(true);
    org.mockito.Mockito.when(
            runtimeContext.getBean(io.github.natswarchuan.common.constant.BridgeConstant.BEAN_ENVIRONMENT))
        .thenReturn(env);
    final DevStudioHtmlBuilderHelper swaggerEnabledHelper =
        new DevStudioHtmlBuilderHelper(
            new io.github.natswarchuan.common.helper.MessageHelper(),
            new ControllerToApiProperties(),
            runtimeContext);
    assertThat(swaggerEnabledHelper.buildStudioHtml(controllers))
        .contains("/swagger-ui/index.html");
    assertThat(html).contains("/api/v1/system/customizers");
    assertThat(html).contains("Student");
    assertThat(html).contains("/api/v1/students");
    assertThat(html).contains("/api/v1/students/schema/typescript");
    assertThat(html).contains("/api/v1/students/schema/json");
    assertThat(html).contains("/system/studio/eject?target=Student");
    assertThat(html).contains("#047857");
    assertThat(html).contains("Live In-Browser API Tester");
    assertThat(html).contains("loadCreateProductPreset()");
    assertThat(html).doesNotContain("\\\"skuCode\\\"");
    assertThat(html).contains("executeStudioLink(event,this.getAttribute('href'))");
    assertThat(html).contains("rel=\"icon\"");
    assertThat(html).contains("async function runTest()");
    assertThat(html).contains("'X-Language': window.__STUDIO_LANG__");
    assertThat(html).endsWith("</body></html>");
  }

  @Test
  @DisplayName("Should localize Studio UI cleanly for Vietnamese, Japanese, and RTL Arabic across all 20 options")
  void shouldBuildMultilingualLocalizedStudioHtml() {
    LocaleContextUtil.setLocale(Locale.forLanguageTag("vi"));
    final String viHtml = htmlBuilderHelper.buildStudioHtml(Map.of("/api/v1/products", "Product"));
    assertThat(viHtml).contains("<html lang=\"vi\" dir=\"ltr\">");
    assertThat(viHtml).contains("<option value=\"vi\" selected>");
    assertThat(viHtml).contains("Spring-NWVMC Studio Trực Tiếp Cho Lập Trình Viên");
    assertThat(viHtml).contains("Thực Thi Truy Vấn");
    assertThat(viHtml).contains("window.__STUDIO_LANG__ = 'vi'");

    LocaleContextUtil.setLocale(Locale.forLanguageTag("ja"));
    final String jaHtml = htmlBuilderHelper.buildStudioHtml(Map.of("/api/v1/products", "Product"));
    assertThat(jaHtml).contains("<html lang=\"ja\" dir=\"ltr\">");
    assertThat(jaHtml).contains("Spring-NWVMC 開発者ライブスタジオ");
    assertThat(jaHtml).contains("クエリ実行");

    LocaleContextUtil.setLocale(Locale.forLanguageTag("ar"));
    final String arHtml = htmlBuilderHelper.buildStudioHtml(Map.of());
    assertThat(arHtml).contains("<html lang=\"ar\" dir=\"rtl\">");
    for (final String code : DevStudioI18nConstant.STUDIO_LANG_CODES) {
      assertThat(arHtml).contains("value=\"" + code + "\"");
    }
  }

  @Test
  @DisplayName("Should render localized UI cleanly across all 20 supported languages and empty map")
  void shouldSupportAll20LanguagesAndEmptyControllerMap() {
    for (final String code : DevStudioI18nConstant.STUDIO_LANG_CODES) {
      LocaleContextUtil.setLocale(Locale.forLanguageTag(code));
      final String html = htmlBuilderHelper.buildStudioHtml(null);
      assertThat(html).contains("<html lang=\"" + code + "\"");
      assertThat(html).contains("window.__STUDIO_LANG__ = '" + code + "'");
    }
    LocaleContextUtil.clearLocale();
    final String html = htmlBuilderHelper.buildStudioHtml(Map.of());
    assertThat(html).contains("Spring-NWVMC Developer Live Studio");
    assertThat(html).contains("Live In-Browser API Tester");
  }

  @Test
  @DisplayName("Should neutralize script and attribute injection payloads inside controller cards")
  void shouldNeutralizeXssPayloadsInControllerCards() {
    final String xssHtml =
        htmlBuilderHelper.buildStudioHtml(
            Map.of(
                "/api/v1/x'onmouseover='alert(1)",
                "<img src=x onerror=\"alert(1)\"><script>bad()</script>"));

    assertThat(xssHtml).doesNotContain("<script>bad()</script>");
    assertThat(xssHtml).doesNotContain("<img src=x");
    assertThat(xssHtml).doesNotContain("'onmouseover='");
    assertThat(xssHtml).contains("&lt;img src=x").contains("&#39;onmouseover=&#39;");
  }

  @Test
  @DisplayName("Should display framework version badge when hideFrameworkFingerprint is false")
  void shouldDisplayVersionBadgeWhenFingerprintVisible() {
    final ControllerToApiProperties props = new ControllerToApiProperties();
    props.getStudio().setHideFrameworkFingerprint(false);
    final DevStudioHtmlBuilderHelper visibleHelper = new DevStudioHtmlBuilderHelper(props);

    final String html = visibleHelper.buildStudioHtml(Map.of("/api/v1/products", "Product"));

    assertThat(html).contains("v" + CommonConstant.FRAMEWORK_VERSION + " (Java 21 LTS)");
  }
}
