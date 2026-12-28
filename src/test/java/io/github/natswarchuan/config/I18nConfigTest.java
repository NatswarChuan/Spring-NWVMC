package io.github.natswarchuan.config;

import static org.assertj.core.api.Assertions.assertThat;

import io.github.natswarchuan.common.helper.MessageHelper;
import io.github.natswarchuan.config.properties.ControllerToApiProperties;
import java.util.Locale;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * Unit tests verifying {@link I18nConfig} and multilingual message resolution.
 *
 * @author NatswarChuan
 * @version 0.0.1
 * @since 2026-11-07
 */
class I18nConfigTest {

  @Test
  @DisplayName("Should resolve messages correctly across global locales including en, vi, ja, zh, es, fr, de, ru, ar, hi, bn, id, ko")
  void testMultilingualResolution() {
    final ControllerToApiProperties properties = new ControllerToApiProperties();
    final I18nConfig config = new I18nConfig(properties);
    final Object localeResolver = config.localeResolver();
    assertThat(localeResolver).isNotNull();

    final Object messageSource = config.messageSource();
    assertThat(messageSource).isNotNull();

    final MessageHelper helper = new MessageHelper(messageSource);
    final String[] emptyArgs = new String[0];

    // English
    final String enMsg = helper.getMessageForLocale("error.validation.failed", emptyArgs, Locale.ENGLISH);
    assertThat(enMsg).isEqualTo("Input validation failed");

    // Vietnamese
    final String viMsg = helper.getMessageForLocale("error.validation.failed", emptyArgs, Locale.forLanguageTag("vi"));
    assertThat(viMsg).isEqualTo("Kiểm tra tính hợp lệ dữ liệu đầu vào thất bại");

    // Japanese
    final String jaMsg = helper.getMessageForLocale("error.validation.failed", emptyArgs, Locale.JAPANESE);
    assertThat(jaMsg).isEqualTo("入力データの検証に失敗しました");

    // Chinese
    final String zhMsg = helper.getMessageForLocale("error.validation.failed", emptyArgs, Locale.CHINESE);
    assertThat(zhMsg).isEqualTo("数据输入校验失败");

    // Spanish
    final String esMsg = helper.getMessageForLocale("error.validation.failed", emptyArgs, Locale.forLanguageTag("es"));
    assertThat(esMsg).isEqualTo("Error en la validación de los datos de entrada");

    // French
    final String frMsg = helper.getMessageForLocale("error.validation.failed", emptyArgs, Locale.FRENCH);
    assertThat(frMsg).isEqualTo("La validation des donn\u00e9es d\u2019entr\u00e9e a \u00e9chou\u00e9");

    // German
    final String deMsg = helper.getMessageForLocale("error.validation.failed", emptyArgs, Locale.GERMAN);
    assertThat(deMsg).isEqualTo("Eingabedatenvalidierung fehlgeschlagen");

    // Russian
    final String ruMsg = helper.getMessageForLocale("error.validation.failed", emptyArgs, Locale.forLanguageTag("ru"));
    assertThat(ruMsg).isEqualTo("Ошибка проверки входных данных");

    // Arabic
    final String arMsg = helper.getMessageForLocale("error.validation.failed", emptyArgs, Locale.forLanguageTag("ar"));
    assertThat(arMsg).isNotEmpty();

    // Hindi
    final String hiMsg = helper.getMessageForLocale("error.validation.failed", emptyArgs, Locale.forLanguageTag("hi"));
    assertThat(hiMsg).isNotEmpty();

    // Bengali
    final String bnMsg = helper.getMessageForLocale("error.validation.failed", emptyArgs, Locale.forLanguageTag("bn"));
    assertThat(bnMsg).isNotEmpty();

    // Indonesian
    final String idMsg = helper.getMessageForLocale("error.validation.failed", emptyArgs, Locale.forLanguageTag("id"));
    assertThat(idMsg).isEqualTo("Validasi data masukan gagal");

    // Korean
    final String koMsg = helper.getMessageForLocale("error.validation.failed", emptyArgs, Locale.KOREAN);
    assertThat(koMsg).isEqualTo("입력 데이터 유효성 검증에 실패했습니다");
  }

  @Test
  @DisplayName("Should interpolate parameters across locales")
  void testParameterInterpolation() {
    final ControllerToApiProperties properties = new ControllerToApiProperties();
    final I18nConfig config = new I18nConfig(properties);
    final MessageHelper helper = new MessageHelper(config.messageSource());
    final String[] args = new String[]{"Order", "0194e1a0"};

    final String en = helper.getMessageForLocale("error.resource.not.found", args, Locale.ENGLISH);
    assertThat(en).contains("Order not found with identifier: 0194e1a0");

    final String vi = helper.getMessageForLocale("error.resource.not.found", args, Locale.forLanguageTag("vi"));
    assertThat(vi).contains("Không tìm thấy thực thể Order với mã định danh: 0194e1a0");

    final String ja = helper.getMessageForLocale("error.resource.not.found", args, Locale.JAPANESE);
    assertThat(ja).contains("識別子 0194e1a0 のエンティティ Order が見つかりません");

    final String zh = helper.getMessageForLocale("error.resource.not.found", args, Locale.CHINESE);
    assertThat(zh).contains("未找到标识符为 0194e1a0 的实体 Order");

    final String es = helper.getMessageForLocale("error.resource.not.found", args, Locale.forLanguageTag("es"));
    assertThat(es).contains("No se encontró el recurso Order con el identificador: 0194e1a0");
  }
}
