package io.github.natswarchuan.core.bridge;

import com.fasterxml.jackson.databind.ObjectMapper;
import io.github.natswarchuan.common.constant.BridgeConstant;
import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.common.constant.SecurityConstant;
import io.github.natswarchuan.common.util.ReflectionMetadataCacheUtil;
import io.github.natswarchuan.core.proxy.util.ControllerProxyObjectUtil;
import io.github.natswarchuan.config.handler.AutoResponseBodyMethodReturnValueHandler;
import io.github.natswarchuan.config.resolver.AutoBodyMethodArgumentResolver;
import io.github.natswarchuan.config.resolver.AutoParamMethodArgumentResolver;
import io.github.natswarchuan.config.resolver.AutoVariableMethodArgumentResolver;
import io.github.natswarchuan.core.bridge.dto.BridgeProxyInvocationDto;
import io.github.natswarchuan.exception.InvalidConfigurationException;
import io.github.natswarchuan.exception.handler.GlobalExceptionHandler;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.util.List;
import java.util.Objects;
import lombok.extern.slf4j.Slf4j;

/**
 * Universal dynamic reflection bridge adapting pure Java argument resolvers, return value handlers,
 * WebMvcConfigurer, and exception handlers into host Spring MVC runtime interfaces.
 *
 * <p>Contains zero compile-time Spring WebMVC imports and uses O(1) cached reflection lookups.
 *
 * @author NatswarChuan
 * @version 0.0.1
 * @since 2026-11-08
 */
@Slf4j
public final class DynamicWebMvcBridge {

  private DynamicWebMvcBridge() {
    throw new UnsupportedOperationException(CommonConstant.MSG_UTILITY_CLASS);
  }

  /**
   * Creates a dynamic proxy implementing host WebMvcConfigurer to register framework argument
   * resolvers and return value handlers.
   *
   * @param validator host validator instance (optional)
   * @param objectMapper Jackson ObjectMapper instance
   * @return WebMvcConfigurer proxy instance
   */
  public static Object createWebMvcConfigurerProxy(
      final Object validator, final ObjectMapper objectMapper) {
    try {
      final Class<?> configurerInterface =
          ReflectionMetadataCacheUtil.resolveClass(BridgeConstant.CLASS_WEB_MVC_CONFIGURER);
      return Proxy.newProxyInstance(
          configurerInterface.getClassLoader(),
          new Class<?>[] {configurerInterface},
          (proxy, method, args) ->
              invokeWebMvcConfigurerProxy(
                  BridgeProxyInvocationDto.builder()
                      .validator(validator).objectMapper(objectMapper)
                      .proxy(proxy).method(method).args(args).build()));
    } catch (final Exception ex) {
      log.error(CommonConstant.STR_FAILED_TO_CREATE_WEB_MVC_CONFIGURER, ex.getMessage(), ex);
      throw new InvalidConfigurationException(
          SecurityConstant.ERR_INVALID_CONFIGURATION, ex.getMessage());
    }
  }

  /**
   * Dispatches method invocations on the dynamic WebMvcConfigurer proxy.
   *
   * @param req proxy invocation descriptor
   * @return invocation result
   */
  public static Object invokeWebMvcConfigurerProxy(final BridgeProxyInvocationDto req) {
    final String methodName = req.getMethod().getName();
    if (Objects.equals(methodName, CommonConstant.STR_GET_VALIDATOR)) {
      return req.getValidator();
    }
    if (Objects.equals(methodName, CommonConstant.STR_ADD_ARGUMENT_RESOLVERS)) {
      registerResolversIfPresent(req.getArgs(), req.getValidator(), req.getObjectMapper());
      return null;
    }
    if (Objects.equals(methodName, CommonConstant.STR_ADD_RETURN_VALUE_HANDLERS)) {
      registerHandlersIfPresent(req.getArgs(), req.getObjectMapper());
      return null;
    }
    if (Objects.equals(methodName, CommonConstant.METHOD_EQUALS)) {
      return ControllerProxyObjectUtil.invokeProxyEquals(req.getProxy(), req.getArgs());
    }
    if (ControllerProxyObjectUtil.isObjectStandardMethod(methodName)) {
      return ControllerProxyObjectUtil.invokeStandardDescriptorMethod(
          req.getProxy(), CommonConstant.STR_DYNAMIC_WEB_MVC_CONFIGURER_PROXY, methodName);
    }
    return null;
  }

  /**
   * Registers framework argument resolvers when the host passes a valid resolver list.
   *
   * @param args proxy invocation arguments
   * @param validator host validator instance
   * @param objectMapper Jackson ObjectMapper
   */
  public static void registerResolversIfPresent(
      final Object[] args, final Object validator, final ObjectMapper objectMapper) {
    final List<Object> resolvers = extractFirstListArg(args);
    if (Objects.isNull(resolvers)) {
      return;
    }
    registerArgumentResolvers(resolvers, validator, objectMapper);
  }

  /**
   * Registers framework return value handlers when the host passes a valid handler list.
   *
   * @param args proxy invocation arguments
   * @param objectMapper Jackson ObjectMapper
   */
  public static void registerHandlersIfPresent(
      final Object[] args, final ObjectMapper objectMapper) {
    final List<Object> handlers = extractFirstListArg(args);
    if (Objects.isNull(handlers)) {
      return;
    }
    registerReturnValueHandlers(handlers, objectMapper);
  }

  /**
   * Adds pure Java argument resolver proxies to the target list.
   *
   * @param resolvers target resolver list
   * @param validator host validator instance
   * @param objectMapper Jackson ObjectMapper
   */
  public static void registerArgumentResolvers(
      final List<Object> resolvers, final Object validator, final ObjectMapper objectMapper) {
    resolvers.add(createArgumentResolverProxy(new AutoBodyMethodArgumentResolver(objectMapper, validator)));
    resolvers.add(createArgumentResolverProxy(new AutoParamMethodArgumentResolver()));
    resolvers.add(createArgumentResolverProxy(new AutoVariableMethodArgumentResolver()));
  }

  /**
   * Adds pure Java return value handler proxies to the target list.
   *
   * @param handlers target handler list
   * @param objectMapper Jackson ObjectMapper
   */
  public static void registerReturnValueHandlers(
      final List<Object> handlers, final ObjectMapper objectMapper) {
    handlers.add(createReturnValueHandlerProxy(new AutoResponseBodyMethodReturnValueHandler(objectMapper)));
  }

  /**
   * Creates a dynamic proxy implementing host HandlerExceptionResolver that delegates all
   * controller exceptions to {@link GlobalExceptionHandler}.
   *
   * @param exceptionHandler pure Java GlobalExceptionHandler bean
   * @param objectMapper Jackson ObjectMapper
   * @return HandlerExceptionResolver proxy instance
   */
  public static Object createHandlerExceptionResolverProxy(
      final GlobalExceptionHandler exceptionHandler, final ObjectMapper objectMapper) {
    return WebMvcExceptionResolverBridge.createHandlerExceptionResolverProxy(
        exceptionHandler, objectMapper);
  }

  /**
   * Extracts the first argument as a mutable List if present.
   *
   * @param args invocation arguments
   * @return List instance or {@code null}
   */
  @SuppressWarnings(CommonConstant.SUPPRESS_UNCHECKED)
  public static List<Object> extractFirstListArg(final Object[] args) {
    if (Objects.isNull(args)) {
      return null;
    }
    if (args.length <= CommonConstant.ZERO) {
      return null;
    }
    if (args[CommonConstant.ZERO] instanceof List<?> rawList) {
      return (List<Object>) rawList;
    }
    return null;
  }

  /**
   * Adapts a pure Java resolver into a Spring HandlerMethodArgumentResolver proxy.
   *
   * @param resolverInstance pure Java resolver instance
   * @return proxy implementing HandlerMethodArgumentResolver
   */
  public static Object createArgumentResolverProxy(final Object resolverInstance) {
    return DynamicWebMvcProxyBridge.createArgumentResolverProxy(resolverInstance);
  }

  /**
   * Adapts a pure Java return value handler into a Spring HandlerMethodReturnValueHandler proxy.
   *
   * @param handlerInstance pure Java handler instance
   * @return proxy implementing HandlerMethodReturnValueHandler
   */
  public static Object createReturnValueHandlerProxy(final Object handlerInstance) {
    return DynamicWebMvcProxyBridge.createReturnValueHandlerProxy(handlerInstance);
  }
}
