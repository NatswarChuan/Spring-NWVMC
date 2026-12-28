package io.github.natswarchuan.common.util;

import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.common.constant.ReflectionCacheConstant;
import io.github.natswarchuan.common.dto.TextAndScannerContextDto;
import java.io.File;
import java.lang.annotation.Annotation;
import java.net.URL;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.jar.JarEntry;
import java.util.jar.JarFile;

/**
 * Universal Pure Java classpath scanner locating annotated interfaces and classes.
 *
 * <p>Uses standard Java SE {@link ClassLoader} directory and JAR traversal via
 * {@link ClasspathEntryScannerUtil} with zero compile-time external scanner dependencies.
 *
 * @author NatswarChuan
 * @version 0.0.1
 * @since 2026-11-07
 */
public final class PureJavaClasspathScannerUtil {

  private PureJavaClasspathScannerUtil() {
    throw new UnsupportedOperationException(CommonConstant.MSG_UTILITY_CLASS);
  }

  /**
   * Scans a base package for all interfaces marked with the given annotation.
   *
   * @param basePackage base package path (e.g. "com.example")
   * @param annotationClass target annotation
   * @return list of matching interface classes
   */
  public static List<Class<?>> scanPackageForAnnotatedInterfaces(
      final String basePackage,
      final Class<? extends Annotation> annotationClass) {
    final List<Class<?>> allMatches = scanPackageForAnnotatedTypes(basePackage, annotationClass);
    final List<Class<?>> interfaces = new ArrayList<>();
    for (final Class<?> candidate : allMatches) {
      if (candidate.isInterface()) {
        interfaces.add(candidate);
      }
    }
    return interfaces;
  }

  /**
   * Scans a base package for all concrete classes marked with the given annotation.
   *
   * @param basePackage base package path
   * @param annotationClass target annotation
   * @return list of matching concrete classes
   */
  public static List<Class<?>> scanPackageForAnnotatedClasses(
      final String basePackage,
      final Class<? extends Annotation> annotationClass) {
    final List<Class<?>> allMatches = scanPackageForAnnotatedTypes(basePackage, annotationClass);
    final List<Class<?>> concreteClasses = new ArrayList<>();
    for (final Class<?> candidate : allMatches) {
      if (isConcreteManageableClass(candidate)) {
        concreteClasses.add(candidate);
      }
    }
    return concreteClasses;
  }

  /**
   * Checks whether a candidate class is a concrete manageable class (not interface, annotation, or enum).
   *
   * @param candidate candidate class
   * @return true if concrete class
   */
  public static boolean isConcreteManageableClass(final Class<?> candidate) {
    if (Objects.isNull(candidate)) {
      return false;
    }
    if (candidate.isInterface()) {
      return false;
    }
    if (candidate.isAnnotation()) {
      return false;
    }
    return !candidate.isEnum();
  }

  /**
   * Scans a base package for all types (both classes and interfaces) marked with the given annotation.
   *
   * @param basePackage base package path
   * @param annotationClass target annotation
   * @return list of matching classes and interfaces
   */
  public static List<Class<?>> scanPackageForAnnotatedTypes(
      final String basePackage,
      final Class<? extends Annotation> annotationClass) {
    final List<Class<?>> result = new ArrayList<>();
    if (Objects.isNull(basePackage)) {
      return result;
    }
    if (Objects.isNull(annotationClass)) {
      return result;
    }

    final List<String> allClassNames =
        ReflectionCacheConstant.PACKAGE_CLASS_NAMES_CACHE.computeIfAbsent(
            basePackage, PureJavaClasspathScannerUtil::discoverClassNamesForPackage);
    loadMatchingClasses(allClassNames, annotationClass, result);
    return result;
  }

  /**
   * Discovers all class names under the given base package across all classpath URLs.
   *
   * @param basePackage base package name
   * @return list of discovered fully qualified class names
   */
  public static List<String> discoverClassNamesForPackage(final String basePackage) {
    return ClasspathEntryScannerUtil.discoverClassNamesForPackage(basePackage);
  }

  /**
   * Collects class names from a single classpath URL resource (either directory or JAR file).
   *
   * @param resource classpath URL
   * @param basePackage base package name
   * @return list of discovered fully qualified class names
   */
  public static List<String> collectClassNamesFromUrl(
      final URL resource, final String basePackage) {
    return ClasspathEntryScannerUtil.collectClassNamesFromUrl(resource, basePackage);
  }

  /**
   * Checks if a decoded URL file path has a Windows leading slash before the drive letter.
   *
   * @param path decoded file path
   * @return true if leading slash should be stripped
   */
  public static boolean isWindowsLeadingSlashPath(final String path) {
    return ClasspathEntryScannerUtil.isWindowsLeadingSlashPath(path);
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
    ClasspathEntryScannerUtil.collectDirectoryClassNames(directory, currentPackage, classNames);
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
    ClasspathEntryScannerUtil.collectClassNamesFromJarFile(jarFile, packagePath, classNames);
  }

  /**
   * Extracts the filesystem path of a JAR archive from a JAR URL file specification.
   *
   * @param filePart URL file part
   * @return extracted JAR file path
   */
  public static String extractJarFilePath(final String filePart) {
    return ClasspathEntryScannerUtil.extractJarFilePath(filePart);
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
    ClasspathEntryScannerUtil.addJarEntryIfMatchingClass(entry, packagePath, classNames);
  }

  /**
   * Loads candidate classes by name and adds those bearing the target annotation to the result list.
   *
   * @param classNames candidate class names
   * @param annotationClass target annotation class
   * @param result output list of matching classes
   */
  public static void loadMatchingClasses(
      final List<String> classNames,
      final Class<? extends Annotation> annotationClass,
      final List<Class<?>> result) {
    final ClassLoader classLoader = Thread.currentThread().getContextClassLoader();
    for (final String className : classNames) {
      loadAndAddIfAnnotated(
          TextAndScannerContextDto.builder()
              .className(className)
              .classLoader(classLoader)
              .annotationClass(annotationClass)
              .matchingClasses(result)
              .build());
    }
  }

  /**
   * Loads a single candidate class by name and adds it to the result list if annotated.
   *
   * @param ctx scanner context holding class name, loader, marker annotation, and output list
   */
  public static void loadAndAddIfAnnotated(final TextAndScannerContextDto ctx) {
    final Class<?> candidate =
        ReflectionMetadataCacheUtil.resolveClassNoInit(ctx.getClassName(), ctx.getClassLoader());
    if (Objects.isNull(candidate)) {
      return;
    }
    if (!candidate.isAnnotationPresent(ctx.getAnnotationClass())) {
      return;
    }
    if (!ctx.getMatchingClasses().contains(candidate)) {
      ctx.getMatchingClasses().add(candidate);
    }
  }
}
