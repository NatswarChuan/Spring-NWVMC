package io.github.natswarchuan.core.bridge;

import io.github.natswarchuan.common.constant.BridgeConstant;
import io.github.natswarchuan.common.constant.HttpHeaderConstant;
import io.github.natswarchuan.common.context.DynamicHttpRequest;
import io.github.natswarchuan.common.context.DynamicHttpResponse;
import io.github.natswarchuan.common.util.JavaVersionGuardHelper;
import io.github.natswarchuan.common.util.ReflectionMetadataCacheUtil;
import java.lang.annotation.Annotation;
import java.lang.reflect.Constructor;
import java.lang.reflect.Method;
import java.util.Collections;
import java.util.HashMap;
import java.util.Map;
import java.util.Objects;
import lombok.extern.slf4j.Slf4j;

/**
 * Universal dynamic runtime bridge enabling framework integration with host containers without
 * compile-time imports, accelerated by {@link ReflectionMetadataCacheUtil}.
 *
 * <p>Detects host runtime versions, servlet namespaces (javax vs jakarta), and dynamically
 * delegates lifecycle, bean resolution, and event dispatching.
 *
 * @author NatswarChuan
 * @version 0.0.1
 * @since 2026-11-07
 */
@Slf4j
public final class SpringRuntimeBridge {

  static {
    JavaVersionGuardHelper.enforceJava21OrHigher();
  }

  private SpringRuntimeBridge() {
    // Utility bridge class - prevent instantiation
  }

  /**
   * Checks if Spring Framework context is present on the runtime classpath.
   *
   * @return true if Spring is available
   */
  public static boolean isSpringPresent() {
    return checkClassAvailability(BridgeConstant.CLASS_APPLICATION_CONTEXT);
  }

  /**
   * Checks if Jakarta Servlet API (Spring Boot 3 / Tomcat 10) is active.
   *
   * @return true if jakarta.servlet is present
   */
  public static boolean isJakartaServlet() {
    return checkClassAvailability(BridgeConstant.CLASS_JAKARTA_HTTP_SERVLET_REQUEST);
  }

  /**
   * Checks if Javax Servlet API (Spring Boot 2 / Tomcat 9) is active.
   *
   * @return true if javax.servlet is present
   */
  public static boolean isJavaxServlet() {
    return checkClassAvailability(BridgeConstant.CLASS_JAVAX_HTTP_SERVLET_REQUEST);
  }

  /**
   * Checks if Spring Security is present on the runtime classpath.
   *
   * @return true if Spring Security is available
   */
  public static boolean isSpringSecurityPresent() {
    return checkClassAvailability(BridgeConstant.CLASS_SECURITY_CONTEXT_HOLDER);
  }

  /**
   * Checks whether a specific class exists on the class loader using the L1 reflection cache.
   *
   * @param className fully qualified class name
   * @return true if class can be loaded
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
    Objects.requireNonNull(springContext, "Spring ApplicationContext cannot be null");
    return new SpringContextAdapter(springContext);
  }

  /**
   * Dynamically retrieves a bean from a Spring ApplicationContext by name.
   *
   * @param applicationContext Spring context instance
   * @param beanName bean name
   * @return bean instance or null
   */
  public static Object getBean(final Object applicationContext, final String beanName) {
    if (Objects.isNull(applicationContext)) {
      return null;
    }
    if (Objects.isNull(beanName)) {
      return null;
    }
    try {
      final Method getBeanMethod =
          ReflectionMetadataCacheUtil.resolveMethod(
              applicationContext.getClass(), "getBean", String.class);
      if (Objects.isNull(getBeanMethod)) {
        return null;
      }
      return getBeanMethod.invoke(applicationContext, beanName);
    } catch (final Exception ex) {
      log.debug("Reflective getBean('{}') failed: {}", beanName, ex.getMessage());
      return null;
    }
  }

  /**
   * Dynamically retrieves a bean from a Spring ApplicationContext by type.
   *
   * @param <T> required bean type
   * @param applicationContext Spring context instance
   * @param requiredType required class type
   * @return bean instance or null
   */
  @SuppressWarnings("unchecked")
  public static <T> T getBean(final Object applicationContext, final Class<T> requiredType) {
    if (Objects.isNull(applicationContext)) {
      return null;
    }
    if (Objects.isNull(requiredType)) {
      return null;
    }
    try {
      final Method getBeanMethod =
          ReflectionMetadataCacheUtil.resolveMethod(
              applicationContext.getClass(), "getBean", Class.class);
      if (Objects.isNull(getBeanMethod)) {
        return null;
      }
      return (T) getBeanMethod.invoke(applicationContext, requiredType);
    } catch (final Exception ex) {
      log.debug("Reflective getBean({}) failed: {}", requiredType.getSimpleName(), ex.getMessage());
      return null;
    }
  }

  /**
   * Dynamically checks if a bean exists in the Spring context.
   *
   * @param applicationContext Spring context instance
   * @param beanName bean name
   * @return true if bean exists
   */
  public static boolean containsBean(final Object applicationContext, final String beanName) {
    if (Objects.isNull(applicationContext)) {
      return false;
    }
    if (Objects.isNull(beanName)) {
      return false;
    }
    try {
      final Method method =
          ReflectionMetadataCacheUtil.resolveMethod(
              applicationContext.getClass(), "containsBean", String.class);
      if (Objects.isNull(method)) {
        return false;
      }
      final Object result = method.invoke(applicationContext, beanName);
      if (result instanceof Boolean booleanResult) {
        return booleanResult;
      }
      return false;
    } catch (final Exception ex) {
      return false;
    }
  }

  /**
   * Dynamically retrieves all beans with a given annotation from Spring ApplicationContext.
   *
   * @param applicationContext Spring context instance
   * @param annotationType annotation class
   * @return map of bean names to bean instances
   */
  @SuppressWarnings("unchecked")
  public static Map<String, Object> getBeansWithAnnotation(
      final Object applicationContext, final Class<? extends Annotation> annotationType) {
    if (Objects.isNull(applicationContext)) {
      return Collections.emptyMap();
    }
    if (Objects.isNull(annotationType)) {
      return Collections.emptyMap();
    }
    try {
      final Method method =
          ReflectionMetadataCacheUtil.resolveMethod(
              applicationContext.getClass(), "getBeansWithAnnotation", Class.class);
      if (Objects.isNull(method)) {
        return Collections.emptyMap();
      }
      final Object result = method.invoke(applicationContext, annotationType);
      if (result instanceof Map<?, ?> resultMap) {
        return (Map<String, Object>) resultMap;
      }
      return Collections.emptyMap();
    } catch (final Exception ex) {
      log.debug("Reflective getBeansWithAnnotation failed: {}", ex.getMessage());
      return Collections.emptyMap();
    }
  }

  /**
   * Dynamically publishes an event through Spring ApplicationEventPublisher.
   *
   * @param applicationContext Spring context instance
   * @param event event object
   */
  public static void publishEvent(final Object applicationContext, final Object event) {
    if (Objects.isNull(applicationContext)) {
      return;
    }
    if (Objects.isNull(event)) {
      return;
    }
    try {
      final Method method =
          ReflectionMetadataCacheUtil.resolveMethod(
              applicationContext.getClass(), "publishEvent", Object.class);
      if (Objects.nonNull(method)) {
        method.invoke(applicationContext, event);
      }
    } catch (final Exception ex) {
      log.debug("Reflective publishEvent failed: {}", ex.getMessage());
    }
  }

  /**
   * Resolves active HTTP servlet request from host RequestContextHolder via reflection.
   *
   * @return wrapped DynamicHttpRequest or null if outside HTTP request context
   */
  public static DynamicHttpRequest getCurrentHttpRequest() {
    final Object attrs = getCurrentRequestAttributes();
    if (Objects.isNull(attrs)) {
      return null;
    }
    try {
      final Method getReqMethod =
          ReflectionMetadataCacheUtil.resolveMethod(attrs.getClass(), "getRequest");
      if (Objects.isNull(getReqMethod)) {
        return null;
      }
      final Object req = getReqMethod.invoke(attrs);
      if (Objects.nonNull(req)) {
        return DynamicServletFilterBridge.wrapRequest(req);
      }
    } catch (final Exception ex) {
      log.debug("Reflective getRequest failed: {}", ex.getMessage());
    }
    return null;
  }

  /**
   * Resolves active HTTP servlet response from host RequestContextHolder via reflection.
   *
   * @return wrapped DynamicHttpResponse or null if outside HTTP request context
   */
  public static DynamicHttpResponse getCurrentHttpResponse() {
    final Object attrs = getCurrentRequestAttributes();
    if (Objects.isNull(attrs)) {
      return null;
    }
    try {
      final Method getRespMethod =
          ReflectionMetadataCacheUtil.resolveMethod(attrs.getClass(), "getResponse");
      if (Objects.isNull(getRespMethod)) {
        return null;
      }
      final Object resp = getRespMethod.invoke(attrs);
      if (Objects.nonNull(resp)) {
        return DynamicServletFilterBridge.wrapResponse(resp);
      }
    } catch (final Exception ex) {
      log.debug("Reflective getResponse failed: {}", ex.getMessage());
    }
    return null;
  }

  /**
   * Reflectively resolves RequestContextHolder.getRequestAttributes() using O(1) cached metadata.
   *
   * @return RequestAttributes object or null
   */
  public static Object getCurrentRequestAttributes() {
    try {
      final Class<?> holderClass =
          ReflectionMetadataCacheUtil.resolveClass(BridgeConstant.CLASS_REQUEST_CONTEXT_HOLDER);
      if (Objects.isNull(holderClass)) {
        return null;
      }
      final Method getAttrsMethod =
          ReflectionMetadataCacheUtil.resolveMethod(holderClass, "getRequestAttributes");
      if (Objects.isNull(getAttrsMethod)) {
        return null;
      }
      return getAttrsMethod.invoke(null);
    } catch (final Exception ignored) {
      return null;
    }
  }

  /**
   * Reflectively creates a host {@code ResponseEntity} instance without compile-time imports.
   *
   * @param statusCode HTTP status code integer
   * @param traceId request trace identifier (optional)
   * @param body response body payload
   * @return ResponseEntity instance or raw body if host container is absent
   */
  public static Object createResponseEntity(
      final int statusCode, final String traceId, final Object body) {
    final Map<String, String> headers = new HashMap<>();
    if (Objects.nonNull(traceId)) {
      headers.put(HttpHeaderConstant.HEADER_TRACE_ID, traceId);
    }
    return createResponseEntityWithHeaders(statusCode, headers, body);
  }

  /**
   * Reflectively creates a host {@code ResponseEntity} instance with custom headers using O(1)
   * cached reflection handles.
   *
   * @param statusCode HTTP status code integer
   * @param headers HTTP header map
   * @param body response body payload
   * @return ResponseEntity instance or raw body if host container is absent
   */
  public static Object createResponseEntityWithHeaders(
      final int statusCode, final Map<String, String> headers, final Object body) {
    try {
      final Class<?> responseEntityClass =
          ReflectionMetadataCacheUtil.resolveClass(BridgeConstant.CLASS_RESPONSE_ENTITY);
      final Class<?> httpHeadersClass =
          ReflectionMetadataCacheUtil.resolveClass(BridgeConstant.CLASS_HTTP_HEADERS);
      final Constructor<?> headersCtor =
          ReflectionMetadataCacheUtil.resolveConstructor(httpHeadersClass);
      final Object springHeaders = headersCtor.newInstance();
      final Method addHeader =
          ReflectionMetadataCacheUtil.resolveMethod(
              httpHeadersClass, "add", String.class, String.class);
      if (Objects.nonNull(headers)) {
        for (final Map.Entry<String, String> entry : headers.entrySet()) {
          addHeader.invoke(springHeaders, entry.getKey(), entry.getValue());
        }
      }
      final Class<?> httpStatusCodeClass =
          ReflectionMetadataCacheUtil.resolveClass(BridgeConstant.CLASS_HTTP_STATUS_CODE);
      final Method valueOfMethod =
          ReflectionMetadataCacheUtil.resolveMethod(httpStatusCodeClass, "valueOf", int.class);
      final Object httpStatus = valueOfMethod.invoke(null, statusCode);
      final Class<?> multiValueMapClass =
          ReflectionMetadataCacheUtil.resolveClass(BridgeConstant.CLASS_MULTI_VALUE_MAP);
      final Constructor<?> ctor =
          ReflectionMetadataCacheUtil.resolveConstructor(
              responseEntityClass, Object.class, multiValueMapClass, httpStatusCodeClass);
      return ctor.newInstance(body, springHeaders, httpStatus);
    } catch (final Exception ex) {
      log.debug("Reflective createResponseEntity failed: {}", ex.getMessage());
      return body;
    }
  }
}
