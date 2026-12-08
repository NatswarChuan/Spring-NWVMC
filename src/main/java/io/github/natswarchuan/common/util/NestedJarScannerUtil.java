package io.github.natswarchuan.common.util;

import io.github.natswarchuan.common.constant.CommonConstant;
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
    readOuterArchive(outerPath, innerEntrySpec, packagePath, classNames);
    return classNames;
  }

  /**
   * Opens the enclosing fat-JAR archive and reads either an inner nested library JAR or
   * {@code BOOT-INF/classes/} entries safely with bounded resources.
   *
   * @param outerPath filesystem path to the outer fat JAR
   * @param innerEntrySpec inner JAR entry path inside the fat JAR
   * @param packagePath slash-separated base package path
   * @param classNames accumulator list
   */
  public static void readOuterArchive(
      final String outerPath,
      final String innerEntrySpec,
      final String packagePath,
      final List<String> classNames) {
    try (final JarFile outerJar = new JarFile(outerPath)) {
      if (innerEntrySpec.endsWith(CommonConstant.JAR_FILE_EXTENSION)) {
        scanEmbeddedJarEntry(outerJar, innerEntrySpec, packagePath, classNames);
        return;
      }
      ClasspathEntryScannerUtil.collectClassNamesFromJarFile(outerJar, packagePath, classNames);
    } catch (final Exception ex) {
      log.debug(CommonConstant.STR_JAR_SCANNING_FAILED_FOR, outerPath, ex.getMessage(), ex);
    }
  }

  /**
   * Streams an embedded {@code BOOT-INF/lib/*.jar} entry and collects matching class names.
   *
   * @param outerJar opened outer fat-JAR archive
   * @param innerEntrySpec nested JAR entry path
   * @param packagePath slash-separated base package path
   * @param classNames accumulator list
   * @throws Exception if streaming fails
   */
  public static void scanEmbeddedJarEntry(
      final JarFile outerJar,
      final String innerEntrySpec,
      final String packagePath,
      final List<String> classNames)
      throws Exception {
    final JarEntry jarEntry = outerJar.getJarEntry(innerEntrySpec);
    if (Objects.isNull(jarEntry)) {
      return;
    }
    try (final InputStream rawStream = outerJar.getInputStream(jarEntry);
        final JarInputStream jarStream = new JarInputStream(rawStream)) {
      JarEntry innerEntry = jarStream.getNextJarEntry();
      while (Objects.nonNull(innerEntry)) {
        ClasspathEntryScannerUtil.addJarEntryIfMatchingClass(innerEntry, packagePath, classNames);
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

  /** URL-decodes a JAR path and strips leading Windows drive slashes when present. */
  public static String decodeFilesystemPath(final String rawPath) {
    String decoded = URLDecoder.decode(rawPath, StandardCharsets.UTF_8);
    if (ClasspathEntryScannerUtil.isWindowsLeadingSlashPath(decoded)) {
      decoded = decoded.substring(CommonConstant.ONE);
    }
    return decoded;
  }
}
