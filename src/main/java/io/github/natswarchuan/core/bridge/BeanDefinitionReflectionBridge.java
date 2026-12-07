package io.github.natswarchuan.core.bridge;

import io.github.natswarchuan.common.constant.BridgeConstant;
import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.common.util.ReflectionMetadataCacheUtil;
import io.github.natswarchuan.core.annotation.AutoBean;
import java.lang.reflect.Constructor;
import java.lang.reflect.Method;
import java.util.Objects;
import lombok.extern.slf4j.Slf4j;

/**
 * Pure Java reflection bridge handling low-level Spring {@code BeanDefinition}, {@code
 * EntityScanPackages}, singleton registration, and AspectJ proxy cache invalidation via cached
 * metadata lookups.
 *
 * @author NatswarChuan
 * @version 0.0.1
 * @since 2026-11-15
 */
@Slf4j
public final class BeanDefinitionReflectionBridge {

  private BeanDefinitionReflectionBridge() {
    throw new UnsupportedOperationException(CommonConstant.MSG_UTILITY_CLASS);
  }

  /**
   * Registers framework and host entity packages into EntityScanPackages reflectively.
   *
   * @param beanFactory host BeanDefinitionRegistry instance
   */
  public static void registerEntityScanPackages(final Object beanFactory) {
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
      registerMethod.invoke(
          null,
          beanFactory,
          (Object)
              new String[] {
                CommonConstant.BASE_SCAN_PACKAGE,
                BridgeConstant.PACKAGE_COM_EXAMPLE,
                BridgeConstant.PACKAGE_IO_GITHUB
              });
    } catch (final Exception ex) {
      log.debug(CommonConstant.STR_REFLECTIVE_ENTITY_SCAN_PACKAGES_REGI, ex.getMessage(), ex);
    }
  }

  /**
   * Registers a GenericBeanDefinition with constructor autowiring for a concrete class.
   *
   * @param beanFactory host BeanDefinitionRegistry
   * @param beanName target bean name
   * @param beanClass target class
   */
  public static void registerClassBeanDefinition(
      final Object beanFactory, final String beanName, final Class<?> beanClass) {
    try {
      final Class<?> gbdClass =
          ReflectionMetadataCacheUtil.resolveClass(BridgeConstant.CLASS_GENERIC_BEAN_DEFINITION);
      final Class<?> bdInterface =
          ReflectionMetadataCacheUtil.resolveClass(BridgeConstant.CLASS_BEAN_DEFINITION);
      final Constructor<?> gbdCtor = ReflectionMetadataCacheUtil.resolveConstructor(gbdClass);
      final Object bd = gbdCtor.newInstance();
      ReflectionMetadataCacheUtil
          .resolveMethod(gbdClass, CommonConstant.STR_SET_BEAN_CLASS, Class.class)
          .invoke(bd, beanClass);
      ReflectionMetadataCacheUtil
          .resolveMethod(gbdClass, CommonConstant.STR_SET_AUTOWIRE_MODE, int.class)
          .invoke(bd, BridgeConstant.AUTOWIRE_CONSTRUCTOR);
      ReflectionMetadataCacheUtil
          .resolveMethod(
              beanFactory.getClass(),
              CommonConstant.STR_REGISTER_BEAN_DEFINITION,
              String.class,
              bdInterface)
          .invoke(beanFactory, beanName, bd);
    } catch (final Exception ex) {
      log.debug(CommonConstant.STR_FAILED_TO_REGISTER_BEAN_DEFINITION_F, beanName, ex.getMessage(), ex);
    }
  }

  /**
   * Scans a configuration class for {@link AutoBean} methods and registers factory BeanDefinitions.
   *
   * @param beanFactory host BeanDefinitionRegistry
   * @param configBeanName configuration bean name
   * @param configClass configuration class
   */
  public static void registerAutoBeanFactoryMethods(
      final Object beanFactory, final String configBeanName, final Class<?> configClass) {
    AutoBeanFactoryRegistrarBridge.registerAutoBeanFactoryMethods(
        beanFactory, configBeanName, configClass);
  }

  /**
   * Removes an existing BeanDefinition from the host BeanDefinitionRegistry if present and not yet
   * instantiated as a singleton.
   *
   * @param beanFactory host BeanDefinitionRegistry
   * @param beanName target bean definition name
   */
  public static void removeBeanDefinitionIfPresent(
      final Object beanFactory, final String beanName) {
    try {
      final Boolean hasSing = (Boolean) ReflectionMetadataCacheUtil
          .resolveMethod(
              beanFactory.getClass(), CommonConstant.STR_CONTAINS_SINGLETON, String.class)
          .invoke(beanFactory, beanName);
      if (Boolean.TRUE.equals(hasSing)) {
        return;
      }
      final Boolean hasDef = (Boolean) ReflectionMetadataCacheUtil
          .resolveMethod(
              beanFactory.getClass(), CommonConstant.STR_CONTAINS_BEAN_DEFINITION, String.class)
          .invoke(beanFactory, beanName);
      if (Boolean.TRUE.equals(hasDef)) {
        ReflectionMetadataCacheUtil
            .resolveMethod(
                beanFactory.getClass(), CommonConstant.STR_REMOVE_BEAN_DEFINITION, String.class)
            .invoke(beanFactory, beanName);
      }
    } catch (final Exception ex) {
      log.debug(CommonConstant.STR_FAILED_TO_REMOVE_BEAN_DEFINITION, beanName, ex.getMessage(), ex);
    }
  }

  /**
   * Clears the primary flag on existing bean definitions matching the target class to prevent
   * duplicate primary bean conflicts with host auto-configurations.
   *
   * @param beanFactory host BeanFactory
   * @param targetBeanClass bean type
   */
  public static void clearExistingPrimaryBeansForType(
      final Object beanFactory, final Class<?> targetBeanClass) {
    try {
      final Method getNames = ReflectionMetadataCacheUtil.resolveMethod(
          beanFactory.getClass(),
          CommonConstant.STR_GET_BEAN_NAMES_FOR_TYPE,
          Class.class,
          boolean.class,
          boolean.class);
      final String[] existingNames = (String[]) getNames.invoke(beanFactory, targetBeanClass, true, false);
      if (Objects.isNull(existingNames)) {
        return;
      }
      final Method getBd = ReflectionMetadataCacheUtil.resolveMethod(
          beanFactory.getClass(), CommonConstant.STR_GET_BEAN_DEFINITION, String.class);
      for (final String existingName : existingNames) {
        clearSinglePrimaryFlag(beanFactory, getBd, existingName);
      }
    } catch (final Exception ex) {
      log.debug(
          CommonConstant.STR_FAILED_TO_CLEAR_EXISTING_PRIMARY_BEA,
          targetBeanClass.getSimpleName(),
          ex.getMessage(),
          ex);
    }
  }

  /**
   * Clears the primary flag on a single bean definition if it exists.
   *
   * @param beanFactory host BeanFactory
   * @param getBd getBeanDefinition method
   * @param beanName target bean name
   */
  public static void clearSinglePrimaryFlag(
      final Object beanFactory, final Method getBd, final String beanName) {
    try {
      final Object bd = getBd.invoke(beanFactory, beanName);
      if (Objects.nonNull(bd)) {
        ReflectionMetadataCacheUtil
            .resolveMethod(bd.getClass(), CommonConstant.STR_SET_PRIMARY, boolean.class)
            .invoke(bd, false);
      }
      final Method getMergedBd = ReflectionMetadataCacheUtil.resolveMethod(
          beanFactory.getClass(), CommonConstant.STR_GET_MERGED_BEAN_DEFINITION, String.class);
      final Object mergedBd = getMergedBd.invoke(beanFactory, beanName);
      if (Objects.nonNull(mergedBd)) {
        ReflectionMetadataCacheUtil
            .resolveMethod(mergedBd.getClass(), CommonConstant.STR_SET_PRIMARY, boolean.class)
            .invoke(mergedBd, false);
      }
    } catch (final Exception ignored) {
      // Ignore if bean is a singleton without a BeanDefinition
    }
  }

  /**
   * Resolves the runtime target Class for an {@link AutoBean} method using cached class resolution.
   *
   * @param method factory method
   * @param autoBean AutoBean annotation
   * @return resolved Class
   */
  public static Class<?> resolveAutoBeanTargetClass(final Method method, final AutoBean autoBean) {
    return AutoBeanFactoryRegistrarBridge.resolveAutoBeanTargetClass(method, autoBean);
  }

  /**
   * Checks if a bean definition or singleton already exists in the host BeanFactory.
   *
   * @param beanFactory host BeanFactory
   * @param beanName bean name
   * @return {@code true} if present
   */
  public static boolean isBeanAlreadyPresent(final Object beanFactory, final String beanName) {
    try {
      final Boolean hasDef = (Boolean) ReflectionMetadataCacheUtil
          .resolveMethod(
              beanFactory.getClass(), CommonConstant.STR_CONTAINS_BEAN_DEFINITION, String.class)
          .invoke(beanFactory, beanName);
      if (Boolean.TRUE.equals(hasDef)) {
        return true;
      }
      final Boolean hasSing = (Boolean) ReflectionMetadataCacheUtil
          .resolveMethod(
              beanFactory.getClass(), CommonConstant.STR_CONTAINS_SINGLETON, String.class)
          .invoke(beanFactory, beanName);
      return Boolean.TRUE.equals(hasSing);
    } catch (final Exception ex) {
      return false;
    }
  }

  /**
   * Checks whether at least one bean definition or singleton of the specified type already exists.
   *
   * @param beanFactory host ListableBeanFactory
   * @param targetBeanClass target interface or class type
   * @return {@code true} when a bean implementing {@code targetBeanClass} is already registered
   */
  public static boolean hasExistingBeanForType(
      final Object beanFactory, final Class<?> targetBeanClass) {
    if (Objects.isNull(beanFactory)) {
      return false;
    }
    if (Objects.isNull(targetBeanClass)) {
      return false;
    }
    try {
      final Method getNames = ReflectionMetadataCacheUtil.resolveMethod(
          beanFactory.getClass(),
          CommonConstant.STR_GET_BEAN_NAMES_FOR_TYPE,
          Class.class,
          boolean.class,
          boolean.class);
      if (Objects.isNull(getNames)) {
        return false;
      }
      final String[] names =
          (String[]) getNames.invoke(beanFactory, targetBeanClass, true, false);
      if (Objects.isNull(names)) {
        return false;
      }
      return names.length > CommonConstant.ZERO;
    } catch (final Exception ex) {
      log.debug(
          CommonConstant.STR_FAILED_TO_CLEAR_EXISTING_PRIMARY_BEA,
          targetBeanClass.getSimpleName(),
          ex.getMessage(),
          ex);
      return false;
    }
  }

  /**
   * Resets AnnotationAwareAspectJAutoProxyCreator cached aspectBeanNames so newly registered
   * framework {@code @Aspect} beans are discovered and woven into target beans.
   *
   * @param beanFactory host BeanFactory
   */
  public static void resetAspectJAutoProxyAdvisorCache(final Object beanFactory) {
    AutoBeanFactoryRegistrarBridge.resetAspectJAutoProxyAdvisorCache(beanFactory);
  }
}
