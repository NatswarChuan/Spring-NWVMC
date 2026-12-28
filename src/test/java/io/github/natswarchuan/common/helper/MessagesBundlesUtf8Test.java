package io.github.natswarchuan.common.helper;

import static org.assertj.core.api.Assertions.assertThat;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Locale;
import org.junit.jupiter.api.Test;
import org.springframework.context.support.ReloadableResourceBundleMessageSource;

/**
 * Verifies all 21 {@code i18n/messages*.properties} bundles load cleanly as UTF-8 via Spring's
 * {@link ReloadableResourceBundleMessageSource} with {@code Idempotency-Key} guidance and zero
 * mojibake or mismatched opening smart quotes.
 *
 * @author NatswarChuan
 * @version 0.1.6
 * @since 2026-12-28
 */
public class MessagesBundlesUtf8Test {

  private static final List<String> ALL_LOCALES =
      List.of(
          "en", "zh", "hi", "es", "fr", "ar", "bn", "pt", "ru", "ur", "id", "de", "ja", "vi", "ko",
          "tr", "it", "th", "fa", "pl");

  @Test
  public void testAllTwentyOneBundlesLoadCleanlyAsUtf8() {
    final ReloadableResourceBundleMessageSource source =
        new ReloadableResourceBundleMessageSource();
    source.setBasename("classpath:i18n/messages");
    source.setDefaultEncoding(StandardCharsets.UTF_8.name());
    source.setFallbackToSystemLocale(false);

    for (final String tag : ALL_LOCALES) {
      final Locale locale = Locale.forLanguageTag(tag);
      final String missingKey = source.getMessage("error.idempotency.key_missing", null, locale);
      assertThat(missingKey).contains("Idempotency-Key").doesNotContain("\uFFFD");
      final String initPrompt = source.getMessage("studio.tester.output.init", null, locale);
      assertThat(initPrompt).isNotBlank().doesNotContain("\uFFFD");
      assertThat(initPrompt).doesNotStartWith("Click \u2019");
    }
    assertThat(source.getMessage("studio.aria.jwt", null, Locale.forLanguageTag("vi")))
        .contains("Bearer JWT")
        .isNotEqualTo("Bearer JWT Token");
    assertThat(source.getMessage("error.idempotency.conflict", null, Locale.forLanguageTag("tr")))
        .contains("e\u015fg\u00fc\u00e7l\u00fcl\u00fck");
  }
}
