package io.github.natswarchuan.core.bridge;

import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.common.util.PureJavaClasspathScannerUtil;
import io.github.natswarchuan.common.util.ReflectionMetadataCacheUtil;
import io.github.natswarchuan.core.annotation.AutoBean;
import io.github.natswarchuan.core.annotation.AutoComponent;
import io.github.natswarchuan.core.annotation.AutoConfigurationBean;
import io.github.natswarchuan.core.annotation.AutoRestController;
import io.github.natswarchuan.core.annotation.AutoService;
import io.github.natswarchuan.core.provider.RateLimiterProvider;
import io.github.natswarchuan.module.idempotent.provider.IdempotencyStoreProvider;
import io.github.natswarchuan.module.lock.provider.DistributedLockProvider;
import io.github.natswarchuan.module.timetravel.provider.AuditTrailStoreProvider;
import io.github.natswarchuan.module.webhook.provider.WebhookHttpTransportProvider;
import java.beans.Introspector;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.LinkedHashSet;
import java.util.Objects;
import java.util.Set;
import lombok.extern.slf4j.Slf4j;

/**
 * Pure Java reflection bridge registering framework components, services, configuration beans,
 * properties, and entity scan packages into the host BeanFactory using cached lookups.
 *
 * <p>Contains zero compile-time Spring imports.
 *
 * @author NatswarChuan
 * @version 0.0.1
 * @since 2026-11-08
 */
@Slf4j
public final class PureJavaBeanRegistrarBridge {

  private PureJavaBeanRegistrarBridge() {
    throw new UnsupportedOperationException(CommonConstant.MSG_UTILITY_CLASS);
  }

  /**
   * Registers framework and host entity packages into EntityScanPackages reflectively.
   *
   * @param beanFactory host BeanDefinitionRegistry instance
   */
  public static void registerEntityScanPackages(final Object beanFactory) {
    BeanDefinitionReflectionBridge.registerEntityScanPackages(beanFactory);
  }

  /**
   * Binds and registers ControllerToApiProperties and FileStorageProperties into the host
   * BeanFactory.
   *
   * @param applicationContext host ApplicationContext
   * @param beanFactory host ConfigurableListableBeanFactory
   */
  public static void bindAndRegisterProperties(
      final Object applicationContext, final Object beanFactory) {
    PureJavaPropertiesBinderBridge.bindAndRegisterProperties(applicationContext, beanFactory);
  }

  /**
   * Delegates configuration properties binding to {@link PureJavaPropertiesBinderBridge}.
   *
   * @param <T> properties type
   * @param applicationContext host ApplicationContext
   * @param prefix property prefix
   * @param targetClass target properties class
   * @return bound or default properties instance
   */
  public static <T> T bindPropertiesOrDefault(
      final Object applicationContext, final String prefix, final Class<T> targetClass) {
    return PureJavaPropertiesBinderBridge.bindPropertiesOrDefault(
        applicationContext, prefix, targetClass);
  }

  /**
   * Delegates core runtime singleton registration to {@link PureJavaPropertiesBinderBridge}.
   *
   * @param applicationContext host ApplicationContext
   * @param beanFactory host ConfigurableListableBeanFactory
   */
  public static void registerCoreRuntimeSingletons(
      final Object applicationContext, final Object beanFactory) {
    PureJavaPropertiesBinderBridge.registerCoreRuntimeSingletons(applicationContext, beanFactory);
  }

  /**
   * Scans the framework base package and registers all annotated components, services, and
   * configurations.
   *
   * @param beanFactory host BeanDefinitionRegistry
   */
  public static void scanAndRegisterAllFrameworkComponents(final Object beanFactory) {
    final Set<Class<?>> discovered = new LinkedHashSet<>();
    discovered.addAll(PureJavaClasspathScannerUtil.scanPackageForAnnotatedClasses(
        CommonConstant.BASE_SCAN_PACKAGE, AutoConfigurationBean.class));
    discovered.addAll(PureJavaClasspathScannerUtil.scanPackageForAnnotatedClasses(
        CommonConstant.BASE_SCAN_PACKAGE, AutoComponent.class));
    discovered.addAll(PureJavaClasspathScannerUtil.scanPackageForAnnotatedClasses(
        CommonConstant.BASE_SCAN_PACKAGE, AutoService.class));
    discovered.addAll(PureJavaClasspathScannerUtil.scanPackageForAnnotatedClasses(
        CommonConstant.BASE_SCAN_PACKAGE, AutoRestController.class));

    for (final Class<?> candidate : discovered) {
      registerSingleFrameworkClass(beanFactory, candidate);
    }
    BeanDefinitionReflectionBridge.resetAspectJAutoProxyAdvisorCache(beanFactory);
  }

  /**
   * Registers a single framework class and any of its {@link AutoBean} factory methods into
   * BeanFactory.
   *
   * @param beanFactory host BeanDefinitionRegistry
   * @param candidate framework class
   */
  public static void registerSingleFrameworkClass(
      final Object beanFactory, final Class<?> candidate) {
    final String simpleName = candidate.getSimpleName();
    if (Objects.equals(simpleName, CommonConstant.STR_CONTROLLER_TO_API_AUTO_CONFIGURATION)) {
      return;
    }
    if (Objects.equals(simpleName, CommonConstant.STR_CONTROLLER_TO_API_PROPERTIES_2)) {
      return;
    }
    if (Objects.equals(simpleName, CommonConstant.STR_FILE_STORAGE_PROPERTIES_2)) {
      return;
    }
    if (isDefaultSpiSupersededByHostBean(beanFactory, candidate)) {
      return;
    }
    final String beanName = Introspector.decapitalize(simpleName);
    if (!isBeanAlreadyPresent(beanFactory, beanName)) {
      registerClassBeanDefinition(beanFactory, beanName, candidate);
    }
    BeanDefinitionReflectionBridge.registerAutoBeanFactoryMethods(beanFactory, beanName, candidate);
  }

  /**
   * Returns {@code true} when {@code candidate} is a default SPI implementation and the host
   * application has already declared its own custom bean implementing that SPI contract.
   *
   * @param beanFactory host BeanFactory
   * @param candidate discovered framework class
   * @return {@code true} to defer to the host-provided custom SPI bean
   */
  public static boolean isDefaultSpiSupersededByHostBean(
      final Object beanFactory, final Class<?> candidate) {
    if (isSpiSuperseded(beanFactory, candidate, DistributedLockProvider.class)) {
      return true;
    }
    if (isSpiSuperseded(beanFactory, candidate, IdempotencyStoreProvider.class)) {
      return true;
    }
    if (isSpiSuperseded(beanFactory, candidate, WebhookHttpTransportProvider.class)) {
      return true;
    }
    if (isSpiSuperseded(beanFactory, candidate, AuditTrailStoreProvider.class)) {
      return true;
    }
    if (isSpiSuperseded(beanFactory, candidate, io.github.natswarchuan.module.event.provider.OutboxEventDispatcherProvider.class)) {
      return true;
    }
    if (isSpiSuperseded(beanFactory, candidate, io.github.natswarchuan.module.storage.provider.FileStorageProvider.class)) {
      return true;
    }
    return isSpiSuperseded(beanFactory, candidate, RateLimiterProvider.class);
  }

  /**
   * Evaluates whether {@code candidate} implements {@code spiInterface} while the host BeanFactory
   * already provides another bean implementing that SPI contract.
   *
   * @param beanFactory host BeanFactory
   * @param candidate discovered framework class
   * @param spiInterface SPI contract interface
   * @return {@code true} if host already supplies a bean for {@code spiInterface}
   */
  public static boolean isSpiSuperseded(
      final Object beanFactory, final Class<?> candidate, final Class<?> spiInterface) {
    if (!spiInterface.isAssignableFrom(candidate)) {
      return false;
    }
    if (!BeanDefinitionReflectionBridge.hasExistingBeanForType(beanFactory, spiInterface)) {
      return false;
    }
    log.info(
        CommonConstant.LOG_SPI_SUPERSEDED,
        candidate.getSimpleName(),
        spiInterface.getSimpleName());
    return true;
  }

  /**
   * Delegates GenericBeanDefinition registration to {@link BeanDefinitionReflectionBridge}.
   *
   * @param beanFactory host BeanDefinitionRegistry
   * @param beanName target bean name
   * @param beanClass target class
   */
  public static void registerClassBeanDefinition(
      final Object beanFactory, final String beanName, final Class<?> beanClass) {
    BeanDefinitionReflectionBridge.registerClassBeanDefinition(beanFactory, beanName, beanClass);
  }

  /**
   * Delegates removal of a BeanDefinition if present to {@link BeanDefinitionReflectionBridge}.
   *
   * @param beanFactory host BeanDefinitionRegistry
   * @param beanName target bean definition name
   */
  public static void removeBeanDefinitionIfPresent(
      final Object beanFactory, final String beanName) {
    BeanDefinitionReflectionBridge.removeBeanDefinitionIfPresent(beanFactory, beanName);
  }

  /**
   * Delegates primary flag clearing to {@link BeanDefinitionReflectionBridge}.
   *
   * @param beanFactory host BeanFactory
   * @param targetBeanClass bean type
   */
  public static void clearExistingPrimaryBeansForType(
      final Object beanFactory, final Class<?> targetBeanClass) {
    BeanDefinitionReflectionBridge.clearExistingPrimaryBeansForType(beanFactory, targetBeanClass);
  }

  /**
   * Delegates AutoBean target class resolution to {@link BeanDefinitionReflectionBridge}.
   *
   * @param method factory method
   * @param autoBean AutoBean annotation
   * @return resolved Class
   */
  public static Class<?> resolveAutoBeanTargetClass(final Method method, final AutoBean autoBean) {
    return BeanDefinitionReflectionBridge.resolveAutoBeanTargetClass(method, autoBean);
  }

  /**
   * Checks if a bean definition or singleton already exists in the host BeanFactory.
   *
   * @param beanFactory host BeanFactory
   * @param beanName bean name
   * @return {@code true} if present
   */
  public static boolean isBeanAlreadyPresent(final Object beanFactory, final String beanName) {
    return BeanDefinitionReflectionBridge.isBeanAlreadyPresent(beanFactory, beanName);
  }

  /**
   * Registers a singleton instance into the host BeanFactory if not already present.
   *
   * @param beanFactory host ConfigurableListableBeanFactory
   * @param beanName bean identifier
   * @param singletonObject singleton instance
   */
  public static void registerSingletonIfAbsent(
      final Object beanFactory, final String beanName, final Object singletonObject) {
    if (Objects.isNull(singletonObject)) {
      return;
    }
    if (isBeanAlreadyPresent(beanFactory, beanName)) {
      return;
    }
    try {
      ReflectionMetadataCacheUtil
          .resolveMethod(
              beanFactory.getClass(), CommonConstant.STR_REGISTER_SINGLETON, String.class, Object.class)
          .invoke(beanFactory, beanName, singletonObject);
    } catch (final Exception ex) {
      log.debug(CommonConstant.STR_REGISTER_SINGLETON_SKIPPED_FOR, beanName, ex.getMessage(), ex);
    }
  }

  /**
   * Resolves a field in the class hierarchy using cached metadata lookup.
   *
   * @param clazz starting class
   * @param fieldName target field name
   * @return accessible Field or {@code null}
   */
  public static Field findFieldInHierarchy(final Class<?> clazz, final String fieldName) {
    return ReflectionMetadataCacheUtil.resolveFieldByName(clazz, fieldName);
  }
}
