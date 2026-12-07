package io.github.natswarchuan.common.helper;

import static org.assertj.core.api.Assertions.assertThat;

import io.github.natswarchuan.module.studio.constant.DevStudioI18nConstant;
import java.io.IOException;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;
import java.util.Properties;
import java.util.Set;
import java.util.TreeSet;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * Integrity test validating UTF-8 encoding, keyset parity, non-empty values, zero mojibake
 * replacement characters, and placeholder index consistency across all 21 i18n bundles.
 *
 * @author NatswarChuan
 * @version 0.1.1
 * @since 2026-12-03
 */
public class I18nBundleIntegrityTest {

  @Test
  @DisplayName("All 21 i18n message bundles maintain full key, UTF-8, and placeholder parity")
  public void all21BundlesMaintainExactParityAndCleanEncoding() throws IOException {
    final Path i18nDir = Paths.get("src", "main", "resources", "i18n");
    final Path basePath = i18nDir.resolve("messages.properties");
    assertThat(Files.exists(basePath)).isTrue();

    final Properties baseProps = loadBundleProperties(basePath);
    assertThat(baseProps).isNotEmpty();
    final Set<String> baseKeys = baseProps.stringPropertyNames();

    final List<String> codes = DevStudioI18nConstant.STUDIO_LANG_CODES;
    assertThat(codes).hasSize(20);

    for (final String code : codes) {
      final Path langPath = i18nDir.resolve("messages_" + code + ".properties");
      assertThat(Files.exists(langPath))
          .withFailMessage(() -> "Missing language bundle: " + langPath)
          .isTrue();

      final Properties localizedProps = loadBundleProperties(langPath);
      final Set<String> localizedKeys = localizedProps.stringPropertyNames();
      assertThat(localizedKeys)
          .withFailMessage(() -> "Key parity mismatch in bundle: " + langPath.getFileName())
          .isEqualTo(baseKeys);

      assertBundleEntriesValid(langPath.getFileName().toString(), baseProps, localizedProps);
    }
  }

  /**
   * Verifies every key in a localized bundle has non-blank text, zero replacement characters, and
   * matching placeholder indices compared against the base English bundle.
   *
   * @param bundleName properties filename
   * @param baseProps default base English properties
   * @param localizedProps target locale properties
   */
  public void assertBundleEntriesValid(
      final String bundleName, final Properties baseProps, final Properties localizedProps) {
    for (final String key : baseProps.stringPropertyNames()) {
      final String baseVal = baseProps.getProperty(key);
      final String locVal = localizedProps.getProperty(key);
      assertThat(locVal)
          .withFailMessage(() -> "Blank translation for key=" + key + " in " + bundleName)
          .isNotBlank();
      assertThat(locVal)
          .withFailMessage(() -> "Mojibake character detected for key=" + key + " in " + bundleName)
          .doesNotContain("\uFFFD");
      assertThat(extractPlaceholderIndices(locVal))
          .withFailMessage(
              () -> "Placeholder mismatch for key=" + key + " in " + bundleName)
          .isEqualTo(extractPlaceholderIndices(baseVal));
    }
  }

  /**
   * Loads a single {@code .properties} file using UTF-8 encoding.
   *
   * @param path bundle file path
   * @return loaded {@link Properties}
   * @throws IOException when reading fails
   */
  public Properties loadBundleProperties(final Path path) throws IOException {
    final Properties props = new Properties();
    try (Reader reader = Files.newBufferedReader(path, StandardCharsets.UTF_8)) {
      props.load(reader);
    }
    return props;
  }

  /**
   * Extracts sorted unique positional placeholder indices (e.g. {@code {0}}, {@code {1}}).
   *
   * @param template message format string
   * @return sorted list of placeholder indices
   */
  public List<String> extractPlaceholderIndices(final String template) {
    final Set<String> indices = new TreeSet<>();
    final Matcher matcher = Pattern.compile("\\{([0-9]+)}").matcher(template);
    while (matcher.find()) {
      indices.add(matcher.group(1));
    }
    return new ArrayList<>(indices);
  }
}
