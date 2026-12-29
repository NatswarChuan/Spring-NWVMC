package io.github.natswarchuan.core.bridge;

import io.github.natswarchuan.common.constant.BridgeConstant;
import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.common.context.DynamicHttpRequest;
import io.github.natswarchuan.common.context.DynamicHttpResponse;
import io.github.natswarchuan.common.util.JavaVersionGuardUtil;
import io.github.natswarchuan.common.util.ReflectionMetadataCacheUtil;
import java.lang.annotation.Annotation;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.util.Map;
import java.util.Objects;
import lombok.extern.slf4j.Slf4j;

/**
 * Universal dynamic runtime bridge enabling framework integration with host containers without
 * compile-time imports, accelerated by {@link ReflectionMetadataCacheUtil}.
 *
 * @author NatswarChuan
 * @version 0.0.1
 * @since 2026-11-07
 */
@Slf4j
public final class SpringRuntimeBridge {

  static {
    JavaVersionGuardUtil.enforceJava21OrHigher();
  }

  private SpringRuntimeBridge() {
    throw new UnsupportedOperationException(CommonConstant.MSG_UTILITY_CLASS);
  }

  /**
   * Checks if Spring Framework context is present on the runtime classpath.
   *
   * @return {@code true} if Spring is available
   */
  public static boolean isSpringPresent() {
    return checkClassAvailability(BridgeConstant.CLASS_APPLICATION_CONTEXT);
  }

  /**
   * Checks if Jakarta Servlet API (Spring Boot 3 / Tomcat 10) is active.
   *
   * @return {@code true} if jakarta.servlet is present
   */
  public static boolean isJakartaServlet() {
    return checkClassAvailability(BridgeConstant.CLASS_JAKARTA_HTTP_SERVLET_REQUEST);
  }

  /**
   * Checks if Javax Servlet API (Spring Boot 2 / Tomcat 9) is active.
   *
   * @return {@code true} if javax.servlet is present
   */
  public static boolean isJavaxServlet() {
    return checkClassAvailability(BridgeConstant.CLASS_JAVAX_HTTP_SERVLET_REQUEST);
  }

  /**
   * Checks if Spring Security is present on the runtime classpath.
   *
   * @return {@code true} if Spring Security is available
   */
  public static boolean isSpringSecurityPresent() {
    return checkClassAvailability(BridgeConstant.CLASS_SECURITY_CONTEXT_HOLDER);
  }

  /**
   * Checks whether a specific class exists on the class loader using the L1 reflection cache.
   *
   * @param className fully qualified class name
   * @return {@code true} if class can be loaded
   */
  public static boolean checkClassAvailability(final String className) {
    return Objects.nonNull(ReflectionMetadataCacheUtil.resolveClass(className));
  }

  /**
   * Wraps a Spring ApplicationContext instance into a pure Java {@link RuntimeContext}.
   *
   * @param springContext Spring ApplicationContext instance
   * @return pure Java RuntimeContext adapter
   */
  public static RuntimeContext createFrameworkContextAdapter(final Object springContext) {
    Objects.requireNonNull(
        springContext, CommonConstant.STR_SPRING_APPLICATION_CONTEXT_CANNOT_BE);
    return new SpringContextAdapter(springContext);
  }

  /**
   * Dynamically retrieves a bean from a Spring ApplicationContext by name.
   *
   * @param applicationContext Spring context instance
   * @param beanName bean name
   * @return bean instance or {@code null}
   */
  public static Object getBean(final Object applicationContext, final String beanName) {
    if (Objects.isNull(applicationContext)) {
      return null;
    }
    if (Objects.isNull(beanName)) {
      return null;
    }
    try {
      final java.lang.invoke.MethodHandle getBeanHandle =
          io.github.natswarchuan.common.util.MethodHandleCacheUtil.resolveMethodHandle(
              applicationContext.getClass(), CommonConstant.STR_GET_BEAN, String.class);
      if (Objects.isNull(getBeanHandle)) {
        return null;
      }
      return getBeanHandle.invoke(applicationContext, beanName);
    } catch (final Throwable ex) {
      log.debug(
          CommonConstant.STR_REFLECTIVE_GET_BEAN_FAILED,
          beanName,
          extractThrowableMessage(ex));
      return null;
    }
  }

  /**
   * Dynamically retrieves a bean from a Spring ApplicationContext by type.
   *
   * @param <T> required bean type
   * @param applicationContext Spring context instance
   * @param requiredType required class type
   * @return bean instance or {@code null}
   */
  @SuppressWarnings(CommonConstant.SUPPRESS_UNCHECKED)
  public static <T> T getBean(final Object applicationContext, final Class<T> requiredType) {
    if (Objects.isNull(applicationContext)) {
      return null;
    }
    if (Objects.isNull(requiredType)) {
      return null;
    }
    try {
      final java.lang.invoke.MethodHandle getBeanHandle =
          io.github.natswarchuan.common.util.MethodHandleCacheUtil.resolveMethodHandle(
              applicationContext.getClass(), CommonConstant.STR_GET_BEAN, Class.class);
      if (Objects.isNull(getBeanHandle)) {
        return null;
      }
      return (T) getBeanHandle.invoke(applicationContext, requiredType);
    } catch (final Throwable ex) {
      log.debug(
          CommonConstant.STR_REFLECTIVE_GET_BEAN_FAILED_2,
          requiredType.getSimpleName(),
          extractThrowableMessage(ex));
      return null;
    }
  }

  /**
   * Unwraps reflective invocation exceptions to extract a meaningful diagnostic message.
   *
   * @param throwable exception thrown during reflective invocation
   * @return underlying cause message or exception class name when message is absent
   */
  public static String extractThrowableMessage(final Throwable throwable) {
    if (Objects.isNull(throwable)) {
      return CommonConstant.EMPTY_STRING;
    }
    final Throwable target = unwrapInvocationTarget(throwable);
    if (Objects.nonNull(target.getMessage())) {
      return target.getMessage();
    }
    return target.getClass().getName();
  }

  /**
   * Unwraps {@link InvocationTargetException} when it carries a non-null target exception.
   *
   * @param throwable candidate exception
   * @return unwrapped target or original throwable
   */
  public static Throwable unwrapInvocationTarget(final Throwable throwable) {
    if (!(throwable instanceof InvocationTargetException invocationEx)) {
      return throwable;
    }
    if (Objects.nonNull(invocationEx.getTargetException())) {
      return invocationEx.getTargetException();
    }
    return throwable;
  }

  /**
   * Dynamically checks if a bean exists in the Spring context.
   *
   * @param applicationContext Spring context instance
   * @param beanName bean name
   * @return {@code true} if bean exists
   */
  public static boolean containsBean(final Object applicationContext, final String beanName) {
    return SpringContextBeanLookupBridge.containsBean(applicationContext, beanName);
  }

  /**
   * Dynamically retrieves all beans with a given annotation from Spring ApplicationContext.
   *
   * @param applicationContext Spring context instance
   * @param annotationType annotation class
   * @return map of bean names to bean instances
   */
  public static Map<String, Object> getBeansWithAnnotation(
      final Object applicationContext, final Class<? extends Annotation> annotationType) {
    return SpringContextBeanLookupBridge.getBeansWithAnnotation(applicationContext, annotationType);
  }

  /**
   * Dynamically retrieves all beans implementing {@code requiredType} from Spring context.
   *
   * @param <T> required contract type
   * @param applicationContext Spring context instance
   * @param requiredType contract class
   * @return map of bean names to instances
   */
  public static <T> Map<String, T> getBeansOfType(
      final Object applicationContext, final Class<T> requiredType) {
    return SpringContextBeanLookupBridge.getBeansOfType(applicationContext, requiredType);
  }

  /**
   * Dynamically publishes an event through Spring ApplicationEventPublisher.
   *
   * @param applicationContext Spring context instance
   * @param event event object
   */
  public static void publishEvent(final Object applicationContext, final Object event) {
    SpringContextBeanLookupBridge.publishEvent(applicationContext, event);
  }

  /**
   * Delegates active HTTP request extraction to {@link SpringWebContextBridge}.
   *
   * @return wrapped DynamicHttpRequest or {@code null}
   */
  public static DynamicHttpRequest getCurrentHttpRequest() {
    return SpringWebContextBridge.getCurrentHttpRequest();
  }

  /**
   * Delegates active HTTP response extraction to {@link SpringWebContextBridge}.
   *
   * @return wrapped DynamicHttpResponse or {@code null}
   */
  public static DynamicHttpResponse getCurrentHttpResponse() {
    return SpringWebContextBridge.getCurrentHttpResponse();
  }

  /**
   * Delegates RequestAttributes extraction to {@link SpringWebContextBridge}.
   *
   * @return RequestAttributes object or {@code null}
   */
  public static Object getCurrentRequestAttributes() {
    return SpringWebContextBridge.getCurrentRequestAttributes();
  }

  /**
   * Delegates ResponseEntity construction to {@link SpringWebContextBridge}.
   *
   * @param statusCode HTTP status code integer
   * @param traceId request trace identifier (optional)
   * @param body response body payload
   * @return ResponseEntity instance or raw body
   */
  public static Object createResponseEntity(
      final int statusCode, final String traceId, final Object body) {
    return SpringWebContextBridge.createResponseEntity(statusCode, traceId, body);
  }

  /**
   * Delegates custom-header ResponseEntity construction to {@link SpringWebContextBridge}.
   *
   * @param statusCode HTTP status code integer
   * @param headers HTTP header map
   * @param body response body payload
   * @return ResponseEntity instance or raw body
   */
  public static Object createResponseEntityWithHeaders(
      final int statusCode, final Map<String, String> headers, final Object body) {
    return SpringWebContextBridge.createResponseEntityWithHeaders(statusCode, headers, body);
  }
}
