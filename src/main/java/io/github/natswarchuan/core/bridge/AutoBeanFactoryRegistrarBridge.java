package io.github.natswarchuan.core.bridge;

import io.github.natswarchuan.common.constant.BridgeConstant;
import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.common.constant.SecurityConstant;
import io.github.natswarchuan.common.util.ReflectionMetadataCacheUtil;
import io.github.natswarchuan.core.annotation.AutoBean;
import io.github.natswarchuan.core.annotation.AutoConfigurationBean;
import io.github.natswarchuan.exception.InvalidConfigurationException;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.Objects;
import lombok.extern.slf4j.Slf4j;

/**
 * Pure Java reflection bridge handling {@link AutoBean} factory method BeanDefinition registration
 * and AspectJ advisor cache invalidation via cached metadata lookups.
 *
 * @author NatswarChuan
 * @version 0.0.1
 * @since 2026-11-15
 */
@Slf4j
public final class AutoBeanFactoryRegistrarBridge {

  private AutoBeanFactoryRegistrarBridge() {
    throw new UnsupportedOperationException(CommonConstant.MSG_UTILITY_CLASS);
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
    if (!configClass.isAnnotationPresent(AutoConfigurationBean.class)) {
      return;
    }
    for (final Method method : configClass.getDeclaredMethods()) {
      final AutoBean autoBean = method.getAnnotation(AutoBean.class);
      if (Objects.nonNull(autoBean)) {
        registerSingleFactoryMethodBean(beanFactory, configBeanName, method);
      }
    }
  }

  /**
   * Registers a single {@link AutoBean} factory method into the host BeanDefinitionRegistry.
   *
   * @param beanFactory host BeanDefinitionRegistry
   * @param configBeanName factory configuration bean name
   * @param method factory method
   */
  public static void registerSingleFactoryMethodBean(
      final Object beanFactory, final String configBeanName, final Method method) {
    final AutoBean autoBean = method.getAnnotation(AutoBean.class);
    if (isOptionalTargetTypeUnavailable(autoBean)) {
      return;
    }
    final String[] names = autoBean.value();
    String primaryName = method.getName();
    if (names.length > CommonConstant.ZERO) {
      primaryName = names[CommonConstant.ZERO];
    }
    if (BeanDefinitionReflectionBridge.isBeanAlreadyPresent(beanFactory, primaryName)) {
      return;
    }
    final Class<?> targetBeanClass = resolveAutoBeanTargetClass(method, autoBean);
    if (shouldBackOffForHostBean(beanFactory, primaryName, targetBeanClass)) {
      log.debug(CommonConstant.LOG_HOST_BEAN_BACKOFF, primaryName, targetBeanClass.getSimpleName());
      return;
    }
    if (Objects.equals(targetBeanClass.getName(), BridgeConstant.CLASS_SECURITY_FILTER_CHAIN)) {
      BeanDefinitionReflectionBridge.removeBeanDefinitionIfPresent(
          beanFactory, BridgeConstant.BEAN_DEFAULT_SECURITY_FILTER_CHAIN);
    }
    if (autoBean.primary()) {
      BeanDefinitionReflectionBridge.clearExistingPrimaryBeansForType(
          beanFactory, targetBeanClass);
    }
    registerRootFactoryBeanDefinition(
        beanFactory, configBeanName, method, autoBean, primaryName, targetBeanClass);
  }

  /**
   * Checks whether {@link AutoBean#targetTypeName()} names an optional external class absent from
   * the current classpath so conditional integration beans (such as WebSocket STOMP configurers)
   * back off cleanly when their starter dependency is excluded.
   *
   * @param autoBean AutoBean factory metadata
   * @return {@code true} when target type is explicitly named yet missing on the classpath
   */
  public static boolean isOptionalTargetTypeUnavailable(final AutoBean autoBean) {
    final String typeName = autoBean.targetTypeName();
    if (Objects.isNull(typeName)) {
      return false;
    }
    if (typeName.isEmpty()) {
      return false;
    }
    return Objects.isNull(ReflectionMetadataCacheUtil.resolveClass(typeName));
  }

  /**
   * Determines whether an {@link AutoBean} factory definition should defer to an existing
   * host-defined bean of the target contract type.
   *
   * @param beanFactory host BeanFactory or BeanDefinitionRegistry
   * @param primaryName candidate framework bean name
   * @param targetBeanClass resolved return/contract type
   * @return {@code true} when host already defines a compatible bean
   */
  public static boolean shouldBackOffForHostBean(
      final Object beanFactory, final String primaryName, final Class<?> targetBeanClass) {
    final String typeName = targetBeanClass.getName();
    if (Objects.equals(typeName, BridgeConstant.CLASS_SECURITY_FILTER_CHAIN)) {
      return BeanDefinitionReflectionBridge.hasUserDefinedSecurityFilterChain(
          beanFactory, targetBeanClass, true);
    }
    if (isOverridableStarterBeanType(typeName)) {
      return BeanDefinitionReflectionBridge.hasExistingBeanForType(beanFactory, targetBeanClass);
    }
    if (Objects.equals(
        typeName, io.github.natswarchuan.module.storage.provider.LocalDiskStorageProvider.class.getName())) {
      final Class<?> spiType =
          ReflectionMetadataCacheUtil.resolveClass(BridgeConstant.CLASS_FILE_STORAGE_PROVIDER);
      return BeanDefinitionReflectionBridge.hasExistingBeanForType(beanFactory, spiType);
    }
    return false;
  }

  /** Checks whether {@code typeName} is an overridable starter infrastructure contract type. */
  public static boolean isOverridableStarterBeanType(final String typeName) {
    if (Objects.equals(typeName, com.fasterxml.jackson.databind.ObjectMapper.class.getName())) {
      return true;
    }
    if (Objects.equals(typeName, BridgeConstant.CLASS_OPENAPI)) {
      return true;
    }
    if (Objects.equals(typeName, BridgeConstant.CLASS_ASYNC_TASK_EXECUTOR)) {
      return true;
    }
    if (Objects.equals(typeName, BridgeConstant.CLASS_TASK_EXECUTOR)) {
      return true;
    }
    if (Objects.equals(typeName, BridgeConstant.CLASS_FILE_STORAGE_SERVICE)) {
      return true;
    }
    return Objects.equals(typeName, BridgeConstant.CLASS_FILE_STORAGE_PROVIDER);
  }

  /**
   * Creates and registers a {@code RootBeanDefinition} pointing to an {@link AutoBean} factory
   * method and binds any configured aliases.
   *
   * @param beanFactory host BeanDefinitionRegistry
   * @param configBeanName factory bean name
   * @param method factory method
   * @param autoBean AutoBean metadata
   * @param primaryName primary bean name
   * @param targetBeanClass resolved target return class
   */
  public static void registerRootFactoryBeanDefinition(
      final Object beanFactory,
      final String configBeanName,
      final Method method,
      final AutoBean autoBean,
      final String primaryName,
      final Class<?> targetBeanClass) {
    try {
      final Class<?> rbdClass =
          ReflectionMetadataCacheUtil.resolveClass(BridgeConstant.CLASS_ROOT_BEAN_DEFINITION);
      final Class<?> bdInterface =
          ReflectionMetadataCacheUtil.resolveClass(BridgeConstant.CLASS_BEAN_DEFINITION);
      final Object bd = ReflectionMetadataCacheUtil.resolveConstructor(rbdClass).newInstance();
      ReflectionMetadataCacheUtil
          .resolveMethod(rbdClass, CommonConstant.STR_SET_BEAN_CLASS, Class.class)
          .invoke(bd, targetBeanClass);
      ReflectionMetadataCacheUtil
          .resolveMethod(rbdClass, CommonConstant.STR_SET_TARGET_TYPE, Class.class)
          .invoke(bd, targetBeanClass);
      ReflectionMetadataCacheUtil
          .resolveMethod(rbdClass, CommonConstant.STR_SET_FACTORY_BEAN_NAME, String.class)
          .invoke(bd, configBeanName);
      ReflectionMetadataCacheUtil
          .resolveMethod(rbdClass, CommonConstant.STR_SET_FACTORY_METHOD_NAME, String.class)
          .invoke(bd, method.getName());
      ReflectionMetadataCacheUtil
          .resolveMethod(rbdClass, CommonConstant.STR_SET_AUTOWIRE_MODE, int.class)
          .invoke(bd, BridgeConstant.AUTOWIRE_CONSTRUCTOR);
      ReflectionMetadataCacheUtil
          .resolveMethod(rbdClass, CommonConstant.STR_SET_PRIMARY, boolean.class)
          .invoke(bd, autoBean.primary());
      ReflectionMetadataCacheUtil
          .resolveMethod(
              beanFactory.getClass(),
              CommonConstant.STR_REGISTER_BEAN_DEFINITION,
              String.class,
              bdInterface)
          .invoke(beanFactory, primaryName, bd);
      registerAliases(beanFactory, primaryName, autoBean.value());
    } catch (final Exception ex) {
      log.error(CommonConstant.STR_FAILED_TO_REGISTER_AUTO_BEAN, primaryName, ex.getMessage(), ex);
      throw new InvalidConfigurationException(
          SecurityConstant.ERR_INVALID_CONFIGURATION,
          String.format(
              CommonConstant.MSG_BEAN_DEFINITION_REGISTRATION_FAILED,
              primaryName,
              targetBeanClass.getName(),
              ex.getMessage()));
    }
  }

  /**
   * Registers alternative bean aliases declared on {@link AutoBean#value()}.
   *
   * @param beanFactory host BeanFactory
   * @param primaryName primary bean name
   * @param names declared alias array
   * @throws Exception if alias registration fails
   */
  public static void registerAliases(
      final Object beanFactory, final String primaryName, final String[] names) throws Exception {
    final Method aliasMethod = ReflectionMetadataCacheUtil.resolveMethod(
        beanFactory.getClass(), CommonConstant.STR_REGISTER_ALIAS, String.class, String.class);
    for (int i = CommonConstant.ONE; i < names.length; i++) {
      aliasMethod.invoke(beanFactory, primaryName, names[i]);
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
    final String typeName = autoBean.targetTypeName();
    if (Objects.isNull(typeName)) {
      return method.getReturnType();
    }
    if (typeName.isEmpty()) {
      return method.getReturnType();
    }
    final Class<?> resolved = ReflectionMetadataCacheUtil.resolveClass(typeName);
    if (Objects.nonNull(resolved)) {
      return resolved;
    }
    return method.getReturnType();
  }

  /**
   * Resets AnnotationAwareAspectJAutoProxyCreator cached aspectBeanNames so newly registered
   * framework {@code @Aspect} beans are discovered and woven into target beans.
   *
   * @param beanFactory host BeanFactory
   */
  public static void resetAspectJAutoProxyAdvisorCache(final Object beanFactory) {
    try {
      final Object creator = SpringRuntimeBridge.getBean(
          beanFactory, BridgeConstant.BEAN_INTERNAL_AUTO_PROXY_CREATOR);
      if (Objects.isNull(creator)) {
        return;
      }
      final Field builderField = ReflectionMetadataCacheUtil.resolveFieldByName(
          creator.getClass(), CommonConstant.STR_ASPECT_JADVISORS_BUILDER);
      if (Objects.isNull(builderField)) {
        return;
      }
      final Object builder = builderField.get(creator);
      if (Objects.isNull(builder)) {
        return;
      }
      final Field namesField = ReflectionMetadataCacheUtil.resolveFieldByName(
          builder.getClass(), CommonConstant.STR_ASPECT_BEAN_NAMES);
      if (Objects.nonNull(namesField)) {
        namesField.set(builder, null);
      }
    } catch (final Exception ex) {
      log.debug(CommonConstant.STR_ASPECT_J_ADVISOR_CACHE_RESET_SKIPPED, ex.getMessage(), ex);
    }
  }
}

