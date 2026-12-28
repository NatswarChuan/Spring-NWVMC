package io.github.natswarchuan.common.util;

import io.github.natswarchuan.common.constant.AotConstant;
import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.core.annotation.AutoComponent;
import io.github.natswarchuan.core.annotation.AutoConfigurationBean;
import io.github.natswarchuan.core.annotation.AutoRestController;
import io.github.natswarchuan.core.annotation.AutoService;
import io.github.natswarchuan.core.annotation.CustomEndpoint;
import io.github.natswarchuan.core.annotation.ServiceOverride;
import jakarta.persistence.Embeddable;
import jakarta.persistence.Entity;
import jakarta.persistence.MappedSuperclass;
import java.lang.reflect.Method;
import java.util.LinkedHashSet;
import java.util.Objects;
import java.util.Set;

/**
 * Pure Java discovery helper locating {@link AutoRestController}, {@link Entity}, {@link
 * MappedSuperclass}, and {@link Embeddable} types for Spring AOT without importing Spring types.
 *
 * @author NatswarChuan
 * @version 0.1.6
 * @since 2026-12-21
 */
public final class AotDiscoveryScanUtil {

  private AotDiscoveryScanUtil() {
    throw new UnsupportedOperationException(CommonConstant.MSG_UTILITY_CLASS);
  }

  /** Resolves deduplicated base packages from defaults plus {@code spring.nwvmc.aot.scan-packages}. */
  public static Set<String> resolveScanPackages() {
    final Set<String> packages = new LinkedHashSet<>(AotConstant.DEFAULT_SCAN_PACKAGES);
    final String customPackages = System.getProperty(AotConstant.PROPERTY_AOT_SCAN_PACKAGES);
    if (Objects.isNull(customPackages)) {
      return packages;
    }
    for (final String candidate : customPackages.split(CommonConstant.COMMA_SEPARATOR)) {
      final String trimmed = candidate.trim();
      if (!trimmed.isEmpty()) {
        packages.add(trimmed);
      }
    }
    return packages;
  }

  /** Scans base packages for {@link AutoRestController} contracts using the TCCL. */
  public static Set<Class<?>> discoverControllers(final Set<String> scanPackages) {
    return discoverControllers(scanPackages, Thread.currentThread().getContextClassLoader());
  }

  /** Scans base packages for {@link AutoRestController} contracts using {@code classLoader}. */
  public static Set<Class<?>> discoverControllers(
      final Set<String> scanPackages, final ClassLoader classLoader) {
    final Set<Class<?>> controllers = new LinkedHashSet<>();
    for (final String basePackage : scanPackages) {
      controllers.addAll(
          PureJavaClasspathScannerUtil.scanPackageForAnnotatedTypes(
              basePackage, AutoRestController.class, classLoader));
    }
    return controllers;
  }

  /** Scans base packages for JPA types using the TCCL. */
  public static Set<Class<?>> discoverJpaTypes(final Set<String> scanPackages) {
    return discoverJpaTypes(scanPackages, Thread.currentThread().getContextClassLoader());
  }

  /** Scans base packages for JPA types using {@code classLoader}. */
  public static Set<Class<?>> discoverJpaTypes(
      final Set<String> scanPackages, final ClassLoader classLoader) {
    final Set<Class<?>> entities = new LinkedHashSet<>();
    for (final String basePackage : scanPackages) {
      entities.addAll(
          PureJavaClasspathScannerUtil.scanPackageForAnnotatedClasses(
              basePackage, Entity.class, classLoader));
      entities.addAll(
          PureJavaClasspathScannerUtil.scanPackageForAnnotatedClasses(
              basePackage, MappedSuperclass.class, classLoader));
      entities.addAll(
          PureJavaClasspathScannerUtil.scanPackageForAnnotatedClasses(
              basePackage, Embeddable.class, classLoader));
    }
    return entities;
  }

  /** Scans base packages for framework-managed host bean stereotypes using the TCCL. */
  public static Set<Class<?>> discoverManagedHostBeans(final Set<String> scanPackages) {
    return discoverManagedHostBeans(scanPackages, Thread.currentThread().getContextClassLoader());
  }

  /** Scans base packages for framework-managed host bean stereotypes using {@code classLoader}. */
  public static Set<Class<?>> discoverManagedHostBeans(
      final Set<String> scanPackages, final ClassLoader classLoader) {
    final Set<Class<?>> beans = new LinkedHashSet<>();
    for (final String basePackage : scanPackages) {
      beans.addAll(
          PureJavaClasspathScannerUtil.scanPackageForAnnotatedClasses(
              basePackage, AutoConfigurationBean.class, classLoader));
      beans.addAll(
          PureJavaClasspathScannerUtil.scanPackageForAnnotatedClasses(
              basePackage, AutoComponent.class, classLoader));
      beans.addAll(
          PureJavaClasspathScannerUtil.scanPackageForAnnotatedClasses(
              basePackage, AutoService.class, classLoader));
    }
    return beans;
  }

  /**
   * Collects non-{@link Void} DTO and target bean classes declared on {@link AutoRestController},
   * type/method {@link ServiceOverride}, and method {@link CustomEndpoint} annotations.
   */
  public static Set<Class<?>> discoverControllerReferencedTypes(
      final Set<Class<?>> controllers) {
    final Set<Class<?>> referenced = new LinkedHashSet<>();
    for (final Class<?> controller : controllers) {
      addAutoRestDtoTypes(referenced, controller.getAnnotation(AutoRestController.class));
      addServiceOverrideTarget(referenced, controller.getAnnotation(ServiceOverride.class));
      collectMethodLevelReferencedTypes(referenced, controller);
    }
    return referenced;
  }

  /** Collects target beans and signature classes from {@code @ServiceOverride}/{@code @CustomEndpoint} methods. */
  public static void collectMethodLevelReferencedTypes(
      final Set<Class<?>> referenced, final Class<?> controller) {
    for (final Method method : controller.getMethods()) {
      addServiceOverrideTarget(referenced, method.getAnnotation(ServiceOverride.class));
      if (Objects.nonNull(method.getAnnotation(CustomEndpoint.class))) {
        addMethodSignatureClasses(referenced, method);
      }
    }
  }

  /** Adds concrete return and parameter classes from an annotated endpoint method. */
  public static void addMethodSignatureClasses(
      final Set<Class<?>> referenced, final Method method) {
    addIfNonVoid(referenced, method.getReturnType());
    for (final Class<?> paramType : method.getParameterTypes()) {
      addIfNonVoid(referenced, paramType);
    }
  }

  /** Adds non-{@link Void} read/create/update DTO types from {@link AutoRestController}. */
  public static void addAutoRestDtoTypes(
      final Set<Class<?>> referenced, final AutoRestController annotation) {
    if (Objects.isNull(annotation)) {
      return;
    }
    addIfNonVoid(referenced, annotation.readDto());
    addIfNonVoid(referenced, annotation.createDto());
    addIfNonVoid(referenced, annotation.updateDto());
  }

  /** Adds non-{@link Void} target bean class from {@link ServiceOverride}. */
  public static void addServiceOverrideTarget(
      final Set<Class<?>> referenced, final ServiceOverride annotation) {
    if (Objects.isNull(annotation)) {
      return;
    }
    addIfNonVoid(referenced, annotation.targetBean());
  }

  /** Appends {@code candidate} to {@code target} when non-null and not {@link Void#TYPE}. */
  public static void addIfNonVoid(final Set<Class<?>> target, final Class<?> candidate) {
    if (Objects.isNull(candidate)) {
      return;
    }
    if (!Objects.equals(candidate, Void.class)) {
      if (!Objects.equals(candidate, Void.TYPE)) {
        target.add(candidate);
      }
    }
  }

  /** Returns {@code true} for non-primitive, non-enum, non-interface, non-JDK concrete types. */
  public static boolean isInspectableUserType(final Class<?> candidate) {
    if (Objects.isNull(candidate)) {
      return false;
    }
    if (candidate.isPrimitive()) {
      return false;
    }
    if (candidate.isEnum()) {
      return false;
    }
    if (candidate.isInterface()) {
      return false;
    }
    return !candidate.getName().startsWith(AotConstant.PREFIX_JAVA_PACKAGE);
  }
}
