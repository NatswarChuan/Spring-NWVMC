package io.github.natswarchuan.core.bridge;

import com.fasterxml.jackson.databind.ObjectMapper;
import io.github.natswarchuan.common.constant.BridgeConstant;
import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.common.util.ObjectMapperFactoryUtil;
import io.github.natswarchuan.common.util.PureJavaClasspathScannerUtil;
import io.github.natswarchuan.common.util.ReflectionMetadataCacheUtil;
import io.github.natswarchuan.config.resolver.AutoBodyMethodArgumentResolver;
import io.github.natswarchuan.config.resolver.AutoParamMethodArgumentResolver;
import io.github.natswarchuan.config.handler.AutoResponseBodyMethodReturnValueHandler;
import io.github.natswarchuan.config.properties.ControllerToApiProperties;
import io.github.natswarchuan.config.properties.FileStorageProperties;
import io.github.natswarchuan.config.resolver.AutoVariableMethodArgumentResolver;
import io.github.natswarchuan.core.annotation.AutoRestController;
import io.github.natswarchuan.core.bridge.dto.BridgeWiringContextDto;
import io.github.natswarchuan.exception.handler.GlobalExceptionHandler;
import io.github.natswarchuan.module.storage.controller.FileStorageController;
import java.beans.Introspector;
import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import lombok.extern.slf4j.Slf4j;

/**
 * Pure Java reflection helper wiring WebMVC argument resolvers, return value handlers,
 * exception handler composites, and concrete controller endpoints without compile-time Spring imports.
 *
 * @author NatswarChuan
 * @version 0.0.1
 * @since 2026-11-08
 */
@Slf4j
public final class PureJavaWebMvcBootstrapBridge {

  private PureJavaWebMvcBootstrapBridge() {
    throw new UnsupportedOperationException(CommonConstant.MSG_UTILITY_CLASS);
  }

  /** Pre-pends pure Java resolvers and handlers into RequestMappingHandlerAdapter. */
  public static void wireWebMvcAdapterResolversAndHandlers(final Object applicationContext) {
    try {
      final Class<?> adapterClass =
          ReflectionMetadataCacheUtil.resolveClass(BridgeConstant.CLASS_REQUEST_MAPPING_HANDLER_ADAPTER);
      if (Objects.isNull(adapterClass)) {
        return;
      }
      final Object adapter = SpringRuntimeBridge.getBean(applicationContext, adapterClass);
      if (Objects.isNull(adapter)) {
        return;
      }
      final ObjectMapper objectMapper = resolveObjectMapper(applicationContext);
      final Object validator = resolveHostValidator(applicationContext);
      final ControllerToApiProperties frameworkProps =
          SpringRuntimeBridge.getBean(applicationContext, ControllerToApiProperties.class);
      prependAdapterArgumentResolversWithProps(
          adapterClass, adapter, buildArgumentResolvers(objectMapper, validator, frameworkProps));
      prependAdapterReturnValueHandlers(adapterClass, adapter, objectMapper);
    } catch (final Exception ex) {
      log.debug(CommonConstant.STR_REQUEST_MAPPING_HANDLER_ADAPTER_WIRI, ex.getMessage(), ex);
    }
  }

  /**
   * Prepends framework argument resolvers to RequestMappingHandlerAdapter.
   *
   * @param adapterClass RequestMappingHandlerAdapter class
   * @param adapter adapter instance
   * @param objectMapper Jackson ObjectMapper
   * @param validator host Validator instance
   * @throws Exception if reflective invocation fails
   */
  /** Builds ordered pure-Java framework argument resolvers with bound properties. */
  public static List<Object> buildArgumentResolvers(
      final ObjectMapper objectMapper,
      final Object validator,
      final ControllerToApiProperties frameworkProperties) {
    return List.of(
        DynamicWebMvcBridge.createArgumentResolverProxy(
            new AutoBodyMethodArgumentResolver(objectMapper, validator)),
        DynamicWebMvcBridge.createArgumentResolverProxy(
            new AutoParamMethodArgumentResolver(frameworkProperties)),
        DynamicWebMvcBridge.createArgumentResolverProxy(
            new AutoVariableMethodArgumentResolver(frameworkProperties)));
  }

  /** Prepends prebuilt argument resolvers ahead of default Spring MVC resolvers. */
  @SuppressWarnings(CommonConstant.SUPPRESS_UNCHECKED)
  public static void prependAdapterArgumentResolversWithProps(
      final Class<?> adapterClass, final Object adapter, final List<Object> frameworkResolvers)
      throws Exception {
    final List<Object> existing =
        (List<Object>)
            ReflectionMetadataCacheUtil
                .resolveMethod(adapterClass, CommonConstant.STR_GET_ARGUMENT_RESOLVERS)
                .invoke(adapter);
    final List<Object> merged = new ArrayList<>(frameworkResolvers);
    if (Objects.nonNull(existing)) {
      merged.addAll(existing);
    }
    ReflectionMetadataCacheUtil
        .resolveMethod(adapterClass, CommonConstant.STR_SET_ARGUMENT_RESOLVERS, List.class)
        .invoke(adapter, merged);
  }

  /** Backward-compatible context helper delegating with default resolver properties. */
  public static void prependAdapterArgumentResolvers(final BridgeWiringContextDto ctx)
      throws Exception {
    prependAdapterArgumentResolversWithProps(
        ctx.getPrimaryClass(),
        ctx.getTarget(),
        buildArgumentResolvers(ctx.getObjectMapper(), ctx.getTertiary(), null));
  }

  /**
   * Prepends framework return value handlers to RequestMappingHandlerAdapter.
   *
   * @param adapterClass RequestMappingHandlerAdapter class
   * @param adapter adapter instance
   * @param objectMapper Jackson ObjectMapper
   * @throws Exception if reflective invocation fails
   */
  @SuppressWarnings(CommonConstant.SUPPRESS_UNCHECKED)
  public static void prependAdapterReturnValueHandlers(
      final Class<?> adapterClass,
      final Object adapter,
      final ObjectMapper objectMapper) throws Exception {
    final List<Object> existing = (List<Object>) ReflectionMetadataCacheUtil
        .resolveMethod(adapterClass, CommonConstant.STR_GET_RETURN_VALUE_HANDLERS)
        .invoke(adapter);
    final List<Object> merged = new ArrayList<>();
    merged.add(DynamicWebMvcBridge.createReturnValueHandlerProxy(
        new AutoResponseBodyMethodReturnValueHandler(objectMapper)
    ));
    if (Objects.nonNull(existing)) {
      merged.addAll(existing);
    }
    ReflectionMetadataCacheUtil
        .resolveMethod(adapterClass, CommonConstant.STR_SET_RETURN_VALUE_HANDLERS, List.class)
        .invoke(adapter, merged);
  }

  /**
   * Wires GlobalExceptionHandler into the host HandlerExceptionResolverComposite.
   *
   * @param applicationContext host ApplicationContext
   */
  @SuppressWarnings(CommonConstant.SUPPRESS_UNCHECKED)
  public static void wireGlobalExceptionHandlerResolver(final Object applicationContext) {
    try {
      final GlobalExceptionHandler exceptionHandler = SpringRuntimeBridge.getBean(
          applicationContext,
          GlobalExceptionHandler.class
      );
      if (Objects.isNull(exceptionHandler)) {
        return;
      }
      final ObjectMapper objectMapper = resolveObjectMapper(applicationContext);
      final Object resolverProxy = DynamicWebMvcBridge.createHandlerExceptionResolverProxy(
          exceptionHandler,
          objectMapper
      );
      final Object composite = PureJavaSecurityFilterBridge.unwrapAopProxyTarget(
          SpringRuntimeBridge.getBean(applicationContext, BridgeConstant.BEAN_HANDLER_EXCEPTION_RESOLVER)
      );
      if (Objects.isNull(composite)) {
        return;
      }
      final Field resolversField = ReflectionMetadataCacheUtil.resolveFieldByName(
          composite.getClass(),
          CommonConstant.STR_RESOLVERS
      );
      if (Objects.isNull(resolversField)) {
        return;
      }
      resolversField.setAccessible(true);
      final List<Object> current = (List<Object>) resolversField.get(composite);
      final List<Object> updated =
          WebMvcExceptionResolverBridge.buildOrderedResolverList(current, resolverProxy);
      resolversField.set(composite, updated);
    } catch (final Exception ex) {
      log.debug(CommonConstant.STR_GLOBAL_EXCEPTION_HANDLER_COMPOSITE_W, ex.getMessage(), ex);
    }
  }

  /**
   * Discovers and binds all concrete {@link AutoRestController} beans into RequestMappingHandlerMapping.
   *
   * @param applicationContext host ApplicationContext
   */
  public static void registerAllConcreteFrameworkControllers(final Object applicationContext) {
    final Object mappingHandler = resolveRequestMappingHandlerMapping(applicationContext);
    if (Objects.isNull(mappingHandler)) {
      return;
    }
    final List<Class<?>> controllerClasses = PureJavaClasspathScannerUtil.scanPackageForAnnotatedClasses(
        CommonConstant.BASE_SCAN_PACKAGE,
        AutoRestController.class
    );
    for (final Class<?> controllerClass : controllerClasses) {
      if (!shouldRegisterControllerClass(applicationContext, controllerClass)) {
        continue;
      }
      final String beanName = Introspector.decapitalize(controllerClass.getSimpleName());
      Object bean = SpringRuntimeBridge.getBean(applicationContext, beanName);
      if (Objects.isNull(bean)) {
        bean = SpringRuntimeBridge.getBean(applicationContext, controllerClass);
      }
      if (Objects.nonNull(bean)) {
        SpringMvcEndpointBridge.registerConcreteControllerEndpoints(mappingHandler, bean);
      }
    }
  }

  /**
   * Determines whether a discovered framework controller class should register HTTP routes based on
   * active feature switches.
   *
   * @param applicationContext host ApplicationContext
   * @param controllerClass discovered {@link AutoRestController} concrete class
   * @return {@code true} to bind endpoints into {@code RequestMappingHandlerMapping}
   */
  public static boolean shouldRegisterControllerClass(
      final Object applicationContext, final Class<?> controllerClass) {
    if (Objects.equals(controllerClass, FileStorageController.class)) {
      return isStorageEnabled(applicationContext);
    }
    return true;
  }

  /**
   * Resolves whether the storage subsystem is enabled from bound {@link FileStorageProperties}.
   *
   * @param applicationContext host ApplicationContext
   * @return {@code true} when enabled or when properties bean is absent
   */
  public static boolean isStorageEnabled(final Object applicationContext) {
    final FileStorageProperties props =
        SpringRuntimeBridge.getBean(applicationContext, FileStorageProperties.class);
    if (Objects.isNull(props)) {
      return true;
    }
    return props.isEnabled();
  }

  /**
   * Resolves RequestMappingHandlerMapping from the host ApplicationContext.
   *
   * @param applicationContext host ApplicationContext
   * @return RequestMappingHandlerMapping instance or null
   */
  public static Object resolveRequestMappingHandlerMapping(final Object applicationContext) {
    final Object byName = SpringRuntimeBridge.getBean(
        applicationContext,
        BridgeConstant.BEAN_REQUEST_MAPPING_HANDLER_MAPPING
    );
    if (Objects.nonNull(byName)) {
      return byName;
    }
    final Class<?> mappingClass =
        ReflectionMetadataCacheUtil.resolveClass(
            BridgeConstant.CLASS_REQUEST_MAPPING_HANDLER_MAPPING);
    if (Objects.isNull(mappingClass)) {
      return null;
    }
    return SpringRuntimeBridge.getBean(applicationContext, mappingClass);
  }

  /**
   * Resolves the active ObjectMapper bean or creates a fallback instance.
   *
   * @param applicationContext host ApplicationContext
   * @return ObjectMapper instance
   */
  public static ObjectMapper resolveObjectMapper(final Object applicationContext) {
    final ObjectMapper bean = SpringRuntimeBridge.getBean(applicationContext, ObjectMapper.class);
    if (Objects.nonNull(bean)) {
      return bean;
    }
    return ObjectMapperFactoryUtil.createDefaultMapper();
  }

  /**
   * Resolves the host Validator bean from the ApplicationContext if present.
   *
   * @param applicationContext host ApplicationContext
   * @return Validator instance or null
   */
  public static Object resolveHostValidator(final Object applicationContext) {
    final Class<?> validatorClass =
        ReflectionMetadataCacheUtil.resolveClass(BridgeConstant.CLASS_SPRING_VALIDATOR);
    if (Objects.isNull(validatorClass)) {
      return null;
    }
    return SpringRuntimeBridge.getBean(applicationContext, validatorClass);
  }
}

