package io.github.natswarchuan.core.proxy;

import io.github.natswarchuan.common.constant.BridgeConstant;
import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.common.constant.LogConstant;
import io.github.natswarchuan.common.util.PureJavaClasspathScannerHelper;
import io.github.natswarchuan.core.annotation.AutoRestController;
import io.github.natswarchuan.core.annotation.AutoComponent;
import io.github.natswarchuan.core.bridge.RuntimeContext;
import java.lang.reflect.Method;
import java.util.List;
import java.util.Objects;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

/**
 * Pure Java automatic controller scanner discovering all {@link AutoRestController} interfaces across the application.
 *
 * <p>Uses {@link PureJavaClasspathScannerHelper} with zero compile-time Spring imports.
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
    for (final String basePackage : basePackages) {
      scanSingleBasePackage(basePackage);
    }

    log.info(LogConstant.FINISH_METHOD, LogConstant.OP_SCAN_PROXY_CONTROLLERS);
  }

  /**
   * Resolves root packages of the host application dynamically via reflection.
   *
   * @return list of base package names
   */
  @SuppressWarnings("unchecked")
  public List<String> resolveHostApplicationBasePackages() {
    Object rawContext = null;
    if (Objects.nonNull(this.frameworkContext)) {
      rawContext = this.frameworkContext.getRawContext();
    }
    if (Objects.nonNull(rawContext)) {
      try {
        final Class<?> autoPkgs = Class.forName(BridgeConstant.CLASS_AUTO_CONFIGURATION_PACKAGES);
        final Class<?> bfClass = Class.forName(BridgeConstant.CLASS_BEAN_FACTORY);
        final Method hasMethod = autoPkgs.getMethod("has", bfClass);
        final Boolean has = (Boolean) hasMethod.invoke(null, rawContext);
        if (Boolean.TRUE.equals(has)) {
          final Method getMethod = autoPkgs.getMethod("get", bfClass);
          final Object result = getMethod.invoke(null, rawContext);
          if (result instanceof List<?> list) {
            return (List<String>) list;
          }
        }
      } catch (final Exception ex) {
        log.debug("AutoConfigurationPackages resolution failed: {}", ex.getMessage());
      }
    }
    return List.of(CommonConstant.BASE_SCAN_PACKAGE, "com.example");
  }

  /**
   * Scans a single base package and registers all matching controller interfaces.
   *
   * @param basePackage package name
   */
  public void scanSingleBasePackage(final String basePackage) {
    final List<Class<?>> candidates = PureJavaClasspathScannerHelper.scanPackageForAnnotatedInterfaces(
        basePackage,
        AutoRestController.class
    );
    log.info("Scanned package '{}', found {} candidates with @AutoRestController", basePackage, candidates.size());
    for (final Class<?> candidate : candidates) {
      if (candidate.isInterface()) {
        log.info("Registering dynamic controller proxy for: {}", candidate.getName());
        proxyRegistrarHelper.createAndRegisterControllerProxy(candidate);
      }
    }
  }
}
