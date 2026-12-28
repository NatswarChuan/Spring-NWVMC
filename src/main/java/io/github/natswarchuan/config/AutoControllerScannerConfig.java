package io.github.natswarchuan.config;


import io.github.natswarchuan.core.proxy.helper.DynamicControllerProxyRegistrarHelper;
import io.github.natswarchuan.common.constant.BridgeConstant;
import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.common.constant.ErrorConstant;
import io.github.natswarchuan.common.constant.LogConstant;
import io.github.natswarchuan.common.constant.ResolverConstant;
import io.github.natswarchuan.common.util.AnnotationReflectionUtil;
import io.github.natswarchuan.common.util.PureJavaClasspathScannerUtil;
import io.github.natswarchuan.common.util.ReflectionMetadataCacheUtil;
import io.github.natswarchuan.core.annotation.AutoRestController;
import io.github.natswarchuan.core.annotation.AutoComponent;
import io.github.natswarchuan.core.bridge.RuntimeContext;
import io.github.natswarchuan.exception.InvalidConfigurationException;
import java.lang.reflect.Method;
import java.util.List;
import java.util.Objects;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

/**
 * Pure Java automatic controller scanner discovering all {@link AutoRestController} interfaces across the application.
 *
 * <p>Uses {@link PureJavaClasspathScannerUtil} with zero compile-time Spring imports.
 *
 * @author NatswarChuan
 * @version 0.0.1
 * @since 2026-11-06
 */
@Slf4j
@AutoComponent
@RequiredArgsConstructor
public class AutoControllerScannerConfig {

  private final RuntimeContext frameworkContext;
  private final DynamicControllerProxyRegistrarHelper proxyRegistrarHelper;

  /**
   * Scans and registers all controller proxy interfaces in host application packages.
   *
   * @param event application startup event descriptor or null
   */
  public void scanAndRegisterAllProxyControllers(final Object event) {
    log.info(LogConstant.START_METHOD, LogConstant.OP_SCAN_PROXY_CONTROLLERS);

    final List<String> basePackages = resolveHostApplicationBasePackages();
    int totalRegistered = CommonConstant.ZERO;
    for (final String basePackage : basePackages) {
      totalRegistered += scanSingleBasePackage(basePackage);
    }
    if (totalRegistered == CommonConstant.ZERO) {
      log.warn(ErrorConstant.MSG_ZERO_AUTO_CONTROLLERS, basePackages);
    }

    log.info(LogConstant.FINISH_METHOD, LogConstant.OP_SCAN_PROXY_CONTROLLERS);
  }

  /**
   * Resolves root packages of the host application dynamically via reflection.
   *
   * @return list of base package names
   */
  @SuppressWarnings(CommonConstant.SUPPRESS_UNCHECKED)
  public List<String> resolveHostApplicationBasePackages() {
    if (Objects.isNull(this.frameworkContext)) {
      return List.of(CommonConstant.BASE_SCAN_PACKAGE, CommonConstant.STR_COM_EXAMPLE);
    }
    final Object rawContext = this.frameworkContext.getRawContext();
    if (Objects.isNull(rawContext)) {
      return List.of(CommonConstant.BASE_SCAN_PACKAGE, CommonConstant.STR_COM_EXAMPLE);
    }
    final List<String> resolved = lookupAutoConfigPackages(rawContext);
    if (Objects.nonNull(resolved)) {
      return io.github.natswarchuan.common.util.HostScanPackagesResolverUtil
          .mergeHostScanAnnotations(rawContext, resolved);
    }
    return io.github.natswarchuan.common.util.HostScanPackagesResolverUtil
        .mergeHostScanAnnotations(
            rawContext, List.of(CommonConstant.BASE_SCAN_PACKAGE, CommonConstant.STR_COM_EXAMPLE));
  }

  /**
   * Queries host AutoConfigurationPackages using cached reflection metadata.
   *
   * @param rawContext raw Spring context or BeanFactory
   * @return configured package list or {@code null} when unavailable
   */
  @SuppressWarnings(CommonConstant.SUPPRESS_UNCHECKED)
  public List<String> lookupAutoConfigPackages(final Object rawContext) {
    try {
      final Class<?> autoPkgs =
          ReflectionMetadataCacheUtil.resolveClass(BridgeConstant.CLASS_AUTO_CONFIGURATION_PACKAGES);
      final Class<?> bfClass =
          ReflectionMetadataCacheUtil.resolveClass(BridgeConstant.CLASS_BEAN_FACTORY);
      final Method hasMethod =
          ReflectionMetadataCacheUtil.resolveMethod(autoPkgs, CommonConstant.STR_HAS, bfClass);
      if (Objects.isNull(hasMethod)) {
        return null;
      }
      final Boolean has = (Boolean) hasMethod.invoke(null, rawContext);
      if (!Boolean.TRUE.equals(has)) {
        return null;
      }
      final Method getMethod =
          ReflectionMetadataCacheUtil.resolveMethod(autoPkgs, CommonConstant.GETTER_PREFIX, bfClass);
      final Object result = getMethod.invoke(null, rawContext);
      if (result instanceof List<?> list) {
        return (List<String>) list;
      }
    } catch (final Exception ex) {
      log.debug(CommonConstant.STR_AUTO_CONFIGURATION_PACKAGES_RESOLUTI, ex.getMessage(), ex);
    }
    return null;
  }

  /**
   * Scans a single base package and registers all matching controller interfaces.
   *
   * @param basePackage package name
   * @return number of controller proxy interfaces registered from {@code basePackage}
   */
  public int scanSingleBasePackage(final String basePackage) {
    rejectMisplacedConcreteControllers(basePackage);
    final List<Class<?>> candidates = PureJavaClasspathScannerUtil.scanPackageForAnnotatedInterfaces(
        basePackage,
        AutoRestController.class
    );
    log.info(CommonConstant.STR_SCANNED_PACKAGE_FOUND_CANDIDATES_WIT, basePackage, candidates.size());
    int registered = CommonConstant.ZERO;
    for (final Class<?> candidate : candidates) {
      if (candidate.isInterface()) {
        log.info(CommonConstant.STR_REGISTERING_DYNAMIC_CONTROLLER_PROXY, candidate.getName());
        proxyRegistrarHelper.createAndRegisterControllerProxy(candidate);
        registered++;
      }
    }
    return registered;
  }

  /**
   * Fails fast when a host package places {@link AutoRestController} on a concrete class lacking
   * Spring MVC stereotype annotations instead of declaring a pure Java interface.
   *
   * @param basePackage scanned application package
   */
  public void rejectMisplacedConcreteControllers(final String basePackage) {
    if (Objects.isNull(basePackage)) {
      return;
    }
    if (basePackage.startsWith(CommonConstant.BASE_SCAN_PACKAGE)) {
      return;
    }
    final List<Class<?>> concreteClasses =
        PureJavaClasspathScannerUtil.scanPackageForAnnotatedClasses(
            basePackage, AutoRestController.class);
    for (final Class<?> concreteClass : concreteClasses) {
      if (AnnotationReflectionUtil.hasAnnotation(
          concreteClass, ResolverConstant.ANNOTATION_REST_CONTROLLER)) {
        io.github.natswarchuan.common.util.AopTargetProxyabilityValidatorUtil
            .assertProxyableAopTarget(concreteClass);
        continue;
      }
      if (AnnotationReflectionUtil.hasAnnotation(
          concreteClass, ResolverConstant.ANNOTATION_CONTROLLER)) {
        io.github.natswarchuan.common.util.AopTargetProxyabilityValidatorUtil
            .assertProxyableAopTarget(concreteClass);
        continue;
      }
      throw new InvalidConfigurationException(
          CommonConstant.ERR_CONCRETE_AUTO_REST_CONTROLLER,
          String.format(
              CommonConstant.MSG_CONCRETE_AUTO_REST_CONTROLLER, concreteClass.getName()));
    }
  }
}
