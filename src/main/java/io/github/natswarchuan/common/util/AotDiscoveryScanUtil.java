package io.github.natswarchuan.common.util;

import io.github.natswarchuan.common.constant.AotConstant;
import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.core.annotation.AutoComponent;
import io.github.natswarchuan.core.annotation.AutoConfigurationBean;
import io.github.natswarchuan.core.annotation.AutoRestController;
import io.github.natswarchuan.core.annotation.AutoService;
import io.github.natswarchuan.core.annotation.ServiceOverride;
import jakarta.persistence.Embeddable;
import jakarta.persistence.Entity;
import jakarta.persistence.MappedSuperclass;
import java.util.LinkedHashSet;
import java.util.Objects;
import java.util.Set;

/**
 * Pure Java discovery helper locating {@link AutoRestController}, {@link Entity}, {@link
 * MappedSuperclass}, and {@link Embeddable} types for Spring AOT without importing Spring types.
 *
 * @author NatswarChuan
 * @version 0.1.4
 * @since 2026-12-21
 */
public final class AotDiscoveryScanUtil {

  private AotDiscoveryScanUtil() {
    throw new UnsupportedOperationException(CommonConstant.MSG_UTILITY_CLASS);
  }

  /**
   * Resolves deduplicated base packages from defaults plus {@code spring.nwvmc.aot.scan-packages}.
   *
   * @return ordered set of base package strings
   */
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

  /**
   * Scans the supplied base packages for {@link AutoRestController} contracts.
   *
   * @param scanPackages base packages to inspect
   * @return deduplicated controller types
   */
  public static Set<Class<?>> discoverControllers(final Set<String> scanPackages) {
    final Set<Class<?>> controllers = new LinkedHashSet<>();
    for (final String basePackage : scanPackages) {
      controllers.addAll(
          PureJavaClasspathScannerUtil.scanPackageForAnnotatedTypes(
              basePackage, AutoRestController.class));
    }
    return controllers;
  }

  /**
   * Scans the supplied base packages for JPA {@link Entity}, {@link MappedSuperclass}, and {@link
   * Embeddable} classes.
   *
   * @param scanPackages base packages to inspect
   * @return deduplicated JPA types
   */
  public static Set<Class<?>> discoverJpaTypes(final Set<String> scanPackages) {
    final Set<Class<?>> entities = new LinkedHashSet<>();
    for (final String basePackage : scanPackages) {
      entities.addAll(
          PureJavaClasspathScannerUtil.scanPackageForAnnotatedClasses(basePackage, Entity.class));
      entities.addAll(
          PureJavaClasspathScannerUtil.scanPackageForAnnotatedClasses(
              basePackage, MappedSuperclass.class));
      entities.addAll(
          PureJavaClasspathScannerUtil.scanPackageForAnnotatedClasses(
              basePackage, Embeddable.class));
    }
    return entities;
  }

  /**
   * Scans base packages for framework-managed host bean stereotypes ({@link AutoConfigurationBean},
   * {@link AutoComponent}, {@link AutoService}).
   *
   * @param scanPackages base packages to inspect
   * @return deduplicated managed bean classes
   */
  public static Set<Class<?>> discoverManagedHostBeans(final Set<String> scanPackages) {
    final Set<Class<?>> beans = new LinkedHashSet<>();
    for (final String basePackage : scanPackages) {
      beans.addAll(
          PureJavaClasspathScannerUtil.scanPackageForAnnotatedClasses(
              basePackage, AutoConfigurationBean.class));
      beans.addAll(
          PureJavaClasspathScannerUtil.scanPackageForAnnotatedClasses(
              basePackage, AutoComponent.class));
      beans.addAll(
          PureJavaClasspathScannerUtil.scanPackageForAnnotatedClasses(
              basePackage, AutoService.class));
    }
    return beans;
  }

  /**
   * Collects non-{@link Void} DTO and target bean classes declared on {@link AutoRestController}
   * and {@link ServiceOverride} annotations.
   *
   * @param controllers discovered controller contracts
   * @return deduplicated referenced DTO/override classes
   */
  public static Set<Class<?>> discoverControllerReferencedTypes(
      final Set<Class<?>> controllers) {
    final Set<Class<?>> referenced = new LinkedHashSet<>();
    for (final Class<?> controller : controllers) {
      addAutoRestDtoTypes(referenced, controller.getAnnotation(AutoRestController.class));
      addServiceOverrideTarget(referenced, controller.getAnnotation(ServiceOverride.class));
    }
    return referenced;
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
      target.add(candidate);
    }
  }

  /**
   * Returns {@code true} for non-primitive, non-enum, non-interface, non-JDK concrete types.
   *
   * @param candidate candidate class
   * @return {@code true} if safe to inspect declared fields
   */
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
