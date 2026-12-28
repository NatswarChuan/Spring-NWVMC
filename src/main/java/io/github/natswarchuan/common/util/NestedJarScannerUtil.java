package io.github.natswarchuan.common.util;

import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.common.dto.TextAndScannerContextDto;
import java.io.InputStream;
import java.net.URL;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.jar.JarEntry;
import java.util.jar.JarFile;
import java.util.jar.JarInputStream;
import lombok.extern.slf4j.Slf4j;

/**
 * Pure Java classpath scanner helper reading Spring Boot 3.2+ {@code nested:} executable fat-JAR
 * URLs ({@code nested:/app.jar/!BOOT-INF/classes} and {@code BOOT-INF/lib/*.jar}).
 *
 * @author NatswarChuan
 * @version 0.1.2
 * @since 2026-12-08
 */
@Slf4j
public final class NestedJarScannerUtil {

  private NestedJarScannerUtil() {
    throw new UnsupportedOperationException(CommonConstant.MSG_UTILITY_CLASS);
  }

  /**
   * Checks whether the URL protocol or specification represents a Spring Boot {@code nested:} URL.
   *
   * @param resource candidate classpath URL
   * @return {@code true} when {@code nested:} scanning applies
   */
  public static boolean isNestedJarUrl(final URL resource) {
    if (Objects.isNull(resource)) {
      return false;
    }
    if (Objects.equals(resource.getProtocol(), CommonConstant.STR_NESTED)) {
      return true;
    }
    return resource.toExternalForm().contains(CommonConstant.NESTED_URL_PREFIX);
  }

  /**
   * Collects matching {@code .class} names from a Spring Boot {@code nested:} archive resource.
   *
   * @param resource nested JAR resource URL
   * @param packagePath slash-separated base package path
   * @return list of discovered fully qualified class names
   */
  public static List<String> collectNestedJarClassNames(
      final URL resource, final String packagePath) {
    if (Objects.isNull(resource)) {
      return new ArrayList<>();
    }
    return collectNestedJarClassNamesFromSpec(resource.toExternalForm(), packagePath);
  }

  /**
   * Collects matching {@code .class} names from a {@code nested:} URL specification string,
   * usable both inside Spring Boot fat-JAR runtimes and offline unit tests without a registered
   * {@code nested:} URL protocol handler.
   *
   * @param urlSpec external URL string pointing into a nested archive
   * @param packagePath slash-separated base package path
   * @return list of discovered fully qualified class names
   */
  public static List<String> collectNestedJarClassNamesFromSpec(
      final String urlSpec, final String packagePath) {
    final List<String> classNames = new ArrayList<>();
    if (Objects.isNull(urlSpec)) {
      return classNames;
    }
    if (urlSpec.isBlank()) {
      return classNames;
    }
    final String strippedSpec = stripUrlPrefixes(urlSpec);
    final int bangIdx = findOuterSeparatorIndex(strippedSpec);
    if (bangIdx <= CommonConstant.ZERO) {
      return classNames;
    }
    final String outerPath = decodeFilesystemPath(strippedSpec.substring(CommonConstant.ZERO, bangIdx));
    final String innerEntrySpec = resolveInnerEntrySpec(strippedSpec, bangIdx);
    readOuterArchive(
        TextAndScannerContextDto.builder()
            .outerPath(outerPath)
            .innerEntrySpec(innerEntrySpec)
            .packagePath(packagePath)
            .classNames(classNames)
            .build());
    return classNames;
  }

  /**
   * Opens the enclosing fat-JAR archive and reads either an inner nested library JAR or
   * {@code BOOT-INF/classes/} entries safely with bounded resources.
   *
   * @param ctx scanner context holding outer JAR path, inner entry spec, package path, and output
   */
  public static void readOuterArchive(final TextAndScannerContextDto ctx) {
    try (final JarFile outerJar = new JarFile(ctx.getOuterPath())) {
      if (ctx.getInnerEntrySpec().endsWith(CommonConstant.JAR_FILE_EXTENSION)) {
        scanEmbeddedJarEntry(
            TextAndScannerContextDto.builder()
                .outerJar(outerJar)
                .innerEntrySpec(ctx.getInnerEntrySpec())
                .packagePath(ctx.getPackagePath())
                .classNames(ctx.getClassNames())
                .build());
        return;
      }
      ClasspathEntryScannerUtil.collectClassNamesFromJarFile(
          outerJar, ctx.getPackagePath(), ctx.getClassNames());
    } catch (final Exception ex) {
      log.debug(CommonConstant.STR_JAR_SCANNING_FAILED_FOR, ctx.getOuterPath(), ex.getMessage(), ex);
    }
  }

  /**
   * Streams an embedded {@code BOOT-INF/lib/*.jar} entry and collects matching class names.
   *
   * @param ctx scanner context holding opened outer JAR, inner entry spec, package path, and output
   * @throws Exception if streaming fails
   */
  public static void scanEmbeddedJarEntry(final TextAndScannerContextDto ctx) throws Exception {
    final JarFile outerJar = ctx.getOuterJar();
    final JarEntry jarEntry = outerJar.getJarEntry(ctx.getInnerEntrySpec());
    if (Objects.isNull(jarEntry)) {
      return;
    }
    try (final InputStream rawStream = outerJar.getInputStream(jarEntry);
        final JarInputStream jarStream = new JarInputStream(rawStream)) {
      JarEntry innerEntry = jarStream.getNextJarEntry();
      while (Objects.nonNull(innerEntry)) {
        ClasspathEntryScannerUtil.addJarEntryIfMatchingClass(
            innerEntry, ctx.getPackagePath(), ctx.getClassNames());
        innerEntry = jarStream.getNextJarEntry();
      }
    }
  }

  /** Strips leading {@code jar:}, {@code nested:}, and {@code file:} URL scheme prefixes. */
  public static String stripUrlPrefixes(final String rawUrl) {
    String spec = rawUrl;
    if (spec.startsWith(CommonConstant.STR_JAR_COLON)) {
      spec = spec.substring(CommonConstant.STR_JAR_COLON.length());
    }
    if (spec.startsWith(CommonConstant.NESTED_URL_PREFIX)) {
      spec = spec.substring(CommonConstant.NESTED_URL_PREFIX.length());
    }
    if (spec.startsWith(CommonConstant.FILE_URL_PREFIX)) {
      spec = spec.substring(CommonConstant.FILE_URL_PREFIX.length());
    }
    return spec;
  }

  /** Finds the delimiter index separating the outer JAR archive path from inner nested paths. */
  public static int findOuterSeparatorIndex(final String strippedSpec) {
    final int slashBang = strippedSpec.indexOf(CommonConstant.NESTED_JAR_SEPARATOR);
    if (slashBang > CommonConstant.ZERO) {
      return slashBang;
    }
    return strippedSpec.indexOf(CommonConstant.JAR_URL_SEPARATOR);
  }

  /** Extracts the inner entry path inside the outer JAR without trailing package suffixes. */
  public static String resolveInnerEntrySpec(final String strippedSpec, final int bangIdx) {
    int start = bangIdx + CommonConstant.ONE;
    if (strippedSpec.startsWith(CommonConstant.NESTED_JAR_SEPARATOR, bangIdx)) {
      start = bangIdx + CommonConstant.NESTED_JAR_SEPARATOR.length();
    }
    final int nextBang = strippedSpec.indexOf(CommonConstant.JAR_URL_SEPARATOR, start);
    if (nextBang > start) {
      return strippedSpec.substring(start, nextBang);
    }
    return strippedSpec.substring(start);
  }

  /** URL-decodes a JAR path preserving literal {@code +} and stripping Windows drive slashes. */
  public static String decodeFilesystemPath(final String rawPath) {
    final String safePlus =
        rawPath.replace(CommonConstant.PLUS_CHAR_TOKEN, CommonConstant.ENCODED_PLUS_TOKEN);
    String decoded = URLDecoder.decode(safePlus, StandardCharsets.UTF_8);
    if (ClasspathEntryScannerUtil.isWindowsLeadingSlashPath(decoded)) {
      decoded = decoded.substring(CommonConstant.ONE);
    }
    return decoded;
  }

  /** Ensures a slash-separated package prefix ends with {@code /} to prevent sibling collisions. */
  public static String normalizePackagePrefix(final String packagePath) {
    if (Objects.isNull(packagePath)) {
      return CommonConstant.EMPTY_STRING;
    }
    if (packagePath.isEmpty()) {
      return packagePath;
    }
    if (packagePath.endsWith(CommonConstant.SLASH_SEPARATOR)) {
      return packagePath;
    }
    return packagePath + CommonConstant.SLASH_SEPARATOR;
  }
}
