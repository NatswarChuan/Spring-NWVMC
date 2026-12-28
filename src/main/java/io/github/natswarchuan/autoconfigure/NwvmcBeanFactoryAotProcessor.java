package io.github.natswarchuan.autoconfigure;

import io.github.natswarchuan.common.constant.AotConstant;
import io.github.natswarchuan.common.constant.BridgeConstant;
import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.common.util.AotIndexResourceUtil;
import io.github.natswarchuan.common.util.AotRuntimeHintsUtil;
import io.github.natswarchuan.common.util.PureJavaClasspathScannerUtil;
import io.github.natswarchuan.common.util.ReflectionMetadataCacheUtil;
import io.github.natswarchuan.core.annotation.AutoComponent;
import io.github.natswarchuan.core.annotation.AutoConfigurationBean;
import io.github.natswarchuan.core.annotation.AutoRestController;
import io.github.natswarchuan.core.annotation.AutoService;
import jakarta.persistence.Embeddable;
import jakarta.persistence.Entity;
import jakarta.persistence.MappedSuperclass;
import java.lang.reflect.Method;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.aot.BeanFactoryInitializationAotContribution;
import org.springframework.beans.factory.aot.BeanFactoryInitializationAotProcessor;
import org.springframework.beans.factory.config.ConfigurableListableBeanFactory;

/**
 * Spring AOT {@link BeanFactoryInitializationAotProcessor} capturing host {@code
 * AutoConfigurationPackages} and {@code EntityScanPackages} at build time and emitting {@code
 * META-INF/nwvmc-aot-index.properties} for GraalVM Native Image discovery.
 *
 * @author NatswarChuan
 * @version 0.1.4
 * @since 2026-12-21
 */
@Slf4j
public final class NwvmcBeanFactoryAotProcessor implements BeanFactoryInitializationAotProcessor {

  /** {@inheritDoc} */
  @Override
  public BeanFactoryInitializationAotContribution processAheadOfTime(
      final ConfigurableListableBeanFactory beanFactory) {
    if (Objects.isNull(beanFactory)) {
      return null;
    }
    final Set<String> basePackages = collectHostPackages(beanFactory);
    final Map<String, Set<String>> packageIndex = buildDiscoveryIndex(basePackages);
    final String indexContent = AotIndexResourceUtil.formatIndexContent(packageIndex);
    final int packageCount = packageIndex.size();
    return (generationContext, beanFactoryInitializationCode) -> {
      AotIndexResourceUtil.writeIndexToGenerationContext(generationContext, indexContent);
      AotRuntimeHintsUtil.registerHintsFromContext(generationContext, basePackages);
      log.info(AotConstant.LOG_AOT_INDEX_WRITTEN, AotConstant.RESOURCE_AOT_INDEX, packageCount);
    };
  }

  /**
   * Collects host base packages from defaults, {@code AutoConfigurationPackages}, and {@code
   * EntityScanPackages} via cached pure-Java reflection.
   *
   * @param beanFactory active AOT bean factory
   * @return deduplicated base packages
   */
  public Set<String> collectHostPackages(final ConfigurableListableBeanFactory beanFactory) {
    final Set<String> packages = new LinkedHashSet<>(AotRuntimeHintsUtil.resolveScanPackages());
    packages.addAll(
        invokeStaticPackageLookup(
            BridgeConstant.CLASS_AUTO_CONFIGURATION_PACKAGES, beanFactory, false));
    packages.addAll(
        invokeStaticPackageLookup(BridgeConstant.CLASS_ENTITY_SCAN_PACKAGES, beanFactory, true));
    return packages;
  }

  /**
   * Invokes {@code AutoConfigurationPackages.get(...)} or {@code EntityScanPackages.get(...)}.
   *
   * @param className Spring helper FQCN
   * @param beanFactory active bean factory
   * @param unwrapEntityScan whether returned object exposes {@code getPackageNames()}
   * @return discovered package names
   */
  public Set<String> invokeStaticPackageLookup(
      final String className,
      final ConfigurableListableBeanFactory beanFactory,
      final boolean unwrapEntityScan) {
    final Set<String> found = new LinkedHashSet<>();
    try {
      final Class<?> helper =
          ReflectionMetadataCacheUtil.resolveClassNoInit(
              className, beanFactory.getBeanClassLoader());
      if (Objects.isNull(helper)) {
        return found;
      }
      final Method getMethod = findSingleArgGetMethod(helper);
      if (Objects.isNull(getMethod)) {
        return found;
      }
      final Object raw = getMethod.invoke(null, beanFactory);
      addResolvedPackageNames(raw, unwrapEntityScan, found);
    } catch (final Exception ex) {
      log.debug(AotConstant.LOG_AOT_INDEX_IO_ERROR, className, ex.getMessage());
    }
    return found;
  }

  /**
   * Locates a static single-argument {@code get(BeanFactory)} method on Spring package helpers.
   *
   * @param helper target helper class
   * @return resolved {@link Method} or {@code null}
   */
  public Method findSingleArgGetMethod(final Class<?> helper) {
    for (final Method method : helper.getMethods()) {
      if (!Objects.equals(method.getName(), AotConstant.METHOD_GET_PACKAGES)) {
        continue;
      }
      if (method.getParameterCount() == CommonConstant.ONE) {
        return method;
      }
    }
    return null;
  }

  /**
   * Unwraps package name strings from a {@link Collection} or {@code EntityScanPackages} instance.
   *
   * @param raw reflective invocation return value
   * @param unwrapEntityScan whether to call {@code getPackageNames()}
   * @param target accumulator set
   */
  public void addResolvedPackageNames(
      final Object raw, final boolean unwrapEntityScan, final Set<String> target) {
    if (Objects.isNull(raw)) {
      return;
    }
    final Object collectionCandidate = resolveCollectionCandidate(raw, unwrapEntityScan);
    if (!(collectionCandidate instanceof Collection<?> names)) {
      return;
    }
    for (final Object item : names) {
      addIfNonBlankPackage(item, target);
    }
  }

  /** Unwraps {@code EntityScanPackages#getPackageNames()} reflectively when requested. */
  public Object resolveCollectionCandidate(final Object raw, final boolean unwrapEntityScan) {
    if (!unwrapEntityScan) {
      return raw;
    }
    final Method getNames =
        ReflectionMetadataCacheUtil.resolveMethod(
            raw.getClass(), AotConstant.METHOD_GET_PACKAGE_NAMES);
    if (Objects.isNull(getNames)) {
      return null;
    }
    try {
      return getNames.invoke(raw);
    } catch (final Exception ex) {
      return null;
    }
  }

  /**
   * Adds a single non-blank package name string to the accumulator set.
   *
   * @param item candidate collection element
   * @param target accumulator set
   */
  public void addIfNonBlankPackage(final Object item, final Set<String> target) {
    if (!(item instanceof String pkg)) {
      return;
    }
    final String trimmed = pkg.trim();
    if (!trimmed.isEmpty()) {
      target.add(trimmed);
    }
  }

  /**
   * Builds a map of base package to discovered controller/entity/JPA class names.
   *
   * @param basePackages packages to scan
   * @return package index map
   */
  public Map<String, Set<String>> buildDiscoveryIndex(final Set<String> basePackages) {
    final Map<String, Set<String>> index = new LinkedHashMap<>();
    for (final String pkg : basePackages) {
      final Set<String> discovered = new LinkedHashSet<>();
      addTypes(discovered, pkg, AutoRestController.class);
      addTypes(discovered, pkg, AutoConfigurationBean.class);
      addTypes(discovered, pkg, AutoComponent.class);
      addTypes(discovered, pkg, AutoService.class);
      addTypes(discovered, pkg, Entity.class);
      addTypes(discovered, pkg, MappedSuperclass.class);
      addTypes(discovered, pkg, Embeddable.class);
      if (!discovered.isEmpty()) {
        index.put(pkg, discovered);
      }
    }
    return index;
  }

  /**
   * Scans a single package for an annotation and records discovered FQCNs.
   *
   * @param target accumulator set
   * @param pkg base package
   * @param annotation target annotation type
   */
  public void addTypes(
      final Set<String> target,
      final String pkg,
      final Class<? extends java.lang.annotation.Annotation> annotation) {
    final List<Class<?>> types =
        PureJavaClasspathScannerUtil.scanPackageForAnnotatedTypes(pkg, annotation);
    for (final Class<?> type : types) {
      target.add(type.getName());
    }
  }
}
