package io.github.natswarchuan.common.util;

import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.common.constant.ReflectionCacheConstant;
import io.github.natswarchuan.common.dto.TextAndScannerContextDto;
import java.io.File;
import java.lang.annotation.Annotation;
import java.net.URL;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.ConcurrentHashMap;
import java.util.jar.JarEntry;
import java.util.jar.JarFile;

/**
 * Universal Pure Java classpath scanner locating annotated interfaces and classes using
 * ClassLoader-scoped weak caches and zero compile-time external scanner dependencies.
 *
 * @author NatswarChuan
 * @version 0.1.6
 * @since 2026-11-07
 */
public final class PureJavaClasspathScannerUtil {

  private PureJavaClasspathScannerUtil() {
    throw new UnsupportedOperationException(CommonConstant.MSG_UTILITY_CLASS);
  }

  /** Scans a base package for annotated interfaces using the TCCL. */
  public static List<Class<?>> scanPackageForAnnotatedInterfaces(
      final String basePackage, final Class<? extends Annotation> annotationClass) {
    return scanPackageForAnnotatedInterfaces(
        basePackage, annotationClass, Thread.currentThread().getContextClassLoader());
  }

  /** Scans a base package for annotated interfaces using an explicit {@link ClassLoader}. */
  public static List<Class<?>> scanPackageForAnnotatedInterfaces(
      final String basePackage,
      final Class<? extends Annotation> annotationClass,
      final ClassLoader classLoader) {
    final List<Class<?>> interfaces = new ArrayList<>();
    for (final Class<?> candidate :
        scanPackageForAnnotatedTypes(basePackage, annotationClass, classLoader)) {
      if (candidate.isInterface()) {
        interfaces.add(candidate);
      }
    }
    return interfaces;
  }

  /** Scans a base package for concrete annotated classes using the TCCL. */
  public static List<Class<?>> scanPackageForAnnotatedClasses(
      final String basePackage, final Class<? extends Annotation> annotationClass) {
    return scanPackageForAnnotatedClasses(
        basePackage, annotationClass, Thread.currentThread().getContextClassLoader());
  }

  /** Scans a base package for concrete annotated classes using an explicit {@link ClassLoader}. */
  public static List<Class<?>> scanPackageForAnnotatedClasses(
      final String basePackage,
      final Class<? extends Annotation> annotationClass,
      final ClassLoader classLoader) {
    final List<Class<?>> concreteClasses = new ArrayList<>();
    for (final Class<?> candidate :
        scanPackageForAnnotatedTypes(basePackage, annotationClass, classLoader)) {
      if (isConcreteManageableClass(candidate)) {
        concreteClasses.add(candidate);
      }
    }
    return concreteClasses;
  }

  /** Returns {@code true} when {@code candidate} is a concrete non-enum, non-annotation class. */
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

  /** Scans a base package for annotated types using the TCCL. */
  public static List<Class<?>> scanPackageForAnnotatedTypes(
      final String basePackage, final Class<? extends Annotation> annotationClass) {
    return scanPackageForAnnotatedTypes(
        basePackage, annotationClass, Thread.currentThread().getContextClassLoader());
  }

  /** Scans a base package for annotated types using a ClassLoader-scoped weak cache. */
  public static List<Class<?>> scanPackageForAnnotatedTypes(
      final String basePackage,
      final Class<? extends Annotation> annotationClass,
      final ClassLoader classLoader) {
    final List<Class<?>> result = new ArrayList<>();
    if (Objects.isNull(basePackage)) {
      return result;
    }
    if (Objects.isNull(annotationClass)) {
      return result;
    }
    final List<String> allClassNames = resolveCachedClassNames(basePackage, classLoader);
    loadMatchingClasses(
        TextAndScannerContextDto.builder()
            .classNames(allClassNames)
            .annotationClass(annotationClass)
            .matchingClasses(result)
            .classLoader(classLoader)
            .build());
    return result;
  }

  /** Scans a base package bypassing any cached or pre-built AOT index manifest. */
  public static List<Class<?>> scanPackageBypassingIndex(
      final String basePackage,
      final Class<? extends Annotation> annotationClass,
      final ClassLoader classLoader) {
    final List<Class<?>> result = new ArrayList<>();
    if (Objects.isNull(basePackage)) {
      return result;
    }
    if (Objects.isNull(annotationClass)) {
      return result;
    }
    final List<String> allClassNames =
        ClasspathEntryScannerUtil.discoverClassNamesForPackage(basePackage, classLoader, true);
    loadMatchingClasses(
        TextAndScannerContextDto.builder()
            .classNames(allClassNames)
            .annotationClass(annotationClass)
            .matchingClasses(result)
            .classLoader(classLoader)
            .build());
    return result;
  }

  /** Resolves package class names cached per {@link ClassLoader} to prevent context bleed. */
  public static List<String> resolveCachedClassNames(
      final String basePackage, final ClassLoader classLoader) {
    if (Objects.isNull(classLoader)) {
      return ClasspathEntryScannerUtil.discoverClassNamesForPackage(basePackage, null, false);
    }
    final Map<String, List<String>> loaderCache =
        ReflectionCacheConstant.CLASSLOADER_PACKAGE_CLASS_NAMES_CACHE.computeIfAbsent(
            classLoader, key -> new ConcurrentHashMap<>());
    return loaderCache.computeIfAbsent(
        basePackage,
        pkg -> ClasspathEntryScannerUtil.discoverClassNamesForPackage(pkg, classLoader, false));
  }

  /** Discovers all class names under {@code basePackage}. */
  public static List<String> discoverClassNamesForPackage(final String basePackage) {
    return ClasspathEntryScannerUtil.discoverClassNamesForPackage(basePackage);
  }

  /** Collects class names from a single classpath URL resource. */
  public static List<String> collectClassNamesFromUrl(
      final URL resource, final String basePackage) {
    return ClasspathEntryScannerUtil.collectClassNamesFromUrl(resource, basePackage);
  }

  /** Checks if a decoded path has a Windows leading slash before the drive letter. */
  public static boolean isWindowsLeadingSlashPath(final String path) {
    return ClasspathEntryScannerUtil.isWindowsLeadingSlashPath(path);
  }

  /** Recursively collects class names from a filesystem directory. */
  public static void collectDirectoryClassNames(
      final File directory, final String currentPackage, final List<String> classNames) {
    ClasspathEntryScannerUtil.collectDirectoryClassNames(directory, currentPackage, classNames);
  }

  /** Iterates over entries in a {@link JarFile} and collects matching class names. */
  public static void collectClassNamesFromJarFile(
      final JarFile jarFile, final String packagePath, final List<String> classNames) {
    ClasspathEntryScannerUtil.collectClassNamesFromJarFile(jarFile, packagePath, classNames);
  }

  /** Extracts the filesystem path of a JAR archive from a JAR URL file specification. */
  public static String extractJarFilePath(final String filePart) {
    return ClasspathEntryScannerUtil.extractJarFilePath(filePart);
  }

  /** Adds a JAR entry's class name if it belongs to the target package. */
  public static void addJarEntryIfMatchingClass(
      final JarEntry entry, final String packagePath, final List<String> classNames) {
    ClasspathEntryScannerUtil.addJarEntryIfMatchingClass(entry, packagePath, classNames);
  }

  /** Loads candidate classes via the TCCL matching the target annotation. */
  public static void loadMatchingClasses(
      final List<String> classNames,
      final Class<? extends Annotation> annotationClass,
      final List<Class<?>> result) {
    loadMatchingClasses(
        TextAndScannerContextDto.builder()
            .classNames(classNames)
            .annotationClass(annotationClass)
            .matchingClasses(result)
            .classLoader(Thread.currentThread().getContextClassLoader())
            .build());
  }

  /** Loads candidate classes via context DTO matching the target annotation. */
  public static void loadMatchingClasses(final TextAndScannerContextDto ctx) {
    if (Objects.isNull(ctx)) {
      return;
    }
    if (Objects.isNull(ctx.getClassNames())) {
      return;
    }
    for (final String className : ctx.getClassNames()) {
      loadAndAddIfAnnotated(
          TextAndScannerContextDto.builder()
              .className(className)
              .classLoader(ctx.getClassLoader())
              .annotationClass(ctx.getAnnotationClass())
              .matchingClasses(ctx.getMatchingClasses())
              .build());
    }
  }

  /** Loads a single candidate class by name and adds it to the result list if annotated. */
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
