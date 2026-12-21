package io.github.natswarchuan.core.bridge;

import io.github.natswarchuan.common.constant.BridgeConstant;
import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.common.util.ReflectionMetadataCacheUtil;
import java.lang.reflect.Method;
import java.util.Collection;
import java.util.LinkedHashSet;
import java.util.Objects;
import java.util.Set;
import lombok.extern.slf4j.Slf4j;

/**
 * Pure Java reflection bridge registering JPA {@code EntityScanPackages} for the framework's
 * {@code OutboxEvent} entity package alongside the host application's auto-configuration packages
 * without over-scanning unrelated test or third-party packages.
 *
 * @author NatswarChuan
 * @version 0.1.2
 * @since 2026-12-08
 */
@Slf4j
public final class EntityScanReflectionBridge {

  private EntityScanReflectionBridge() {
    throw new UnsupportedOperationException(CommonConstant.MSG_UTILITY_CLASS);
  }

  /**
   * Registers framework event entity package and host base packages into Spring Boot's
   * {@code EntityScanPackages} holder reflectively.
   *
   * @param beanFactory host {@code BeanDefinitionRegistry} instance
   */
  public static void registerEntityScanPackages(final Object beanFactory) {
    if (Objects.isNull(beanFactory)) {
      return;
    }
    try {
      final Class<?> entityScanClass =
          ReflectionMetadataCacheUtil.resolveClass(BridgeConstant.CLASS_ENTITY_SCAN_PACKAGES);
      final Class<?> registryClass =
          ReflectionMetadataCacheUtil.resolveClass(BridgeConstant.CLASS_BEAN_DEFINITION_REGISTRY);
      final Method registerMethod = ReflectionMetadataCacheUtil.resolveMethod(
          entityScanClass, CommonConstant.STR_REGISTER, registryClass, String[].class);
      if (Objects.isNull(registerMethod)) {
        return;
      }
      final Set<String> scanPackages = collectEntityScanPackages(beanFactory);
      registerMethod.invoke(
          null, beanFactory, (Object) scanPackages.toArray(new String[CommonConstant.ZERO]));
    } catch (final Exception ex) {
      log.debug(CommonConstant.STR_REFLECTIVE_ENTITY_SCAN_PACKAGES_REGI, ex.getMessage(), ex);
    }
  }

  /**
   * Collects the minimal set of JPA entity scan packages: always the framework event entity
   * package, merged with any existing explicit {@code EntityScanPackages} or host
   * {@code AutoConfigurationPackages}.
   *
   * @param beanFactory host registry / bean factory instance
   * @return deduplicated ordered package set
   */
  public static Set<String> collectEntityScanPackages(final Object beanFactory) {
    final Set<String> packages = new LinkedHashSet<>();
    packages.add(BridgeConstant.PACKAGE_FRAMEWORK_EVENT_ENTITY);
    if (hasExistingEntityScanDefinition(beanFactory)) {
      appendExistingEntityScanPackages(beanFactory, packages);
      return packages;
    }
    appendHostAutoConfigurationPackages(beanFactory, packages);
    return packages;
  }

  /**
   * Appends packages already registered by an explicit host {@code @EntityScan} annotation so
   * merging the framework outbox entity package never drops host domain entities.
   *
   * @param beanFactory host {@code BeanFactory}
   * @param targetPackages accumulator set
   */
  public static void appendExistingEntityScanPackages(
      final Object beanFactory, final Set<String> targetPackages) {
    try {
      final Class<?> entityScanClass =
          ReflectionMetadataCacheUtil.resolveClass(BridgeConstant.CLASS_ENTITY_SCAN_PACKAGES);
      final Class<?> beanFactoryClass =
          ReflectionMetadataCacheUtil.resolveClass(BridgeConstant.CLASS_BEAN_FACTORY);
      final Method getMethod =
          ReflectionMetadataCacheUtil.resolveMethod(
              entityScanClass, BridgeConstant.STR_GET, beanFactoryClass);
      if (Objects.isNull(getMethod)) {
        return;
      }
      final Object holder = getMethod.invoke(null, beanFactory);
      if (Objects.isNull(holder)) {
        return;
      }
      final Method getPkgNames =
          ReflectionMetadataCacheUtil.resolveMethod(
              holder.getClass(),
              io.github.natswarchuan.common.constant.ErrorConstant.METHOD_GET_PACKAGE_NAMES);
      if (Objects.isNull(getPkgNames)) {
        return;
      }
      addPackageStrings(getPkgNames.invoke(holder), targetPackages);
    } catch (final Exception ex) {
      log.debug(CommonConstant.STR_REFLECTIVE_ENTITY_SCAN_PACKAGES_REGI, ex.getMessage(), ex);
    }
  }

  /**
   * Checks whether an explicit {@code EntityScanPackages} bean definition is already registered by
   * the host application (e.g. via {@code @EntityScan}).
   *
   * @param beanFactory host registry
   * @return {@code true} if an explicit {@code EntityScanPackages} definition already exists
   */
  public static boolean hasExistingEntityScanDefinition(final Object beanFactory) {
    try {
      final Method containsDef = ReflectionMetadataCacheUtil.resolveMethod(
          beanFactory.getClass(), BridgeConstant.STR_CONTAINS_BEAN_DEFINITION, String.class);
      if (Objects.isNull(containsDef)) {
        return false;
      }
      return Boolean.TRUE.equals(
          containsDef.invoke(beanFactory, BridgeConstant.CLASS_ENTITY_SCAN_PACKAGES));
    } catch (final Exception ex) {
      log.debug(CommonConstant.STR_REFLECTIVE_ENTITY_SCAN_PACKAGES_REGI, ex.getMessage(), ex);
      return false;
    }
  }

  /**
   * Appends host application base packages registered in {@code AutoConfigurationPackages} so
   * arbitrary host domain packages are scanned when {@code EntityScanPackages} is initialized first
   * by the framework registrar.
   *
   * @param beanFactory host {@code BeanFactory}
   * @param targetPackages accumulator set
   */
  public static void appendHostAutoConfigurationPackages(
      final Object beanFactory, final Set<String> targetPackages) {
    try {
      final Class<?> autoPkgClass =
          ReflectionMetadataCacheUtil.resolveClass(BridgeConstant.CLASS_AUTO_CONFIGURATION_PACKAGES);
      final Class<?> beanFactoryClass =
          ReflectionMetadataCacheUtil.resolveClass(BridgeConstant.CLASS_BEAN_FACTORY);
      final Method hasMethod =
          ReflectionMetadataCacheUtil.resolveMethod(autoPkgClass, BridgeConstant.STR_HAS, beanFactoryClass);
      if (Objects.isNull(hasMethod)) {
        return;
      }
      if (!Boolean.TRUE.equals(hasMethod.invoke(null, beanFactory))) {
        return;
      }
      final Method getMethod =
          ReflectionMetadataCacheUtil.resolveMethod(autoPkgClass, BridgeConstant.STR_GET, beanFactoryClass);
      if (Objects.isNull(getMethod)) {
        return;
      }
      final Object rawPackages = getMethod.invoke(null, beanFactory);
      addPackageStrings(rawPackages, targetPackages);
    } catch (final Exception ex) {
      log.debug(CommonConstant.STR_AUTO_CONFIGURATION_PACKAGES_RESOLUTI, ex.getMessage(), ex);
    }
  }

  /**
   * Copies non-blank string package names from a reflected collection into the target set.
   *
   * @param rawPackages reflected return value from {@code AutoConfigurationPackages.get}
   * @param targetPackages accumulator set
   */
  public static void addPackageStrings(
      final Object rawPackages, final Set<String> targetPackages) {
    if (!(rawPackages instanceof Collection<?> pkgCollection)) {
      return;
    }
    for (final Object pkg : pkgCollection) {
      if (pkg instanceof String pkgName) {
        targetPackages.add(pkgName);
      }
    }
  }
}
