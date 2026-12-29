package io.github.natswarchuan.common.i18n;

import static org.assertj.core.api.Assertions.assertThat;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;
import java.util.stream.Stream;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * Verifies exact key parity, zero unescaped ASCII apostrophes, localized {@code legacy:} markers,
 * and {@code 0.1.8} 503/storage keys across all 21 backend i18n bundles.
 *
 * @author NatswarChuan
 * @version 0.1.8
 * @since 2026-12-29
 */
public class I18nBundleParityAndApostropheTest {

  @Test
  @DisplayName("All 21 i18n bundles share exact 145 keys, zero ASCII apostrophes, and 0.1.8 fixes")
  public void testAllTwentyOneBundlesParityAndLinguisticFixes() throws Exception {
    final Path dir = Path.of("src/main/resources/i18n");
    final Set<String> baseKeys = readKeys(dir.resolve("messages.properties"));
    assertThat(baseKeys)
        .hasSize(145)
        .contains(
            "error.service.unavailable",
            "error.storage.method_not_allowed",
            "error.storage.config.invalid");
    try (Stream<Path> files = Files.list(dir)) {
      final List<Path> bundles =
          files
              .filter(p -> p.getFileName().toString().startsWith("messages"))
              .filter(p -> p.getFileName().toString().endsWith(".properties"))
              .toList();
      assertThat(bundles).hasSize(21);
      for (final Path bundle : bundles) {
        verifySingleBundle(bundle, baseKeys);
      }
    }
    final String tr = Files.readString(dir.resolve("messages_tr.properties"), StandardCharsets.UTF_8);
    assertThat(tr).doesNotContain("e\\u015fg\\u00fc\\u00e7l").contains("idempotent");
  }

  /** Asserts exact key parity, zero ASCII apostrophes, and non-EN localized legacy labels. */
  public void verifySingleBundle(final Path bundle, final Set<String> baseKeys) throws Exception {
    final String name = bundle.getFileName().toString();
    final Set<String> keys = readKeys(bundle);
    assertThat(keys).as(name).isEqualTo(baseKeys);
    final List<String> lines = Files.readAllLines(bundle, StandardCharsets.UTF_8);
    for (final String line : lines) {
      if (line.startsWith("#")) {
        continue;
      }
      assertThat(line).as(name + " ASCII apostrophe").doesNotContain("'");
      if (!name.equals("messages.properties")) {
        if (!name.equals("messages_en.properties")) {
          assertThat(line).as(name + " untranslated legacy").doesNotContain("(legacy:");
        }
      }
    }
  }

  /** Extracts sorted property key names from a UTF-8 {@code .properties} file. */
  public Set<String> readKeys(final Path file) throws Exception {
    final Set<String> keys = new TreeSet<>();
    for (final String line : Files.readAllLines(file, StandardCharsets.UTF_8)) {
      final String trimmed = line.trim();
      if (trimmed.isEmpty()) {
        continue;
      }
      if (trimmed.startsWith("#")) {
        continue;
      }
      final int eq = trimmed.indexOf('=');
      if (eq > 0) {
        keys.add(trimmed.substring(0, eq).trim());
      }
    }
    return keys;
  }
}
