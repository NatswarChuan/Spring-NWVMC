package io.github.natswarchuan.module.studio.util;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import io.github.natswarchuan.common.constant.I18nContextConstant;
import io.github.natswarchuan.module.studio.constant.DevStudioI18nConstant;
import java.lang.reflect.Constructor;
import java.lang.reflect.InvocationTargetException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * Unit tests verifying {@link DevStudioHeadUtil} escaping, RTL layout resolution, and 20-language
 * selector rendering.
 *
 * @author NatswarChuan
 * @version 0.0.1
 * @since 2026-11-15
 */
class DevStudioHeadUtilTest {

  @Test
  @DisplayName("Should throw UnsupportedOperationException when instantiated via reflection")
  void shouldRejectUtilityInstantiation() throws NoSuchMethodException {
    final Constructor<DevStudioHeadUtil> ctor = DevStudioHeadUtil.class.getDeclaredConstructor();
    ctor.setAccessible(true);
    assertThatThrownBy(ctor::newInstance)
        .isInstanceOf(InvocationTargetException.class)
        .hasCauseInstanceOf(UnsupportedOperationException.class);
  }

  @Test
  @DisplayName("Should resolve RTL direction for Arabic/Urdu/Persian and LTR otherwise")
  void shouldResolveDirection() {
    assertThat(DevStudioHeadUtil.resolveDirection("ar")).isEqualTo(I18nContextConstant.DIR_RTL);
    assertThat(DevStudioHeadUtil.resolveDirection("ur")).isEqualTo(I18nContextConstant.DIR_RTL);
    assertThat(DevStudioHeadUtil.resolveDirection("fa")).isEqualTo(I18nContextConstant.DIR_RTL);
    assertThat(DevStudioHeadUtil.resolveDirection("vi")).isEqualTo(I18nContextConstant.DIR_LTR);
    assertThat(DevStudioHeadUtil.resolveDirection(null)).isEqualTo(I18nContextConstant.DIR_LTR);
  }

  @Test
  @DisplayName("Should escape HTML and single-quoted JS strings safely and render 20 language options")
  void shouldEscapeMarkupAndRenderLanguageSelector() {
    assertThat(DevStudioHeadUtil.escapeHtml("<a & \"b\" 'c'>"))
        .isEqualTo("&lt;a &amp; &quot;b&quot; &#39;c&#39;&gt;");
    assertThat(DevStudioHeadUtil.escapeHtml(null)).isEmpty();
    assertThat(DevStudioHeadUtil.escapeJsSingleQuote("It's \\ ok\n\r\"</script>"))
        .isEqualTo("It\\'s \\\\ ok\\n\\r\\\"\\u003c/script\\u003e");
    assertThat(DevStudioHeadUtil.escapeJsSingleQuote(null)).isEmpty();

    final StringBuilder sb = new StringBuilder();
    DevStudioHeadUtil.appendLanguageSelector(sb, "vi", "Ngôn ngữ");
    final String selectHtml = sb.toString();
    assertThat(selectHtml).contains("id=\"langSelector\"");
    assertThat(selectHtml).contains("<option value=\"vi\" selected>Tiếng Việt (vi)</option>");
    for (final String code : DevStudioI18nConstant.STUDIO_LANG_CODES) {
      assertThat(selectHtml).contains("value=\"" + code + "\"");
    }
  }
}

