package io.github.natswarchuan.core.bridge;

import io.github.natswarchuan.common.constant.BridgeConstant;
import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.module.storage.constant.StorageConstant;
import io.github.natswarchuan.common.helper.MessageHelper;
import io.github.natswarchuan.common.util.PureJavaClasspathScannerHelper;
import io.github.natswarchuan.config.properties.ControllerToApiProperties;
import io.github.natswarchuan.config.properties.FileStorageProperties;
import io.github.natswarchuan.core.annotation.AutoBean;
import io.github.natswarchuan.core.annotation.AutoComponent;
import io.github.natswarchuan.core.annotation.AutoConfigurationBean;
import io.github.natswarchuan.core.annotation.AutoRestController;
import io.github.natswarchuan.core.annotation.AutoService;
import io.github.natswarchuan.filter.TraceIdFilter;
import io.github.natswarchuan.module.event.helper.CloudEventPublisherHelper;
import io.github.natswarchuan.module.event.helper.EntityEventPublisherHelper;
import io.github.natswarchuan.module.integration.helper.ThirdPartyRestClientHelper;
import io.github.natswarchuan.module.realtime.websocket.helper.WebSocketEntityBroadcasterHelper;
import jakarta.servlet.Filter;
import java.beans.Introspector;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import lombok.extern.slf4j.Slf4j;

/**
 * Pure Java reflection helper registering framework components, services, configuration beans,
 * properties, and entity scan packages into the host BeanFactory.
 *
 * <p>Contains zero compile-time Spring imports.
 *
 * @author NatswarChuan
 * @version 0.0.1
 * @since 2026-11-08
 */
@Slf4j
public final class PureJavaBeanRegistrarBridgeHelper {

  private PureJavaBeanRegistrarBridgeHelper() {
    // Utility helper class - prevent instantiation
  }

  /**
   * Registers framework and host entity packages into EntityScanPackages reflectively.
   *
   * @param beanFactory host BeanDefinitionRegistry instance
   */
  public static void registerEntityScanPackages(final Object beanFactory) {
    try {
      final Class<?> entityScanClass = Class.forName(BridgeConstant.CLASS_ENTITY_SCAN_PACKAGES);
      final Class<?> registryClass = Class.forName(BridgeConstant.CLASS_BEAN_DEFINITION_REGISTRY);
      final Method registerMethod = entityScanClass.getMethod("register", registryClass, String[].class);
      registerMethod.invoke(
          null,
          beanFactory,
          (Object) new String[]{
              CommonConstant.BASE_SCAN_PACKAGE,
              BridgeConstant.PACKAGE_COM_EXAMPLE,
              BridgeConstant.PACKAGE_IO_GITHUB
          }
      );
    } catch (final Exception ex) {
      log.debug("Reflective EntityScanPackages registration skipped: {}", ex.getMessage());
    }
  }

  /**
   * Binds and registers ControllerToApiProperties and FileStorageProperties into the host BeanFactory.
   *
   * @param applicationContext host ApplicationContext
   * @param beanFactory host ConfigurableListableBeanFactory
   */
  public static void bindAndRegisterProperties(final Object applicationContext, final Object beanFactory) {
    final ControllerToApiProperties mainProps = bindPropertiesOrDefault(
        applicationContext,
        CommonConstant.CONFIG_PREFIX_FRAMEWORK,
        ControllerToApiProperties.class
    );
    registerSingletonIfAbsent(beanFactory, "controllerToApiProperties", mainProps);

    final FileStorageProperties storageProps = bindPropertiesOrDefault(
        applicationContext,
        StorageConstant.CONFIG_PREFIX_STORAGE,
        FileStorageProperties.class
    );
    registerSingletonIfAbsent(beanFactory, "fileStorageProperties", storageProps);
  }

  /**
   * Binds a configuration properties class from the host Environment via Binder or returns a new instance.
   *
   * @param <T> properties type
   * @param applicationContext host ApplicationContext
   * @param prefix property prefix
   * @param targetClass target properties class
   * @return bound or default properties instance
   */
  @SuppressWarnings("unchecked")
  public static <T> T bindPropertiesOrDefault(
      final Object applicationContext,
      final String prefix,
      final Class<T> targetClass) {
    try {
      final Object environment = applicationContext.getClass().getMethod("getEnvironment").invoke(applicationContext);
      final Class<?> binderClass = Class.forName(BridgeConstant.CLASS_BINDER);
      final Class<?> envClass = Class.forName(BridgeConstant.CLASS_ENVIRONMENT);
      final Object binder = binderClass.getMethod("get", envClass).invoke(null, environment);
      final Object bound = binderClass.getMethod("bindOrCreate", String.class, Class.class)
          .invoke(binder, prefix, targetClass);
      if (Objects.nonNull(bound)) {
        return (T) bound;
      }
    } catch (final Exception ex) {
      log.debug("Reflective Binder fallback for {}: {}", targetClass.getSimpleName(), ex.getMessage());
    }
    try {
      return targetClass.getDeclaredConstructor().newInstance();
    } catch (final Exception ex) {
      return null;
    }
  }

  /**
   * Registers core runtime adapters, event helpers, and servlet filter registrations.
   *
   * @param applicationContext host ApplicationContext
   * @param beanFactory host ConfigurableListableBeanFactory
   */
  public static void registerCoreRuntimeSingletons(
      final Object applicationContext,
      final Object beanFactory) {
    final RuntimeContext runtimeContext = SpringRuntimeBridge.createFrameworkContextAdapter(applicationContext);
    registerSingletonIfAbsent(beanFactory, "frameworkContext", runtimeContext);

    final CloudEventPublisherHelper cloudHelper = new CloudEventPublisherHelper(runtimeContext);
    registerSingletonIfAbsent(beanFactory, "cloudEventPublisherHelper", cloudHelper);

    final EntityEventPublisherHelper eventHelper = new EntityEventPublisherHelper(runtimeContext, cloudHelper);
    registerSingletonIfAbsent(beanFactory, "entityEventPublisherHelper", eventHelper);

    registerSingletonIfAbsent(beanFactory, "messageHelper", new MessageHelper());
    registerSingletonIfAbsent(beanFactory, "thirdPartyRestClientHelper", new ThirdPartyRestClientHelper());
    registerSingletonIfAbsent(beanFactory, "webSocketEntityBroadcasterHelper", new WebSocketEntityBroadcasterHelper());

    final TraceIdFilter traceIdFilter = new TraceIdFilter();
    registerSingletonIfAbsent(beanFactory, BridgeConstant.FILTER_NAME_TRACE_ID, traceIdFilter);
    registerTraceFilterRegistrationBean(beanFactory, traceIdFilter);
  }

  /**
   * Reflectively creates and registers FilterRegistrationBean for TraceIdFilter.
   *
   * @param beanFactory host BeanFactory
   * @param traceIdFilter TraceIdFilter instance
   */
  public static void registerTraceFilterRegistrationBean(
      final Object beanFactory,
      final TraceIdFilter traceIdFilter) {
    try {
      final Filter filterProxy = (Filter) DynamicServletFilterBridge.createFilterProxy(traceIdFilter);
      final Class<?> regClass = Class.forName(BridgeConstant.CLASS_FILTER_REGISTRATION_BEAN);
      final Object registration = regClass.getDeclaredConstructor().newInstance();
      regClass.getMethod("setFilter", Filter.class).invoke(registration, filterProxy);
      regClass.getMethod("setOrder", int.class).invoke(registration, BridgeConstant.HIGHEST_PRECEDENCE);
      regClass.getMethod("addUrlPatterns", String[].class)
          .invoke(registration, (Object) new String[]{BridgeConstant.URL_PATTERN_ALL});
      regClass.getMethod("setName", String.class).invoke(registration, BridgeConstant.FILTER_NAME_TRACE_ID);
      registerSingletonIfAbsent(beanFactory, BridgeConstant.BEAN_TRACE_ID_FILTER_REGISTRATION, registration);
    } catch (final Exception ex) {
      log.debug("Reflective FilterRegistrationBean registration skipped: {}", ex.getMessage());
    }
  }

  /**
   * Scans the framework base package and registers all annotated components, services, and configurations.
   *
   * @param beanFactory host BeanDefinitionRegistry
   */
  public static void scanAndRegisterAllFrameworkComponents(final Object beanFactory) {
    final Set<Class<?>> discovered = new LinkedHashSet<>();
    discovered.addAll(PureJavaClasspathScannerHelper.scanPackageForAnnotatedClasses(
        CommonConstant.BASE_SCAN_PACKAGE, AutoConfigurationBean.class
    ));
    discovered.addAll(PureJavaClasspathScannerHelper.scanPackageForAnnotatedClasses(
        CommonConstant.BASE_SCAN_PACKAGE, AutoComponent.class
    ));
    discovered.addAll(PureJavaClasspathScannerHelper.scanPackageForAnnotatedClasses(
        CommonConstant.BASE_SCAN_PACKAGE, AutoService.class
    ));
    discovered.addAll(PureJavaClasspathScannerHelper.scanPackageForAnnotatedClasses(
        CommonConstant.BASE_SCAN_PACKAGE, AutoRestController.class
    ));

    for (final Class<?> candidate : discovered) {
      registerSingleFrameworkClass(beanFactory, candidate);
    }
    resetAspectJAutoProxyAdvisorCache(beanFactory);
  }

  /**
   * Registers a single framework class and any of its {@link AutoBean} factory methods into BeanFactory.
   *
   * @param beanFactory host BeanDefinitionRegistry
   * @param candidate framework class
   */
  public static void registerSingleFrameworkClass(final Object beanFactory, final Class<?> candidate) {
    final String simpleName = candidate.getSimpleName();
    if (Objects.equals(simpleName, "ControllerToApiAutoConfiguration")) {
      return;
    }
    if (Objects.equals(simpleName, "ControllerToApiProperties")) {
      return;
    }
    if (Objects.equals(simpleName, "FileStorageProperties")) {
      return;
    }
    final String beanName = Introspector.decapitalize(simpleName);
    if (!isBeanAlreadyPresent(beanFactory, beanName)) {
      registerClassBeanDefinition(beanFactory, beanName, candidate);
    }
    if (candidate.isAnnotationPresent(AutoConfigurationBean.class)) {
      registerAutoBeanFactoryMethods(beanFactory, beanName, candidate);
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
      final Object beanFactory,
      final String beanName,
      final Class<?> beanClass) {
    try {
      final Class<?> gbdClass = Class.forName(BridgeConstant.CLASS_GENERIC_BEAN_DEFINITION);
      final Class<?> bdInterface = Class.forName(BridgeConstant.CLASS_BEAN_DEFINITION);
      final Object bd = gbdClass.getDeclaredConstructor().newInstance();
      gbdClass.getMethod("setBeanClass", Class.class).invoke(bd, beanClass);
      gbdClass.getMethod("setAutowireMode", int.class).invoke(bd, BridgeConstant.AUTOWIRE_CONSTRUCTOR);
      beanFactory.getClass().getMethod("registerBeanDefinition", String.class, bdInterface)
          .invoke(beanFactory, beanName, bd);
    } catch (final Exception ex) {
      log.debug("Failed to register bean definition for {}: {}", beanName, ex.getMessage());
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
      final Object beanFactory,
      final String configBeanName,
      final Class<?> configClass) {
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
      final Object beanFactory,
      final String configBeanName,
      final Method method) {
    final AutoBean autoBean = method.getAnnotation(AutoBean.class);
    final String[] names = autoBean.value();
    String primaryName = method.getName();
    if (names.length > 0) {
      primaryName = names[0];
    }
    if (isBeanAlreadyPresent(beanFactory, primaryName)) {
      return;
    }
    final Class<?> targetBeanClass = resolveAutoBeanTargetClass(method, autoBean);
    if (Objects.equals(targetBeanClass.getName(), BridgeConstant.CLASS_SECURITY_FILTER_CHAIN)) {
      removeBeanDefinitionIfPresent(beanFactory, BridgeConstant.BEAN_DEFAULT_SECURITY_FILTER_CHAIN);
    }
    if (autoBean.primary()) {
      clearExistingPrimaryBeansForType(beanFactory, targetBeanClass);
    }
    try {
      final Class<?> rbdClass = Class.forName(BridgeConstant.CLASS_ROOT_BEAN_DEFINITION);
      final Class<?> bdInterface = Class.forName(BridgeConstant.CLASS_BEAN_DEFINITION);
      final Object bd = rbdClass.getDeclaredConstructor().newInstance();
      rbdClass.getMethod("setBeanClass", Class.class).invoke(bd, targetBeanClass);
      rbdClass.getMethod("setTargetType", Class.class).invoke(bd, targetBeanClass);
      rbdClass.getMethod("setFactoryBeanName", String.class).invoke(bd, configBeanName);
      rbdClass.getMethod("setFactoryMethodName", String.class).invoke(bd, method.getName());
      rbdClass.getMethod("setAutowireMode", int.class).invoke(bd, BridgeConstant.AUTOWIRE_CONSTRUCTOR);
      rbdClass.getMethod("setPrimary", boolean.class).invoke(bd, autoBean.primary());
      beanFactory.getClass().getMethod("registerBeanDefinition", String.class, bdInterface)
          .invoke(beanFactory, primaryName, bd);

      for (int i = CommonConstant.ONE; i < names.length; i++) {
        beanFactory.getClass().getMethod("registerAlias", String.class, String.class)
            .invoke(beanFactory, primaryName, names[i]);
      }
    } catch (final Exception ex) {
      log.debug("Failed to register @AutoBean {}: {}", primaryName, ex.getMessage());
    }
  }

  /**
   * Removes an existing BeanDefinition from the host BeanDefinitionRegistry if present and not yet
   * instantiated as a singleton.
   *
   * <p>When running in an embedded servlet container ({@code WebEnvironment.RANDOM_PORT} or
   * standalone Tomcat), {@code onRefresh()} instantiates {@code defaultSecurityFilterChain} and
   * {@code springSecurityFilterChain} before {@code @PostConstruct}; destroying the singleton here
   * would evict the dependent {@code FilterChainProxy} instance already held by Tomcat's
   * {@code DelegatingFilterProxy}.
   *
   * @param beanFactory host BeanDefinitionRegistry
   * @param beanName target bean definition name
   */
  public static void removeBeanDefinitionIfPresent(final Object beanFactory, final String beanName) {
    try {
      final Boolean hasSing = (Boolean) beanFactory.getClass()
          .getMethod("containsSingleton", String.class)
          .invoke(beanFactory, beanName);
      if (Boolean.TRUE.equals(hasSing)) {
        return;
      }
      final Boolean hasDef = (Boolean) beanFactory.getClass()
          .getMethod("containsBeanDefinition", String.class)
          .invoke(beanFactory, beanName);
      if (Boolean.TRUE.equals(hasDef)) {
        beanFactory.getClass()
            .getMethod("removeBeanDefinition", String.class)
            .invoke(beanFactory, beanName);
      }
    } catch (final Exception ex) {
      log.debug("Failed to remove bean definition {}: {}", beanName, ex.getMessage());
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
      final Object beanFactory,
      final Class<?> targetBeanClass) {
    try {
      final Method getNames = beanFactory.getClass()
          .getMethod("getBeanNamesForType", Class.class, boolean.class, boolean.class);
      final String[] existingNames = (String[]) getNames.invoke(beanFactory, targetBeanClass, true, false);
      if (Objects.isNull(existingNames)) {
        return;
      }
      final Method getBd = beanFactory.getClass().getMethod("getBeanDefinition", String.class);
      for (final String existingName : existingNames) {
        clearSinglePrimaryFlag(beanFactory, getBd, existingName);
      }
    } catch (final Exception ex) {
      log.debug("Failed to clear existing primary beans for {}: {}", targetBeanClass.getSimpleName(), ex.getMessage());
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
      final Object beanFactory,
      final Method getBd,
      final String beanName) {
    try {
      final Object bd = getBd.invoke(beanFactory, beanName);
      if (Objects.nonNull(bd)) {
        bd.getClass().getMethod("setPrimary", boolean.class).invoke(bd, false);
      }
      final Method getMergedBd = beanFactory.getClass().getMethod("getMergedBeanDefinition", String.class);
      final Object mergedBd = getMergedBd.invoke(beanFactory, beanName);
      if (Objects.nonNull(mergedBd)) {
        mergedBd.getClass().getMethod("setPrimary", boolean.class).invoke(mergedBd, false);
      }
    } catch (final Exception ignored) {
      // Ignore if bean is a singleton without a BeanDefinition
    }
  }

  /**
   * Resolves the runtime target Class for an {@link AutoBean} method.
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
    try {
      return Class.forName(typeName);
    } catch (final ClassNotFoundException ignored) {
      return method.getReturnType();
    }
  }

  /**
   * Checks if a bean definition or singleton already exists in the host BeanFactory.
   *
   * @param beanFactory host BeanFactory
   * @param beanName bean name
   * @return true if present
   */
  public static boolean isBeanAlreadyPresent(final Object beanFactory, final String beanName) {
    try {
      final Boolean hasDef = (Boolean) beanFactory.getClass()
          .getMethod("containsBeanDefinition", String.class)
          .invoke(beanFactory, beanName);
      if (Boolean.TRUE.equals(hasDef)) {
        return true;
      }
      final Boolean hasSing = (Boolean) beanFactory.getClass()
          .getMethod("containsSingleton", String.class)
          .invoke(beanFactory, beanName);
      return Boolean.TRUE.equals(hasSing);
    } catch (final Exception ex) {
      return false;
    }
  }

  /**
   * Registers a singleton instance into the host BeanFactory if not already present.
   *
   * @param beanFactory host ConfigurableListableBeanFactory
   * @param beanName bean identifier
   * @param singletonObject singleton instance
   */
  public static void registerSingletonIfAbsent(
      final Object beanFactory,
      final String beanName,
      final Object singletonObject) {
    if (Objects.isNull(singletonObject)) {
      return;
    }
    if (isBeanAlreadyPresent(beanFactory, beanName)) {
      return;
    }
    try {
      beanFactory.getClass().getMethod("registerSingleton", String.class, Object.class)
          .invoke(beanFactory, beanName, singletonObject);
    } catch (final Exception ex) {
      log.debug("registerSingleton skipped for {}: {}", beanName, ex.getMessage());
    }
  }

  /**
   * Resets AnnotationAwareAspectJAutoProxyCreator cached aspectBeanNames so newly registered
   * framework @Aspect beans are discovered and woven into target beans.
   *
   * @param beanFactory host BeanFactory
   */
  public static void resetAspectJAutoProxyAdvisorCache(final Object beanFactory) {
    try {
      final Object creator = SpringRuntimeBridge.getBean(
          beanFactory,
          BridgeConstant.BEAN_INTERNAL_AUTO_PROXY_CREATOR
      );
      if (Objects.isNull(creator)) {
        return;
      }
      final Field builderField = findFieldInHierarchy(creator.getClass(), "aspectJAdvisorsBuilder");
      if (Objects.isNull(builderField)) {
        return;
      }
      builderField.setAccessible(true);
      final Object builder = builderField.get(creator);
      if (Objects.isNull(builder)) {
        return;
      }
      final Field namesField = findFieldInHierarchy(builder.getClass(), "aspectBeanNames");
      if (Objects.nonNull(namesField)) {
        namesField.setAccessible(true);
        namesField.set(builder, null);
      }
    } catch (final Exception ex) {
      log.debug("AspectJ advisor cache reset skipped: {}", ex.getMessage());
    }
  }

  /**
   * Searches class hierarchy for a declared field by name.
   *
   * @param clazz starting class
   * @param fieldName target field name
   * @return Field or null
   */
  public static Field findFieldInHierarchy(final Class<?> clazz, final String fieldName) {
    Class<?> current = clazz;
    while (Objects.nonNull(current)) {
      try {
        return current.getDeclaredField(fieldName);
      } catch (final NoSuchFieldException ignored) {
        current = current.getSuperclass();
      }
    }
    return null;
  }
}
