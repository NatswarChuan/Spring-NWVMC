package io.github.natswarchuan.core.bridge;

import io.github.natswarchuan.common.util.StartupDiagnosticsUtil;

import io.github.natswarchuan.common.constant.BridgeConstant;
import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.common.helper.MessageHelper;
import io.github.natswarchuan.common.util.ReflectionMetadataCacheUtil;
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
    final ControllerToApiProperties mainProps = bindPropertiesOrDefault(
        applicationContext,
        CommonConstant.CONFIG_PREFIX_FRAMEWORK,
        ControllerToApiProperties.class);
    StartupDiagnosticsUtil.validateAndHardenProperties(mainProps);
    PureJavaBeanRegistrarBridge.registerSingletonIfAbsent(
        beanFactory, CommonConstant.STR_CONTROLLER_TO_API_PROPERTIES, mainProps);

    final FileStorageProperties storageProps = bindPropertiesOrDefault(
        applicationContext, StorageConstant.CONFIG_PREFIX_STORAGE, FileStorageProperties.class);
    PureJavaBeanRegistrarBridge.registerSingletonIfAbsent(
        beanFactory, CommonConstant.STR_FILE_STORAGE_PROPERTIES, storageProps);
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
    if (Objects.isNull(applicationContext)) {
      return instantiateQuietly(targetClass);
    }
    final Method getEnv = ReflectionMetadataCacheUtil.resolveMethod(
        applicationContext.getClass(), CommonConstant.STR_GET_ENVIRONMENT);
    if (Objects.isNull(getEnv)) {
      return instantiateQuietly(targetClass);
    }
    final Class<?> binderClass =
        ReflectionMetadataCacheUtil.resolveClass(BridgeConstant.CLASS_BINDER);
    if (Objects.isNull(binderClass)) {
      return instantiateQuietly(targetClass);
    }
    return invokeSpringBinderOrFailFast(
        applicationContext, getEnv, binderClass, prefix, targetClass);
  }

  /**
   * Executes Spring Boot property binding against the host environment and fails fast with
   * {@link InvalidConfigurationException} when property coercion or validation rejects config.
   *
   * @param <T> properties type
   * @param applicationContext host ApplicationContext
   * @param getEnv resolved getEnvironment method
   * @param binderClass resolved Binder class
   * @param prefix property prefix
   * @param targetClass target properties class
   * @return bound or default properties instance
   */
  @SuppressWarnings(CommonConstant.SUPPRESS_UNCHECKED)
  public static <T> T invokeSpringBinderOrFailFast(
      final Object applicationContext,
      final Method getEnv,
      final Class<?> binderClass,
      final String prefix,
      final Class<T> targetClass) {
    try {
      final Object environment = getEnv.invoke(applicationContext);
      if (Objects.isNull(environment)) {
        return instantiateQuietly(targetClass);
      }
      final Class<?> envClass =
          ReflectionMetadataCacheUtil.resolveClass(BridgeConstant.CLASS_ENVIRONMENT);
      final Object binder =
          ReflectionMetadataCacheUtil.resolveMethod(binderClass, CommonConstant.GETTER_PREFIX, envClass)
              .invoke(null, environment);
      final Object bound =
          ReflectionMetadataCacheUtil.resolveMethod(
                  binderClass, CommonConstant.STR_BIND_OR_CREATE, String.class, Class.class)
              .invoke(binder, prefix, targetClass);
      if (Objects.nonNull(bound)) {
        return (T) bound;
      }
      return instantiateQuietly(targetClass);
    } catch (final InvocationTargetException ex) {
      final Throwable cause = resolveCauseOrSelf(ex);
      log.error(CommonConstant.LOG_PROPERTY_BINDING_FAILED, prefix, cause.getMessage(), cause);
      throw new InvalidConfigurationException(
          CommonConstant.ERR_PROPERTY_BINDING_FAILED,
          String.format(
              CommonConstant.MSG_PROPERTY_BINDING_FAILED, prefix, cause.getMessage()));
    } catch (final Exception ex) {
      log.error(CommonConstant.LOG_PROPERTY_BINDING_FAILED, prefix, ex.getMessage(), ex);
      throw new InvalidConfigurationException(
          CommonConstant.ERR_PROPERTY_BINDING_FAILED,
          String.format(CommonConstant.MSG_PROPERTY_BINDING_FAILED, prefix, ex.getMessage()));
    }
  }

  /**
   * Unwraps the target cause from an {@link InvocationTargetException} when present.
   *
   * @param ex invocation exception
   * @return underlying cause or self
   */
  public static Throwable resolveCauseOrSelf(final InvocationTargetException ex) {
    final Throwable target = ex.getTargetException();
    if (Objects.nonNull(target)) {
      return target;
    }
    return ex;
  }

  /**
   * Instantiates a target properties class via its cached no-arg constructor.
   *
   * @param <T> target type
   * @param targetClass target class
   * @return new instance or {@code null}
   */
  @SuppressWarnings(CommonConstant.SUPPRESS_UNCHECKED)
  public static <T> T instantiateQuietly(final Class<T> targetClass) {
    try {
      final Constructor<?> ctor = ReflectionMetadataCacheUtil.resolveConstructor(targetClass);
      if (Objects.nonNull(ctor)) {
        return (T) ctor.newInstance();
      }
    } catch (final Exception ignored) {
      return null;
    }
    return null;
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

    final CloudEventPublisherHelper cloudHelper = new CloudEventPublisherHelper(runtimeContext);
    PureJavaBeanRegistrarBridge.registerSingletonIfAbsent(
        beanFactory, CommonConstant.STR_CLOUD_EVENT_PUBLISHER_HELPER, cloudHelper);

    final EntityEventPublisherHelper eventHelper =
        new EntityEventPublisherHelper(runtimeContext, cloudHelper);
    PureJavaBeanRegistrarBridge.registerSingletonIfAbsent(
        beanFactory, CommonConstant.STR_ENTITY_EVENT_PUBLISHER_HELPER, eventHelper);

    PureJavaBeanRegistrarBridge.registerSingletonIfAbsent(
        beanFactory, CommonConstant.STR_MESSAGE_HELPER, new MessageHelper());
    PureJavaBeanRegistrarBridge.registerSingletonIfAbsent(
        beanFactory,
        CommonConstant.STR_THIRD_PARTY_REST_CLIENT_HELPER,
        new ThirdPartyRestClientHelper());
    PureJavaBeanRegistrarBridge.registerSingletonIfAbsent(
        beanFactory,
        CommonConstant.STR_WEB_SOCKET_ENTITY_BROADCASTER_HELPER,
        new WebSocketEntityBroadcasterHelper());

    final ControllerToApiProperties boundProps = resolveFrameworkPropertiesOrNull(beanFactory);
    final TraceIdFilter traceIdFilter =
        new TraceIdFilter(new W3cTraceContextPropagatorHelper(), boundProps);
    PureJavaBeanRegistrarBridge.registerSingletonIfAbsent(
        beanFactory, BridgeConstant.FILTER_NAME_TRACE_ID, traceIdFilter);
    registerTraceFilterRegistrationBean(beanFactory, traceIdFilter);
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

