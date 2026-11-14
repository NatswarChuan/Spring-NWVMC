package io.github.natswarchuan.core.bridge;

import com.fasterxml.jackson.databind.ObjectMapper;
import io.github.natswarchuan.common.constant.BridgeConstant;
import io.github.natswarchuan.config.resolver.AutoBodyMethodArgumentResolver;
import io.github.natswarchuan.config.resolver.AutoParamMethodArgumentResolver;
import io.github.natswarchuan.config.resolver.AutoResponseBodyMethodReturnValueHandler;
import io.github.natswarchuan.config.resolver.AutoVariableMethodArgumentResolver;
import io.github.natswarchuan.exception.handler.GlobalExceptionHandler;
import jakarta.servlet.http.HttpServletResponse;
import java.io.OutputStream;
import java.lang.reflect.InvocationHandler;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.util.List;
import java.util.Objects;
import lombok.extern.slf4j.Slf4j;

/**
 * Universal dynamic reflection bridge adapting pure Java argument resolvers, return value handlers,
 * WebMvcConfigurer, and exception handlers into host Spring MVC runtime interfaces.
 *
 * <p>Contains zero compile-time Spring WebMVC imports.
 *
 * @author NatswarChuan
 * @version 0.0.1
 * @since 2026-11-08
 */
@Slf4j
public final class DynamicWebMvcBridge {

  private DynamicWebMvcBridge() {
    // Utility bridge class - prevent instantiation
  }

  /**
   * Creates a dynamic proxy implementing host WebMvcConfigurer to register framework argument resolvers
   * and return value handlers.
   *
   * @param validator host validator instance (optional)
   * @param objectMapper Jackson ObjectMapper instance
   * @return WebMvcConfigurer proxy instance
   */
  public static Object createWebMvcConfigurerProxy(final Object validator, final ObjectMapper objectMapper) {
    try {
      final Class<?> configurerInterface = Class.forName(BridgeConstant.CLASS_WEB_MVC_CONFIGURER);
      return Proxy.newProxyInstance(
          configurerInterface.getClassLoader(),
          new Class<?>[]{configurerInterface},
          new InvocationHandler() {
            @Override
            @SuppressWarnings("unchecked")
            public Object invoke(final Object proxy, final Method method, final Object[] args) throws Throwable {
              final String methodName = method.getName();
              if (Objects.equals(methodName, "getValidator")) {
                return validator;
              }
              if (Objects.equals(methodName, "addArgumentResolvers")) {
                final List<Object> resolvers = extractFirstListArg(args);
                if (Objects.nonNull(resolvers)) {
                  registerArgumentResolvers(resolvers, validator, objectMapper);
                }
                return null;
              }
              if (Objects.equals(methodName, "addReturnValueHandlers")) {
                final List<Object> handlers = extractFirstListArg(args);
                if (Objects.nonNull(handlers)) {
                  registerReturnValueHandlers(handlers, objectMapper);
                }
                return null;
              }
              if (Objects.equals(methodName, "hashCode")) {
                return System.identityHashCode(proxy);
              }
              if (Objects.equals(methodName, "equals")) {
                return proxy == args[0];
              }
              if (Objects.equals(methodName, "toString")) {
                return "DynamicWebMvcConfigurerProxy";
              }
              return null;
            }
          }
      );
    } catch (final Exception ex) {
      log.warn("Failed to create WebMvcConfigurer proxy: {}", ex.getMessage());
      return new Object();
    }
  }

  /**
   * Adds pure Java argument resolver proxies to the target list.
   *
   * @param resolvers target resolver list
   * @param validator host validator instance
   * @param objectMapper Jackson ObjectMapper
   */
  public static void registerArgumentResolvers(
      final List<Object> resolvers,
      final Object validator,
      final ObjectMapper objectMapper) {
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
      final List<Object> handlers,
      final ObjectMapper objectMapper) {
    handlers.add(createReturnValueHandlerProxy(new AutoResponseBodyMethodReturnValueHandler(objectMapper)));
  }

  /**
   * Creates a dynamic proxy implementing host HandlerExceptionResolver that delegates all controller
   * exceptions to {@link GlobalExceptionHandler} and serializes the resulting ResponseEntity.
   *
   * @param exceptionHandler pure Java GlobalExceptionHandler bean
   * @param objectMapper Jackson ObjectMapper
   * @return HandlerExceptionResolver proxy instance
   */
  public static Object createHandlerExceptionResolverProxy(
      final GlobalExceptionHandler exceptionHandler,
      final ObjectMapper objectMapper) {
    try {
      final Class<?> resolverInterface = Class.forName(BridgeConstant.CLASS_HANDLER_EXCEPTION_RESOLVER);
      final Class<?> orderedInterface = Class.forName(BridgeConstant.CLASS_ORDERED);
      final Class<?> mavClass = Class.forName(BridgeConstant.CLASS_MODEL_AND_VIEW);
      return Proxy.newProxyInstance(
          resolverInterface.getClassLoader(),
          new Class<?>[]{resolverInterface, orderedInterface},
          new InvocationHandler() {
            @Override
            public Object invoke(final Object proxy, final Method method, final Object[] args) throws Throwable {
              final String methodName = method.getName();
              if (Objects.equals(methodName, "getOrder")) {
                return BridgeConstant.HIGHEST_PRECEDENCE;
              }
              if (Objects.equals(methodName, "resolveException")) {
                final HttpServletResponse response = (HttpServletResponse) args[1];
                final Throwable ex = (Throwable) args[3];
                return handleAndWriteExceptionResponse(exceptionHandler, objectMapper, response, ex, mavClass);
              }
              if (Objects.equals(methodName, "hashCode")) {
                return System.identityHashCode(proxy);
              }
              if (Objects.equals(methodName, "equals")) {
                return proxy == args[0];
              }
              if (Objects.equals(methodName, "toString")) {
                return "DynamicGlobalHandlerExceptionResolverProxy";
              }
              return null;
            }
          }
      );
    } catch (final Exception ex) {
      log.warn("Failed to create HandlerExceptionResolver proxy: {}", ex.getMessage());
      return new Object();
    }
  }

  /**
   * Invokes GlobalExceptionHandler, writes status, headers, and JSON body into HttpServletResponse,
   * and returns an empty ModelAndView to signal exception resolution completion.
   *
   * @param exceptionHandler GlobalExceptionHandler instance
   * @param objectMapper Jackson ObjectMapper
   * @param response HttpServletResponse
   * @param ex thrown exception
   * @param mavClass ModelAndView class
   * @return empty ModelAndView instance
   */
  @SuppressWarnings("unchecked")
  public static Object handleAndWriteExceptionResponse(
      final GlobalExceptionHandler exceptionHandler,
      final ObjectMapper objectMapper,
      final HttpServletResponse response,
      final Throwable ex,
      final Class<?> mavClass) {
    try {
      final Throwable targetEx = unwrapExceptionCauseIfPresent(ex);
      final Object responseEntity = exceptionHandler.handleAnyException(targetEx);
      writeResponseEntityIfPresent(responseEntity, response, objectMapper);
      return mavClass.getDeclaredConstructor().newInstance();
    } catch (final Exception writeEx) {
      log.warn("Exception response serialization failed: {}", writeEx.getMessage());
      return null;
    }
  }

  /**
   * Extracts the first argument as a mutable List if present.
   *
   * @param args invocation arguments
   * @return List instance or null
   */
  @SuppressWarnings("unchecked")
  public static List<Object> extractFirstListArg(final Object[] args) {
    if (Objects.isNull(args)) {
      return null;
    }
    if (args.length <= 0) {
      return null;
    }
    if (args[0] instanceof List<?> rawList) {
      return (List<Object>) rawList;
    }
    return null;
  }

  /**
   * Unwraps wrapper exceptions (UndeclaredThrowableException, InvocationTargetException,
   * ServletException) to their underlying cause.
   *
   * @param ex thrown exception
   * @return unwrapped cause or original exception
   */
  public static Throwable unwrapExceptionCauseIfPresent(final Throwable ex) {
    if (Objects.isNull(ex.getCause())) {
      return ex;
    }
    final String exClassName = ex.getClass().getSimpleName();
    if (Objects.equals(exClassName, "UndeclaredThrowableException")) {
      return ex.getCause();
    }
    if (Objects.equals(exClassName, "InvocationTargetException")) {
      return ex.getCause();
    }
    if (Objects.equals(exClassName, "ServletException")) {
      return ex.getCause();
    }
    return ex;
  }

  /**
   * Writes status, headers, and JSON body from a ResponseEntity into HttpServletResponse.
   *
   * @param responseEntity ResponseEntity instance
   * @param response HttpServletResponse instance
   * @param objectMapper Jackson ObjectMapper
   * @throws Exception if reflective access or stream writing fails
   */
  public static void writeResponseEntityIfPresent(
      final Object responseEntity,
      final HttpServletResponse response,
      final ObjectMapper objectMapper)
      throws Exception {
    if (Objects.isNull(responseEntity)) {
      return;
    }
    if (Objects.isNull(response)) {
      return;
    }
    final Method getStatusCodeValue = responseEntity.getClass().getMethod("getStatusCode");
    final Object statusObj = getStatusCodeValue.invoke(responseEntity);
    final int statusCode = (int) statusObj.getClass().getMethod("value").invoke(statusObj);
    response.setStatus(statusCode);

    final Object headersObj =
        responseEntity.getClass().getMethod("getHeaders").invoke(responseEntity);
    if (headersObj instanceof java.util.Map<?, ?> headerMap) {
      for (final java.util.Map.Entry<?, ?> entry : headerMap.entrySet()) {
        writeSingleHeaderEntry(response, entry);
      }
    }

    final Object body = responseEntity.getClass().getMethod("getBody").invoke(responseEntity);
    response.setContentType("application/json;charset=UTF-8");
    response.setCharacterEncoding("UTF-8");
    if (Objects.isNull(body)) {
      return;
    }
    if (Objects.isNull(objectMapper)) {
      return;
    }
    final OutputStream out = response.getOutputStream();
    objectMapper.writeValue(out, body);
    out.flush();
  }

  /**
   * Writes a single multi-value header entry into HttpServletResponse.
   *
   * @param response HttpServletResponse instance
   * @param entry header map entry
   */
  public static void writeSingleHeaderEntry(
      final HttpServletResponse response, final java.util.Map.Entry<?, ?> entry) {
    final String key = String.valueOf(entry.getKey());
    final Object valList = entry.getValue();
    if (!(valList instanceof List<?> list)) {
      return;
    }
    if (list.isEmpty()) {
      return;
    }
    response.setHeader(key, String.valueOf(list.get(0)));
  }

  /**
   * Adapts a pure Java resolver into a Spring HandlerMethodArgumentResolver proxy.
   *
   * @param resolverInstance pure Java resolver instance
   * @return proxy implementing HandlerMethodArgumentResolver
   */
  public static Object createArgumentResolverProxy(final Object resolverInstance) {
    if (Objects.isNull(resolverInstance)) {
      return null;
    }
    try {
      final Class<?> targetInterface = Class.forName(BridgeConstant.CLASS_HANDLER_METHOD_ARGUMENT_RESOLVER);
      return Proxy.newProxyInstance(
          targetInterface.getClassLoader(),
          new Class<?>[]{targetInterface},
          new InvocationHandler() {
            @Override
            public Object invoke(final Object proxy, final Method method, final Object[] args) throws Throwable {
              final String methodName = method.getName();
              if (Objects.equals(methodName, "supportsParameter")) {
                final Method targetMethod = resolverInstance.getClass().getMethod("supportsParameter", Object.class);
                return targetMethod.invoke(resolverInstance, args[0]);
              }
              if (Objects.equals(methodName, "resolveArgument")) {
                final Method targetMethod = resolverInstance.getClass().getMethod(
                    "resolveArgument", Object.class, Object.class, Object.class, Object.class
                );
                return targetMethod.invoke(resolverInstance, args[0], args[1], args[2], args[3]);
              }
              if (Objects.equals(methodName, "hashCode")) {
                return System.identityHashCode(proxy);
              }
              if (Objects.equals(methodName, "equals")) {
                return proxy == args[0];
              }
              return method.invoke(resolverInstance, args);
            }
          }
      );
    } catch (final Exception ex) {
      log.warn("Failed to create HandlerMethodArgumentResolver proxy: {}", ex.getMessage());
      return resolverInstance;
    }
  }

  /**
   * Adapts a pure Java return value handler into a Spring HandlerMethodReturnValueHandler proxy.
   *
   * @param handlerInstance pure Java handler instance
   * @return proxy implementing HandlerMethodReturnValueHandler
   */
  public static Object createReturnValueHandlerProxy(final Object handlerInstance) {
    if (Objects.isNull(handlerInstance)) {
      return null;
    }
    try {
      final Class<?> targetInterface = Class.forName(BridgeConstant.CLASS_HANDLER_METHOD_RETURN_VALUE_HANDLER);
      return Proxy.newProxyInstance(
          targetInterface.getClassLoader(),
          new Class<?>[]{targetInterface},
          new InvocationHandler() {
            @Override
            public Object invoke(final Object proxy, final Method method, final Object[] args) throws Throwable {
              final String methodName = method.getName();
              if (Objects.equals(methodName, "supportsReturnType")) {
                final Method targetMethod = handlerInstance.getClass().getMethod("supportsReturnType", Object.class);
                return targetMethod.invoke(handlerInstance, args[0]);
              }
              if (Objects.equals(methodName, "handleReturnValue")) {
                final Method targetMethod = handlerInstance.getClass().getMethod(
                    "handleReturnValue", Object.class, Object.class, Object.class, Object.class
                );
                return targetMethod.invoke(handlerInstance, args[0], args[1], args[2], args[3]);
              }
              if (Objects.equals(methodName, "hashCode")) {
                return System.identityHashCode(proxy);
              }
              if (Objects.equals(methodName, "equals")) {
                return proxy == args[0];
              }
              return method.invoke(handlerInstance, args);
            }
          }
      );
    } catch (final Exception ex) {
      log.warn("Failed to create HandlerMethodReturnValueHandler proxy: {}", ex.getMessage());
      return handlerInstance;
    }
  }
}
