package io.github.natswarchuan.common.util;

import io.github.natswarchuan.common.constant.BridgeConstant;
import io.github.natswarchuan.common.constant.CommonConstant;
import java.lang.annotation.Annotation;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import lombok.extern.slf4j.Slf4j;

/**
 * Pure Java reflection utility extracting additional base packages declared via host {@code
 * @ComponentScan} and {@code @EntityScan} annotations on {@code @SpringBootApplication} beans.
 *
 * @author NatswarChuan
 * @version 0.1.5
 * @since 2026-12-22
 */
@Slf4j
public final class HostScanPackagesResolverUtil {

  private HostScanPackagesResolverUtil() {
    throw new UnsupportedOperationException(CommonConstant.MSG_UTILITY_CLASS);
  }

  /**
   * Merges {@code AutoConfigurationPackages} with {@code @ComponentScan} and {@code @EntityScan}
   * packages found on host {@code @SpringBootApplication} beans.
   *
   * @param rawContext raw Spring context or BeanFactory
   * @param basePackages initial packages from AutoConfigurationPackages
   * @return deduplicated ordered list of packages to scan
   */
  public static List<String> mergeHostScanAnnotations(
      final Object rawContext, final List<String> basePackages) {
    final Set<String> merged = new LinkedHashSet<>();
    if (Objects.nonNull(basePackages)) {
      merged.addAll(basePackages);
    }
    collectPackagesFromBootBeans(rawContext, merged);
    return new ArrayList<>(merged);
  }

  /** Locates host {@code @SpringBootApplication} beans reflectively and collects scan roots. */
  @SuppressWarnings(CommonConstant.SUPPRESS_UNCHECKED)
  public static void collectPackagesFromBootBeans(
      final Object rawContext, final Set<String> targetPackages) {
    if (Objects.isNull(rawContext)) {
      return;
    }
    try {
      final Class<?> bootAppAnn =
          ReflectionMetadataCacheUtil.resolveClass(BridgeConstant.CLASS_SPRING_BOOT_APPLICATION);
      if (Objects.isNull(bootAppAnn)) {
        return;
      }
      final Method getter =
          ReflectionMetadataCacheUtil.resolveMethod(
              rawContext.getClass(), CommonConstant.STR_GET_BEANS_WITH_ANNOTATION, Class.class);
      if (Objects.isNull(getter)) {
        return;
      }
      final Object mapObj = getter.invoke(rawContext, bootAppAnn);
      if (!(mapObj instanceof Map<?, ?> beansMap)) {
        return;
      }
      for (final Object bean : beansMap.values()) {
        if (Objects.nonNull(bean)) {
          extractScanPackagesFromClass(bean.getClass(), targetPackages);
        }
      }
    } catch (final Exception ex) {
      log.debug(CommonConstant.STR_AUTO_CONFIGURATION_PACKAGES_RESOLUTI, ex.getMessage(), ex);
    }
  }

  /** Extracts packages from {@code @ComponentScan} and {@code @EntityScan} on a bean class. */
  public static void extractScanPackagesFromClass(
      final Class<?> candidateClass, final Set<String> targetPackages) {
    collectFromAnnotationFqcn(candidateClass, BridgeConstant.CLASS_COMPONENT_SCAN, targetPackages);
    collectFromAnnotationFqcn(candidateClass, BridgeConstant.CLASS_ENTITY_SCAN, targetPackages);
  }

  /** Reads {@code basePackages} and {@code basePackageClasses} from an annotation by FQCN. */
  @SuppressWarnings(CommonConstant.SUPPRESS_UNCHECKED)
  public static void collectFromAnnotationFqcn(
      final Class<?> candidateClass,
      final String annotationFqcn,
      final Set<String> targetPackages) {
    final Class<?> annClass = ReflectionMetadataCacheUtil.resolveClass(annotationFqcn);
    if (Objects.isNull(annClass)) {
      return;
    }
    final Annotation ann =
        candidateClass.getAnnotation((Class<? extends Annotation>) annClass);
    if (Objects.isNull(ann)) {
      return;
    }
    appendStringArrayAttr(ann, BridgeConstant.ATTR_BASE_PACKAGES, targetPackages);
    appendClassArrayPackages(ann, BridgeConstant.ATTR_BASE_PACKAGE_CLASSES, targetPackages);
  }

  /** Appends non-blank string package entries from a reflective annotation attribute. */
  public static void appendStringArrayAttr(
      final Annotation ann, final String attrName, final Set<String> targetPackages) {
    try {
      final Method attrMethod =
          ReflectionMetadataCacheUtil.resolveMethod(ann.annotationType(), attrName);
      if (Objects.isNull(attrMethod)) {
        return;
      }
      final Object value = attrMethod.invoke(ann);
      if (value instanceof String[] packages) {
        for (final String pkg : packages) {
          addIfNonBlank(pkg, targetPackages);
        }
      }
    } catch (final Exception ignored) {
      return;
    }
  }

  /** Appends package names derived from marker classes declared on a scan annotation. */
  public static void appendClassArrayPackages(
      final Annotation ann, final String attrName, final Set<String> targetPackages) {
    try {
      final Method attrMethod =
          ReflectionMetadataCacheUtil.resolveMethod(ann.annotationType(), attrName);
      if (Objects.isNull(attrMethod)) {
        return;
      }
      final Object value = attrMethod.invoke(ann);
      if (value instanceof Class<?>[] markerClasses) {
        for (final Class<?> marker : markerClasses) {
          addMarkerPackage(marker, targetPackages);
        }
      }
    } catch (final Exception ignored) {
      return;
    }
  }

  /** Adds the package name of a marker class when present. */
  public static void addMarkerPackage(
      final Class<?> marker, final Set<String> targetPackages) {
    if (Objects.isNull(marker)) {
      return;
    }
    if (Objects.isNull(marker.getPackage())) {
      return;
    }
    addIfNonBlank(marker.getPackage().getName(), targetPackages);
  }

  /** Adds a trimmed package name when non-blank. */
  public static void addIfNonBlank(final String pkg, final Set<String> targetPackages) {
    if (Objects.isNull(pkg)) {
      return;
    }
    final String trimmed = pkg.trim();
    if (!trimmed.isEmpty()) {
      targetPackages.add(trimmed);
    }
  }
}
