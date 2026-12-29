package io.github.natswarchuan.core.bridge;

import io.github.natswarchuan.common.constant.BridgeConstant;
import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.common.constant.SecurityConstant;
import io.github.natswarchuan.common.util.OpenApiDynamicPathsUtil;
import io.github.natswarchuan.common.util.PureJavaContextTrackerUtil;
import io.github.natswarchuan.common.util.ReflectionMetadataCacheUtil;
import io.github.natswarchuan.core.bridge.dto.BridgeProxyInvocationDto;
import io.github.natswarchuan.core.proxy.util.ControllerProxyObjectUtil;
import io.github.natswarchuan.config.AutoControllerScannerConfig;
import io.github.natswarchuan.exception.BaseBusinessException;
import io.github.natswarchuan.exception.InvalidConfigurationException;
import io.github.natswarchuan.module.devex.helper.DeveloperFriendlyDiagnosticsHelper;
import io.github.natswarchuan.module.event.BaseEntityEvent;
import io.github.natswarchuan.module.event.helper.TransactionalOutboxHelper;
import io.github.natswarchuan.module.event.util.OutboxPollerLifecycleUtil;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.util.Objects;
import lombok.extern.slf4j.Slf4j;

/**
 * Pure Java reflection bootstrap bridge orchestrating lifecycle registration, WebMVC wiring, and
 * domain event routing without compile-time Spring imports.
 *
 * @author NatswarChuan
 * @version 0.0.1
 * @since 2026-11-08
 */
@Slf4j
public final class PureJavaSpringBootstrapBridge {

  private PureJavaSpringBootstrapBridge() {
    throw new UnsupportedOperationException(CommonConstant.MSG_UTILITY_CLASS);
  }

  /**
   * Bootstraps all pure Java framework components into the host runtime context.
   *
   * @param hostEventListenerProcessor injected internal event listener processor bean
   */
  public static void bootstrap(final Object hostEventListenerProcessor) {
    if (Objects.isNull(hostEventListenerProcessor)) {
      return;
    }
    final Object applicationContext = extractApplicationContext(hostEventListenerProcessor);
    if (Objects.isNull(applicationContext)) {
      return;
    }
    final Object beanFactory = extractBeanFactory(applicationContext);
    if (Objects.isNull(beanFactory)) {
      return;
    }
    final Object environment =
        PureJavaPropertiesBinderBridge.extractEnvironmentOrNull(applicationContext);
    bootstrapBeanDefinitions(environment, applicationContext, beanFactory);
  }

  /**
   * Registers framework entity scan packages, properties, singletons, components, and lifecycle
   * listener once per BeanDefinitionRegistry.
   *
   * @param environment host Spring Environment (nullable)
   * @param applicationContext host ApplicationContext (nullable when running registrar-only test)
   * @param beanRegistry host BeanDefinitionRegistry or ConfigurableListableBeanFactory
   */
  public static void bootstrapBeanDefinitions(
      final Object environment, final Object applicationContext, final Object beanRegistry) {
    if (!PureJavaContextTrackerUtil.markRegistryBootstrappedIfAbsent(beanRegistry)) {
      return;
    }
    PureJavaBeanRegistrarBridge.registerEntityScanPackages(beanRegistry);
    PureJavaPropertiesBinderBridge.bindAndRegisterPropertiesFromEnvironment(
        environment, beanRegistry);
    if (Objects.nonNull(applicationContext)) {
      PureJavaBeanRegistrarBridge.registerCoreRuntimeSingletons(applicationContext, beanRegistry);
    }
    FrameworkConstructorResolverBridge.registerConstructorResolverPostProcessor(beanRegistry);
    io.github.natswarchuan.module.cluster.util.ClusterRedisBootstrapUtil.registerIfEnabled(
        beanRegistry, PureJavaPropertiesBinderBridge.resolveFrameworkPropertiesOrNull(beanRegistry));
    PureJavaBeanRegistrarBridge.scanAndRegisterAllFrameworkComponents(beanRegistry);
    if (Objects.nonNull(applicationContext)) {
      registerContextApplicationListener(applicationContext);
    }
  }

  /**
   * Extracts the ConfigurableApplicationContext field from the host EventListenerMethodProcessor.
   *
   * @param processor host event listener processor instance
   * @return ApplicationContext instance or {@code null}
   */
  public static Object extractApplicationContext(final Object processor) {
    try {
      final Field ctxField = ReflectionMetadataCacheUtil.resolveFieldByName(
          processor.getClass(), CommonConstant.STR_APPLICATION_CONTEXT);
      if (Objects.nonNull(ctxField)) {
        return ctxField.get(processor);
      }
    } catch (final Exception ex) {
      log.debug(CommonConstant.STR_FAILED_TO_EXTRACT_APPLICATION_CONTEX, ex.getMessage(), ex);
    }
    return null;
  }

  /**
   * Extracts the underlying BeanFactory from the host ConfigurableApplicationContext.
   *
   * @param applicationContext host ApplicationContext
   * @return BeanFactory instance or {@code null}
   */
  public static Object extractBeanFactory(final Object applicationContext) {
    try {
      final Method getBeanFactory = ReflectionMetadataCacheUtil.resolveMethod(
          applicationContext.getClass(), CommonConstant.STR_GET_BEAN_FACTORY);
      if (Objects.nonNull(getBeanFactory)) {
        return getBeanFactory.invoke(applicationContext);
      }
    } catch (final Exception ex) {
      log.warn(CommonConstant.STR_FAILED_TO_EXTRACT_APPLICATION_CONTEX, ex.getMessage(), ex);
      return applicationContext;
    }
    return applicationContext;
  }

  /**
   * Registers a dynamic ApplicationListener proxy on the host ConfigurableApplicationContext.
   *
   * @param applicationContext host ApplicationContext
   */
  public static void registerContextApplicationListener(final Object applicationContext) {
    try {
      final Class<?> listenerInterface =
          ReflectionMetadataCacheUtil.resolveClass(BridgeConstant.CLASS_APPLICATION_LISTENER);
      if (Objects.isNull(listenerInterface)) {
        return;
      }
      final Object listenerProxy = Proxy.newProxyInstance(
          listenerInterface.getClassLoader(),
          new Class<?>[] {listenerInterface},
          (proxy, method, args) ->
              invokeListenerMethod(
                  BridgeProxyInvocationDto.builder()
                      .target(applicationContext).proxy(proxy).method(method).args(args).build()));
      final Method addListener = ReflectionMetadataCacheUtil.resolveMethod(
          applicationContext.getClass(),
          CommonConstant.STR_ADD_APPLICATION_LISTENER,
          listenerInterface);
      if (Objects.nonNull(addListener)) {
        addListener.invoke(applicationContext, listenerProxy);
      }
    } catch (final Exception ex) {
      log.warn(CommonConstant.STR_FAILED_TO_REGISTER_DYNAMIC_APPLICATI, ex.getMessage(), ex);
    }
  }

  /**
   * Dispatches method invocations on the dynamic ApplicationListener proxy.
   *
   * @param req proxy invocation descriptor
   * @return invocation result
   */
  public static Object invokeListenerMethod(final BridgeProxyInvocationDto req) {
    if (Objects.isNull(req.getMethod())) {
      return null;
    }
    final String methodName = req.getMethod().getName();
    if (Objects.equals(methodName, CommonConstant.STR_ON_APPLICATION_EVENT)) {
      dispatchApplicationEventIfPresent(req.getTarget(), req.getArgs());
      return null;
    }
    if (Objects.equals(methodName, CommonConstant.STR_SUPPORTS_ASYNC_EXECUTION)) {
      return Boolean.TRUE;
    }
    if (Objects.equals(methodName, CommonConstant.METHOD_EQUALS)) {
      return ControllerProxyObjectUtil.invokeProxyEquals(req.getProxy(), req.getArgs());
    }
    if (ControllerProxyObjectUtil.isObjectStandardMethod(methodName)) {
      return ControllerProxyObjectUtil.invokeStandardDescriptorMethod(
          req.getProxy(), PureJavaSpringBootstrapBridge.class.getSimpleName(), methodName);
    }
    return null;
  }

  /** Invokes {@link #handleApplicationEvent} when a non-empty event argument array is provided. */
  public static void dispatchApplicationEventIfPresent(
      final Object applicationContext, final Object[] args) {
    if (Objects.isNull(args)) {
      return;
    }
    if (args.length < CommonConstant.ONE) {
      return;
    }
    handleApplicationEvent(applicationContext, args[CommonConstant.ZERO]);
  }

  /**
   * Dispatches host application events to context initialization or domain event listeners.
   *
   * @param applicationContext host ApplicationContext
   * @param event application event instance
   */
  public static void handleApplicationEvent(final Object applicationContext, final Object event) {
    if (Objects.isNull(event)) {
      return;
    }
    final String eventClassName = event.getClass().getName();
    if (Objects.equals(eventClassName, BridgeConstant.CLASS_CONTEXT_REFRESHED_EVENT)) {
      onContextRefreshed(applicationContext, event);
      return;
    }
    if (Objects.equals(eventClassName, BridgeConstant.CLASS_APPLICATION_READY_EVENT)) {
      onContextRefreshed(applicationContext, event);
      return;
    }
    if (Objects.equals(eventClassName, BridgeConstant.CLASS_CONTEXT_CLOSED_EVENT)) {
      OutboxPollerLifecycleUtil.stopPoller(applicationContext);
      io.github.natswarchuan.module.cache.util.TwoTierCacheInvalidationUtil
          .stopAllListenerContainers();
      return;
    }
    if (eventClassName.endsWith(CommonConstant.STR_PAYLOAD_APPLICATION_EVENT)) {
      EntityDomainEventRoutingBridge.dispatchPayloadDomainEvent(applicationContext, event);
    }
  }

  /**
   * Delegates domain event routing to {@link EntityDomainEventRoutingBridge}.
   *
   * @param applicationContext host ApplicationContext
   * @param domainEvent BaseEntityEvent instance
   */
  public static void routeEntityDomainEvent(
      final Object applicationContext, final BaseEntityEvent<?> domainEvent) {
    EntityDomainEventRoutingBridge.routeEntityDomainEvent(applicationContext, domainEvent);
  }

  /**
   * Executes one-time WebMVC resolver registration, exception handler wiring, and controller
   * discovery when the host ApplicationContext finishes refreshing.
   *
   * @param applicationContext host ApplicationContext
   * @param event context event
   */
  public static void onContextRefreshed(final Object applicationContext, final Object event) {
    if (!PureJavaContextTrackerUtil.markContextRefreshedIfAbsent(applicationContext)) {
      return;
    }
    PureJavaSecurityFilterBridge.wireSecurityFilterChainProxy(applicationContext);
    PureJavaWebMvcBootstrapBridge.wireWebMvcAdapterResolversAndHandlers(applicationContext);
    PureJavaWebMvcBootstrapBridge.wireGlobalExceptionHandlerResolver(applicationContext);
    PureJavaWebMvcBootstrapBridge.registerAllConcreteFrameworkControllers(applicationContext);
    try {
      final AutoControllerScannerConfig scanner =
          SpringRuntimeBridge.getBean(applicationContext, AutoControllerScannerConfig.class);
      if (Objects.nonNull(scanner)) {
        scanner.scanAndRegisterAllProxyControllers(event);
      }
      OpenApiDynamicPathsUtil.synchronizeOpenApiBeanInContext(applicationContext);
      final TransactionalOutboxHelper outboxHelper =
          SpringRuntimeBridge.getBean(applicationContext, TransactionalOutboxHelper.class);
      OutboxPollerLifecycleUtil.startPoller(applicationContext, outboxHelper);
      final DeveloperFriendlyDiagnosticsHelper diagnostics =
          SpringRuntimeBridge.getBean(
              applicationContext, DeveloperFriendlyDiagnosticsHelper.class);
      if (Objects.nonNull(diagnostics)) {
        final Object env =
            PureJavaPropertiesBinderBridge.extractEnvironmentOrNull(applicationContext);
        final io.github.natswarchuan.config.properties.ControllerToApiProperties props =
            SpringRuntimeBridge.getBean(
                applicationContext,
                io.github.natswarchuan.config.properties.ControllerToApiProperties.class);
        diagnostics.printWelcomeBanner(env, props);
      }
    } catch (final BaseBusinessException businessEx) {
      log.error(CommonConstant.LOG_SCAN_PROXY_EXCEPTION, businessEx.getMessage(), businessEx);
      throw businessEx;
    } catch (final Exception ex) {
      log.error(CommonConstant.STR_FAILED_TO_SCAN_AND_REGISTER_DYNAMIC, ex.getMessage(), ex);
      throw new InvalidConfigurationException(
          SecurityConstant.ERR_INVALID_CONFIGURATION,
          ex.getMessage());
    }
  }
}
