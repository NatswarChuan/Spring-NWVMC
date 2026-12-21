package io.github.natswarchuan.common.util;

import io.github.natswarchuan.common.constant.CommonConstant;
import java.io.File;
import java.io.IOException;
import java.net.JarURLConnection;
import java.net.URL;
import java.net.URLConnection;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Enumeration;
import java.util.List;
import java.util.Objects;
import java.util.jar.JarEntry;
import java.util.jar.JarFile;
import lombok.extern.slf4j.Slf4j;

/**
 * Pure Java utility scanning filesystem directories and JAR archives for class names.
 *
 * @author NatswarChuan
 * @version 0.0.1
 * @since 2026-11-14
 */
@Slf4j
public final class ClasspathEntryScannerUtil {

  private ClasspathEntryScannerUtil() {
    throw new UnsupportedOperationException(CommonConstant.MSG_UTILITY_CLASS);
  }

  /**
   * Discovers all class names under the given base package across all classpath URLs.
   *
   * @param basePackage base package name
   * @return list of discovered fully qualified class names
   */
  public static List<String> discoverClassNamesForPackage(final String basePackage) {
    final List<String> indexed = AotIndexResourceUtil.lookupIndexedClassNames(basePackage);
    if (!indexed.isEmpty()) {
      return indexed;
    }
    final List<String> discovered = new ArrayList<>();
    final String packagePath = basePackage.replace('.', '/');
    final ClassLoader classLoader = Thread.currentThread().getContextClassLoader();
    if (Objects.isNull(classLoader)) {
      return discovered;
    }
    try {
      final Enumeration<URL> resources = classLoader.getResources(packagePath);
      while (resources.hasMoreElements()) {
        final URL resource = resources.nextElement();
        discovered.addAll(collectClassNamesFromUrl(resource, basePackage));
      }
    } catch (final IOException ex) {
      log.warn(
          CommonConstant.STR_CLASSPATH_SCANNING_FAILED_FOR_PACKAG, basePackage, ex.getMessage(), ex);
    }
    return discovered;
  }

  /**
   * Collects class names from a single classpath URL resource (directory or JAR).
   *
   * @param resource classpath URL
   * @param basePackage base package name
   * @return list of discovered fully qualified class names
   */
  public static List<String> collectClassNamesFromUrl(
      final URL resource, final String basePackage) {
    final String protocol = resource.getProtocol();
    if (Objects.equals(protocol, CommonConstant.PROTOCOL_FILE)) {
      final File directory = resolveDirectoryFromUrl(resource);
      final List<String> classNames = new ArrayList<>();
      collectDirectoryClassNames(directory, basePackage, classNames);
      return classNames;
    }
    if (Objects.equals(protocol, CommonConstant.PROTOCOL_JAR)) {
      final String packagePath = basePackage.replace('.', '/');
      return collectJarClassNames(resource, packagePath);
    }
    if (NestedJarScannerUtil.isNestedJarUrl(resource)) {
      final String packagePath = basePackage.replace('.', '/');
      return NestedJarScannerUtil.collectNestedJarClassNames(resource, packagePath);
    }
    return new ArrayList<>();
  }

  /**
   * Resolves a local filesystem directory from a file protocol URL.
   *
   * @param resource file protocol URL
   * @return resolved File instance
   */
  public static File resolveDirectoryFromUrl(final URL resource) {
    try {
      return new File(resource.toURI());
    } catch (final Exception uriEx) {
      String decodedPath = URLDecoder.decode(resource.getFile(), StandardCharsets.UTF_8);
      if (isWindowsLeadingSlashPath(decodedPath)) {
        decodedPath = decodedPath.substring(CommonConstant.ONE);
      }
      return new File(decodedPath);
    }
  }

  /**
   * Checks if a decoded URL file path has a Windows leading slash before the drive letter.
   *
   * @param path decoded file path
   * @return true if leading slash should be stripped
   */
  public static boolean isWindowsLeadingSlashPath(final String path) {
    if (Objects.isNull(path)) {
      return false;
    }
    if (!path.startsWith(CommonConstant.SLASH_SEPARATOR)) {
      return false;
    }
    if (path.length() <= CommonConstant.TWO) {
      return false;
    }
    return path.charAt(CommonConstant.TWO) == CommonConstant.COLON_CHAR;
  }

  /**
   * Recursively collects fully qualified class names from a filesystem directory.
   *
   * @param directory current directory
   * @param currentPackage package name corresponding to directory
   * @param classNames accumulator list of class names
   */
  public static void collectDirectoryClassNames(
      final File directory, final String currentPackage, final List<String> classNames) {
    if (Objects.isNull(directory)) {
      return;
    }
    if (!directory.exists()) {
      return;
    }
    if (!directory.isDirectory()) {
      return;
    }
    final File[] files = directory.listFiles();
    if (Objects.isNull(files)) {
      return;
    }
    for (final File file : files) {
      processSingleDirectoryEntry(file, currentPackage, classNames);
    }
  }

  /**
   * Processes a single file or subdirectory during directory traversal.
   *
   * @param file file or directory entry
   * @param currentPackage current package name
   * @param classNames accumulator list
   */
  public static void processSingleDirectoryEntry(
      final File file, final String currentPackage, final List<String> classNames) {
    if (file.isDirectory()) {
      collectDirectoryClassNames(
          file, currentPackage + CommonConstant.DOT_SEPARATOR + file.getName(), classNames);
      return;
    }
    final String fileName = file.getName();
    if (fileName.endsWith(CommonConstant.CLASS_FILE_SUFFIX)) {
      final int endIdx = fileName.length() - CommonConstant.CLASS_FILE_SUFFIX.length();
      final String className =
          currentPackage
              + CommonConstant.DOT_SEPARATOR
              + fileName.substring(CommonConstant.ZERO, endIdx);
      classNames.add(className);
    }
  }

  /**
   * Collects fully qualified class names matching a package prefix from a JAR resource URL.
   *
   * @param jarUrl JAR resource URL
   * @param packagePath slash-separated package path
   * @return list of discovered class names
   */
  public static List<String> collectJarClassNames(final URL jarUrl, final String packagePath) {
    final List<String> classNames = new ArrayList<>();
    try {
      final URLConnection connection = jarUrl.openConnection();
      if (connection instanceof JarURLConnection jarConnection) {
        jarConnection.setUseCaches(false);
        try (final JarFile connectedJar = jarConnection.getJarFile()) {
          collectClassNamesFromJarFile(connectedJar, packagePath, classNames);
        }
      }
    } catch (final Exception connectionEx) {
      log.debug(
          CommonConstant.STR_JAR_URLCONNECTION_SCANNING_FALLBACK,
          jarUrl,
          connectionEx.getMessage(),
          connectionEx);
    }
    if (!classNames.isEmpty()) {
      return classNames;
    }
    if (NestedJarScannerUtil.isNestedJarUrl(jarUrl)) {
      return NestedJarScannerUtil.collectNestedJarClassNames(jarUrl, packagePath);
    }
    final String jarFilePath = extractJarFilePath(jarUrl.getFile());
    String decodedJarPath = URLDecoder.decode(jarFilePath, StandardCharsets.UTF_8);
    if (isWindowsLeadingSlashPath(decodedJarPath)) {
      decodedJarPath = decodedJarPath.substring(CommonConstant.ONE);
    }
    try (final JarFile jarFile = new JarFile(decodedJarPath)) {
      collectClassNamesFromJarFile(jarFile, packagePath, classNames);
    } catch (final Exception ex) {
      log.debug(CommonConstant.STR_JAR_SCANNING_FAILED_FOR, decodedJarPath, ex.getMessage(), ex);
    }
    return classNames;
  }

  /**
   * Iterates over entries in a {@link JarFile} and collects matching class names.
   *
   * @param jarFile target JAR archive
   * @param packagePath slash-separated package path
   * @param classNames accumulator list
   */
  public static void collectClassNamesFromJarFile(
      final JarFile jarFile, final String packagePath, final List<String> classNames) {
    if (Objects.isNull(jarFile)) {
      return;
    }
    final Enumeration<JarEntry> entries = jarFile.entries();
    while (entries.hasMoreElements()) {
      final JarEntry entry = entries.nextElement();
      addJarEntryIfMatchingClass(entry, packagePath, classNames);
    }
  }

  /**
   * Extracts the filesystem path of a JAR archive from a JAR URL file specification.
   *
   * @param filePart URL file part
   * @return extracted JAR file path
   */
  public static String extractJarFilePath(final String filePart) {
    final int separatorIdx = filePart.indexOf(CommonConstant.JAR_URL_SEPARATOR);
    if (separatorIdx <= CommonConstant.ZERO) {
      return filePart;
    }
    int startIdx = CommonConstant.ZERO;
    if (filePart.startsWith(CommonConstant.FILE_URL_PREFIX)) {
      startIdx = CommonConstant.FILE_URL_PREFIX.length();
    }
    if (filePart.startsWith(CommonConstant.NESTED_URL_PREFIX)) {
      startIdx = CommonConstant.NESTED_URL_PREFIX.length();
    }
    String extracted = filePart.substring(startIdx, separatorIdx);
    if (extracted.endsWith(CommonConstant.SLASH_SEPARATOR)) {
      extracted =
          extracted.substring(CommonConstant.ZERO, extracted.length() - CommonConstant.ONE);
    }
    return extracted;
  }

  /**
   * Adds a JAR entry's class name to the accumulator if it belongs to the target package.
   *
   * @param entry JAR entry
   * @param packagePath slash-separated package path
   * @param classNames accumulator list
   */
  public static void addJarEntryIfMatchingClass(
      final JarEntry entry, final String packagePath, final List<String> classNames) {
    if (entry.isDirectory()) {
      return;
    }
    String entryName = entry.getName();
    if (entryName.startsWith(CommonConstant.BOOT_INF_CLASSES_PREFIX)) {
      entryName = entryName.substring(CommonConstant.BOOT_INF_CLASSES_PREFIX.length());
    }
    if (!entryName.startsWith(packagePath)) {
      return;
    }
    if (!entryName.endsWith(CommonConstant.CLASS_FILE_SUFFIX)) {
      return;
    }
    final int endIdx = entryName.length() - CommonConstant.CLASS_FILE_SUFFIX.length();
    final String className = entryName.substring(CommonConstant.ZERO, endIdx).replace('/', '.');
    classNames.add(className);
  }
}

