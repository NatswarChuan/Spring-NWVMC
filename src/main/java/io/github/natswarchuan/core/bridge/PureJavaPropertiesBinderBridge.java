package io.github.natswarchuan.core.bridge;

import io.github.natswarchuan.common.constant.BridgeConstant;
import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.common.helper.MessageHelper;
import io.github.natswarchuan.common.util.PropertyKeySuggestionUtil;
import io.github.natswarchuan.common.util.ReflectionMetadataCacheUtil;
import io.github.natswarchuan.common.util.StartupDiagnosticsUtil;
import io.github.natswarchuan.config.properties.ControllerToApiProperties;
import io.github.natswarchuan.config.properties.FileStorageProperties;
import io.github.natswarchuan.exception.InvalidConfigurationException;
import io.github.natswarchuan.filter.TraceIdFilter;
import io.github.natswarchuan.module.event.helper.CloudEventPublisherHelper;
import io.github.natswarchuan.module.event.helper.EntityEventPublisherHelper;
import io.github.natswarchuan.module.integration.helper.ThirdPartyRestClientHelper;
import io.github.natswarchuan.module.realtime.websocket.helper.WebSocketEntityBroadcasterHelper;
import io.github.natswarchuan.module.storage.constant.StorageConstant;
import io.github.natswarchuan.module.tracing.helper.W3cTraceContextPropagatorHelper;
import jakarta.servlet.Filter;
import java.lang.reflect.Constructor;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.util.Objects;
import lombok.extern.slf4j.Slf4j;

/**
 * Pure Java reflection bridge binding framework {@code @ConfigurationProperties} and registering core
 * runtime singletons and servlet filters into the host {@code BeanFactory}.
 *
 * @author NatswarChuan
 * @version 0.0.1
 * @since 2026-11-15
 */
@Slf4j
public final class PureJavaPropertiesBinderBridge {

  private PureJavaPropertiesBinderBridge() {
    throw new UnsupportedOperationException(CommonConstant.MSG_UTILITY_CLASS);
  }

  /**
   * Binds and registers {@link ControllerToApiProperties} and {@link FileStorageProperties}.
   *
   * @param applicationContext host ApplicationContext
   * @param beanFactory host ConfigurableListableBeanFactory
   */
  public static void bindAndRegisterProperties(
      final Object applicationContext, final Object beanFactory) {
    bindAndRegisterPropertiesFromEnvironment(
        extractEnvironmentOrNull(applicationContext), beanFactory);
  }

  /**
   * Binds and registers {@link ControllerToApiProperties} and {@link FileStorageProperties}
   * directly from a Spring {@code Environment}, warning on unknown {@code app.framework.*} keys.
   *
   * @param environment host Spring Environment (nullable)
   * @param beanFactory host ConfigurableListableBeanFactory or BeanDefinitionRegistry
   */
  public static void bindAndRegisterPropertiesFromEnvironment(
      final Object environment, final Object beanFactory) {
    PropertyKeySuggestionUtil.warnOnUnknownFrameworkProperties(environment);
    final ControllerToApiProperties mainProps =
        bindPropertiesFromEnvironmentOrDefault(
            environment, CommonConstant.CONFIG_PREFIX_FRAMEWORK, ControllerToApiProperties.class);
    StartupDiagnosticsUtil.validateAndHardenProperties(mainProps);
    PureJavaBeanRegistrarBridge.registerSingletonIfAbsent(
        beanFactory, CommonConstant.STR_CONTROLLER_TO_API_PROPERTIES, mainProps);

    final FileStorageProperties storageProps =
        resolveUnifiedStorageProperties(environment, mainProps);
    PureJavaBeanRegistrarBridge.registerSingletonIfAbsent(
        beanFactory, CommonConstant.STR_FILE_STORAGE_PROPERTIES, storageProps);
  }

  /**
   * Unifies {@link FileStorageProperties} with {@link ControllerToApiProperties#getStorage()} so
   * both beans refer to the single runtime-bound configuration instance.
   *
   * @param environment host Spring Environment (nullable)
   * @param mainProps bound root framework properties
   * @return unified {@link FileStorageProperties} instance
   */
  public static FileStorageProperties resolveUnifiedStorageProperties(
      final Object environment, final ControllerToApiProperties mainProps) {
    if (Objects.isNull(mainProps)) {
      return bindPropertiesFromEnvironmentOrDefault(
          environment, StorageConstant.CONFIG_PREFIX_STORAGE, FileStorageProperties.class);
    }
    final FileStorageProperties nested = mainProps.getStorage();
    if (Objects.nonNull(nested)) {
      return nested;
    }
    return bindPropertiesFromEnvironmentOrDefault(
        environment, StorageConstant.CONFIG_PREFIX_STORAGE, FileStorageProperties.class);
  }

  /**
   * Extracts the Spring {@code Environment} reflectively from an ApplicationContext or returns null.
   *
   * @param applicationContext host ApplicationContext (nullable)
   * @return resolved Environment or {@code null}
   */
  @SuppressWarnings(CommonConstant.SUPPRESS_DEPRECATION)
  public static Object extractEnvironmentOrNull(final Object applicationContext) {
    if (Objects.isNull(applicationContext)) {
      return null;
    }
    final Method getEnv =
        ReflectionMetadataCacheUtil.resolveMethod(
            applicationContext.getClass(), CommonConstant.STR_GET_ENVIRONMENT);
    if (Objects.isNull(getEnv)) {
      return null;
    }
    try {
      final Object env = getEnv.invoke(applicationContext);
      if (Objects.nonNull(env)) {
        BridgeConstant.ACTIVE_ENVIRONMENT.set(env);
      }
      return env;
    } catch (final Exception ex) {
      return null;
    }
  }

  /**
   * Binds a configuration properties class from the host Environment via Spring Binder or returns a
   * default instance.
   *
   * @param <T> properties type
   * @param applicationContext host ApplicationContext
   * @param prefix property prefix
   * @param targetClass target properties class
   * @return bound or default properties instance
   */
  @SuppressWarnings(CommonConstant.SUPPRESS_UNCHECKED)
  public static <T> T bindPropertiesOrDefault(
      final Object applicationContext, final String prefix, final Class<T> targetClass) {
    return PropertyBinderReflectionBridge.bindPropertiesFromEnvironmentOrDefault(
        extractEnvironmentOrNull(applicationContext), prefix, targetClass);
  }

  /**
   * Binds a configuration properties class directly from a Spring {@code Environment} or falls back
   * to its default constructor.
   *
   * @param <T> properties type
   * @param environment host Environment (nullable)
   * @param prefix property prefix
   * @param targetClass target properties class
   * @return bound or default properties instance
   */
  public static <T> T bindPropertiesFromEnvironmentOrDefault(
      final Object environment, final String prefix, final Class<T> targetClass) {
    return PropertyBinderReflectionBridge.bindPropertiesFromEnvironmentOrDefault(
        environment, prefix, targetClass);
  }

  /** Unwraps target exception cause when present. */
  public static Throwable resolveCauseOrSelf(final InvocationTargetException ex) {
    return PropertyBinderReflectionBridge.resolveCauseOrSelf(ex);
  }

  /** Instantiates a target properties class via cached no-arg constructor. */
  public static <T> T instantiateQuietly(final Class<T> targetClass) {
    return PropertyBinderReflectionBridge.instantiateQuietly(targetClass);
  }

  /**
   * Registers core runtime adapters, event helpers, and servlet filter registrations.
   *
   * @param applicationContext host ApplicationContext
   * @param beanFactory host ConfigurableListableBeanFactory
   */
  public static void registerCoreRuntimeSingletons(
      final Object applicationContext, final Object beanFactory) {
    final RuntimeContext runtimeContext =
        SpringRuntimeBridge.createFrameworkContextAdapter(applicationContext);
    PureJavaBeanRegistrarBridge.registerSingletonIfAbsent(
        beanFactory, CommonConstant.STR_FRAMEWORK_CONTEXT, runtimeContext);

    final ControllerToApiProperties boundProps = resolveFrameworkPropertiesOrNull(beanFactory);
    final boolean cloudAfterCommit = resolveCloudEventAfterCommitFlag(boundProps);
    final CloudEventPublisherHelper cloudHelper =
        new CloudEventPublisherHelper(runtimeContext, cloudAfterCommit);
    PureJavaBeanRegistrarBridge.registerSingletonIfAbsent(
        beanFactory, CommonConstant.STR_CLOUD_EVENT_PUBLISHER_HELPER, cloudHelper);

    final EntityEventPublisherHelper eventHelper =
        new EntityEventPublisherHelper(runtimeContext, cloudHelper);
    PureJavaBeanRegistrarBridge.registerSingletonIfAbsent(
        beanFactory, CommonConstant.STR_ENTITY_EVENT_PUBLISHER_HELPER, eventHelper);

    final TraceIdFilter traceIdFilter =
        new TraceIdFilter(new W3cTraceContextPropagatorHelper(), boundProps);
    PureJavaBeanRegistrarBridge.registerSingletonIfAbsent(
        beanFactory, BridgeConstant.FILTER_NAME_TRACE_ID, traceIdFilter);
    registerTraceFilterRegistrationBean(beanFactory, traceIdFilter);
  }

  /** Resolves {@code app.framework.event.cloud-event-after-commit} defaulting to {@code true}. */
  public static boolean resolveCloudEventAfterCommitFlag(final ControllerToApiProperties props) {
    if (Objects.isNull(props)) {
      return true;
    }
    if (Objects.isNull(props.getEvent())) {
      return true;
    }
    return props.getEvent().isCloudEventAfterCommit();
  }

  /**
   * Looks up bound {@link ControllerToApiProperties} from the host bean factory when available.
   *
   * @param beanFactory host ConfigurableListableBeanFactory
   * @return registered properties bean or {@code null}
   */
  public static ControllerToApiProperties resolveFrameworkPropertiesOrNull(
      final Object beanFactory) {
    if (Objects.isNull(beanFactory)) {
      return null;
    }
    try {
      final Object found = ReflectionMetadataCacheUtil
          .resolveMethod(beanFactory.getClass(), CommonConstant.STR_GET_BEAN, Class.class)
          .invoke(beanFactory, ControllerToApiProperties.class);
      if (found instanceof ControllerToApiProperties props) {
        return props;
      }
    } catch (final Exception ex) {
      log.debug(
          CommonConstant.STR_REFLECTIVE_BINDER_FALLBACK_FOR,
          ControllerToApiProperties.class.getSimpleName(),
          ex.getMessage(),
          ex);
    }
    return null;
  }

  /**
   * Reflectively creates and registers FilterRegistrationBean for TraceIdFilter.
   *
   * @param beanFactory host BeanFactory
   * @param traceIdFilter TraceIdFilter instance
   */
  public static void registerTraceFilterRegistrationBean(
      final Object beanFactory, final TraceIdFilter traceIdFilter) {
    try {
      final Filter filterProxy = (Filter) DynamicServletFilterBridge.createFilterProxy(traceIdFilter);
      final Class<?> regClass =
          ReflectionMetadataCacheUtil.resolveClass(BridgeConstant.CLASS_FILTER_REGISTRATION_BEAN);
      final Object registration =
          ReflectionMetadataCacheUtil.resolveConstructor(regClass).newInstance();
      ReflectionMetadataCacheUtil
          .resolveMethod(regClass, CommonConstant.STR_SET_FILTER, Filter.class)
          .invoke(registration, filterProxy);
      ReflectionMetadataCacheUtil
          .resolveMethod(regClass, CommonConstant.STR_SET_ORDER, int.class)
          .invoke(registration, BridgeConstant.HIGHEST_PRECEDENCE);
      ReflectionMetadataCacheUtil
          .resolveMethod(regClass, CommonConstant.STR_ADD_URL_PATTERNS, String[].class)
          .invoke(registration, (Object) new String[] {BridgeConstant.URL_PATTERN_ALL});
      ReflectionMetadataCacheUtil
          .resolveMethod(regClass, CommonConstant.STR_SET_NAME, String.class)
          .invoke(registration, BridgeConstant.FILTER_NAME_TRACE_ID);
      PureJavaBeanRegistrarBridge.registerSingletonIfAbsent(
          beanFactory, BridgeConstant.BEAN_TRACE_ID_FILTER_REGISTRATION, registration);
    } catch (final Exception ex) {
      log.debug(CommonConstant.STR_REFLECTIVE_FILTER_REGISTRATION_BEAN, ex.getMessage(), ex);
    }
  }
}

