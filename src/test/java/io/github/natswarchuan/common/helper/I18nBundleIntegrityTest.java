package io.github.natswarchuan.common.helper;

import static org.assertj.core.api.Assertions.assertThat;

import io.github.natswarchuan.module.studio.constant.DevStudioI18nConstant;
import java.io.IOException;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.text.MessageFormat;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Properties;
import java.util.Set;
import java.util.TreeSet;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * Integrity test validating UTF-8 encoding, keyset parity, non-empty values, zero mojibake
 * replacement characters, constant-to-bundle error-key completeness, and MessageFormat apostrophe
 * safety across all 21 i18n bundles.
 *
 * @author NatswarChuan
 * @version 0.1.2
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
      assertThat(locVal)
          .withFailMessage(() -> "Legacy B1 reference detected for key=" + key + " in " + bundleName)
          .doesNotContain(" B1");
      assertThat(locVal)
          .withFailMessage(
              () -> "Stale storefront-products URL detected for key=" + key + " in " + bundleName)
          .doesNotContain("/api/v1/storefront-products");
      assertThat(extractPlaceholderIndices(locVal))
          .withFailMessage(
              () -> "Placeholder mismatch for key=" + key + " in " + bundleName)
          .isEqualTo(extractPlaceholderIndices(baseVal));

      assertParameterizedFormatClean(bundleName, key, locVal);
    }
  }

  /**
   * Verifies every parameterized template interpolates all placeholders cleanly via {@link
   * MessageFormat} without stripping apostrophes in French/Italian contractions.
   *
   * @param bundleName properties filename
   * @param key i18n property key
   * @param template raw template string
   */
  public void assertParameterizedFormatClean(
      final String bundleName, final String key, final String template) {
    if (template.contains("''")) {
      assertThat(template)
          .withFailMessage(() -> "Literal double apostrophe '' detected for " + key + " in " + bundleName)
          .doesNotContain("''");
    }
    if (bundleName.equals("messages_fr.properties")) {
      assertThat(template)
          .withFailMessage(() -> "Raw ASCII apostrophe detected for " + key + " in " + bundleName)
          .doesNotContain("'");
    }
    if (bundleName.equals("messages_it.properties")) {
      assertThat(template)
          .withFailMessage(() -> "Raw ASCII apostrophe detected for " + key + " in " + bundleName)
          .doesNotContain("'");
    }
    if (bundleName.equals("messages_tr.properties")) {
      assertThat(template)
          .withFailMessage(() -> "Raw ASCII apostrophe detected for " + key + " in " + bundleName)
          .doesNotContain("'");
    }
    final List<String> indices = extractPlaceholderIndices(template);
    if (indices.isEmpty()) {
      return;
    }
    final String formatted = MessageFormat.format(template, "ARG_ZERO", "ARG_ONE");
    assertThat(formatted)
        .withFailMessage(() -> "Uninterpolated {0} placeholder for key=" + key + " in " + bundleName)
        .doesNotContain("{0}");
    if (indices.contains("1")) {
      assertThat(formatted)
          .withFailMessage(
              () -> "Uninterpolated {1} placeholder for key=" + key + " in " + bundleName)
          .doesNotContain("{1}");
    }
  }

  @Test
  @DisplayName("Every error.* key defined in main Constant classes exists in all 21 bundles")
  public void everyErrorConstantKeyExistsInBaseBundle() throws IOException {
    final Path basePath = Paths.get("src", "main", "resources", "i18n", "messages.properties");
    final Properties baseProps = loadBundleProperties(basePath);
    final Path srcMain = Paths.get("src", "main", "java");
    final Pattern errorKeyPattern = Pattern.compile("\"(error\\.[a-z0-9._-]+)\"");
    final Set<String> discoveredKeys = new TreeSet<>();
    try (Stream<Path> walk = Files.walk(srcMain)) {
      final List<Path> constantFiles =
          walk.filter(p -> p.getFileName().toString().endsWith("Constant.java")).toList();
      for (final Path file : constantFiles) {
        final String content = Files.readString(file, StandardCharsets.UTF_8);
        final Matcher matcher = errorKeyPattern.matcher(content);
        while (matcher.find()) {
          final String candidateKey = matcher.group(1);
          if (!candidateKey.endsWith(".")) {
            discoveredKeys.add(candidateKey);
          }
        }
      }
    }
    assertThat(discoveredKeys).isNotEmpty();
    for (final String key : discoveredKeys) {
      assertThat(baseProps.containsKey(key))
          .withFailMessage(() -> "Missing runtime error key in messages.properties: " + key)
          .isTrue();
    }

    final MessageHelper messageHelper = new MessageHelper(null);
    final String frNotFound =
        messageHelper.getMessageForLocale(
            "error.resource.not.found", new String[] {"Order", "123"}, Locale.FRENCH);
    assertThat(frNotFound).contains("l\u2019identifiant").contains("Order").contains("123");
    final String itCb =
        messageHelper.getMessageForLocale(
            "error.service.circuit.breaker.open", new String[] {"Catalog"}, Locale.ITALIAN);
    assertThat(itCb).contains("L\u2019interruttore").contains("Catalog");
    final String frAria =
        messageHelper.getMessageForLocale("studio.aria.url", new String[0], Locale.FRENCH);
    assertThat(frAria).contains("d\u2019acc\u00e8s").doesNotContain("''");

    final String plIdem =
        messageHelper.getMessageForLocale(
            "error.idempotency.conflict", new String[0], Locale.forLanguageTag("pl"));
    assertThat(plIdem).contains("\u017c\u0105danie");
    final String paramMsg =
        messageHelper.getMessageForLocale(
            "error.parameter.invalid", new String[] {"sort", "invalid syntax"}, Locale.ENGLISH);
    assertThat(paramMsg).contains("sort").contains("invalid syntax");
    final String conflictMsg =
        messageHelper.getMessageForLocale(
            "error.resource.conflict", new String[] {"sku", "already exists"}, Locale.ENGLISH);
    assertThat(conflictMsg).contains("sku").contains("already exists");

    final org.springframework.context.support.ResourceBundleMessageSource hostSource =
        new org.springframework.context.support.ResourceBundleMessageSource();
    hostSource.setBasename("i18n/messages");
    hostSource.setDefaultEncoding(StandardCharsets.UTF_8.name());
    hostSource.setAlwaysUseMessageFormat(true);
    final MessageHelper hostAware = new MessageHelper(hostSource);
    final String hostFr =
        hostAware.getMessageForLocale(
            "error.resource.not.found", new String[] {"Order", "456"}, Locale.FRENCH);
    assertThat(hostFr).contains("l\u2019identifiant").contains("Order").contains("456");
    final String hostFrAria =
        hostAware.getMessageForLocale("studio.aria.url", new String[0], Locale.FRENCH);
    assertThat(hostFrAria).contains("d\u2019acc\u00e8s").doesNotContain("''");
  }

  @Test
  @DisplayName("Every studio.* key defined in DevStudioI18nConstant exists in base bundle")
  public void everyStudioConstantKeyExistsInBaseBundle() throws IOException {
    final Path basePath = Paths.get("src", "main", "resources", "i18n", "messages.properties");
    final Properties baseProps = loadBundleProperties(basePath);
    final Path studioConst =
        Paths.get(
            "src",
            "main",
            "java",
            "io",
            "github",
            "natswarchuan",
            "module",
            "studio",
            "constant",
            "DevStudioI18nConstant.java");
    final String content = Files.readString(studioConst, StandardCharsets.UTF_8);
    final Matcher matcher = Pattern.compile("\"(studio\\.[a-z0-9._-]+)\"").matcher(content);
    while (matcher.find()) {
      final String key = matcher.group(1);
      if (key.endsWith(".")) {
        continue;
      }
      assertThat(baseProps.containsKey(key))
          .withFailMessage(() -> "Missing studio i18n key in messages.properties: " + key)
          .isTrue();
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
