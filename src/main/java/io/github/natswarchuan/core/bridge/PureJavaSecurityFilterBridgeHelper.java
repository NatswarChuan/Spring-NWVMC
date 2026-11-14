package io.github.natswarchuan.core.bridge;

import com.fasterxml.jackson.databind.ObjectMapper;
import io.github.natswarchuan.common.constant.BridgeConstant;
import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.config.SecurityConfig;
import io.github.natswarchuan.filter.TraceIdFilter;
import io.github.natswarchuan.module.security.filter.JwtAuthenticationFilter;
import io.github.natswarchuan.module.security.handler.CustomAccessDeniedHandler;
import io.github.natswarchuan.module.security.handler.CustomAuthenticationEntryPoint;
import io.github.natswarchuan.module.security.helper.JwtTokenProviderHelper;
import jakarta.servlet.Filter;
import java.lang.reflect.Array;
import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.List;
import java.util.Objects;
import lombok.extern.slf4j.Slf4j;

/**
 * Pure Java reflection helper wiring stateless security filter chains into host servlet containers
 * and test filter decorators without compile-time Spring Security imports.
 *
 * @author NatswarChuan
 * @version 0.0.1
 * @since 2026-11-08
 */
@Slf4j
public final class PureJavaSecurityFilterBridgeHelper {

  private PureJavaSecurityFilterBridgeHelper() {
    // Utility bridge helper - prevent instantiation
  }

  /**
   * Replaces the default host SecurityFilterChain inside FilterChainProxy with the
   * stateless framework SecurityFilterChain.
   *
   * @param applicationContext host ApplicationContext
   */
  public static void wireSecurityFilterChainProxy(final Object applicationContext) {
    try {
      final Class<?> filterChainProxyClass = Class.forName(BridgeConstant.CLASS_FILTER_CHAIN_PROXY);
      final Class<?> chainInterface = Class.forName(BridgeConstant.CLASS_SECURITY_FILTER_CHAIN);
      Object customChain = SpringRuntimeBridge.getBean(
          applicationContext,
          BridgeConstant.BEAN_SECURITY_FILTER_CHAIN
      );
      if (!chainInterface.isInstance(customChain)) {
        customChain = buildFallbackSecurityFilterChain(applicationContext);
      }
      if (!chainInterface.isInstance(customChain)) {
        log.warn("SecurityFilterChainProxy wiring skipped: customChain is not SecurityFilterChain");
        return;
      }
      final Object newFilterChainProxy = filterChainProxyClass
          .getConstructor(chainInterface)
          .newInstance(customChain);
      final Object existingProxy = SpringRuntimeBridge.getBean(
          applicationContext,
          BridgeConstant.BEAN_SPRING_SECURITY_FILTER_CHAIN
      );
      if (Objects.nonNull(existingProxy)) {
        updateFilterChainProxyChains(existingProxy, customChain);
      }
      wireSecurityRegistrationBeanDelegate(applicationContext, newFilterChainProxy);
      wireServletContainerSecurityFilterDelegate(applicationContext, newFilterChainProxy, customChain);
      wireMockMvcEmbeddedFilterChainProxy(applicationContext, newFilterChainProxy, customChain);
      log.info(
          "Stateless SecurityFilterChain wired: chain={}, existingProxy={}",
          customChain.getClass().getSimpleName(),
          Objects.nonNull(existingProxy));
    } catch (final Exception ex) {
      log.warn("SecurityFilterChainProxy wiring failed: {}", ex.getMessage());
    }
  }

  /**
   * Traverses the embedded servlet container context (Tomcat StandardContext) to wire the
   * stateless FilterChainProxy directly into the active ApplicationFilterConfig delegate.
   *
   * @param applicationContext host ApplicationContext
   * @param newFilterChainProxy stateless FilterChainProxy instance
   * @param customChain stateless SecurityFilterChain
   */
  public static void wireServletContainerSecurityFilterDelegate(
      final Object applicationContext,
      final Object newFilterChainProxy,
      final Object customChain) {
    try {
      final Object servletContext =
          applicationContext.getClass().getMethod("getServletContext").invoke(applicationContext);
      final Object catalinaAppContext = extractFieldValue(servletContext, "context");
      final Object standardContext = extractFieldValue(catalinaAppContext, "context");
      if (Objects.isNull(standardContext)) {
        return;
      }
      final Object filterConfig =
          standardContext
              .getClass()
              .getMethod("findFilterConfig", String.class)
              .invoke(standardContext, BridgeConstant.BEAN_SPRING_SECURITY_FILTER_CHAIN);
      final Object activeFilter = extractFieldValue(filterConfig, "filter");
      if (Objects.nonNull(activeFilter)) {
        unwrapAndWireFilterDelegate(activeFilter, newFilterChainProxy, customChain);
        log.info(
            "Embedded Servlet Container security filter delegate wired: {}",
            activeFilter.getClass().getName());
      }
    } catch (final Exception ex) {
      log.debug("Servlet container filter delegate wiring skipped: {}", ex.getMessage());
    }
  }

  /**
   * Reflectively reads a field value from the given target hierarchy, returning null if absent.
   *
   * @param source target object instance
   * @param fieldName field name to read
   * @return field value or null
   */
  public static Object extractFieldValue(final Object source, final String fieldName) {
    if (Objects.isNull(source)) {
      return null;
    }
    try {
      final Field field =
          PureJavaBeanRegistrarBridgeHelper.findFieldInHierarchy(source.getClass(), fieldName);
      if (Objects.isNull(field)) {
        return null;
      }
      field.setAccessible(true);
      return field.get(source);
    } catch (final Exception ex) {
      return null;
    }
  }

  /**
   * Builds a fallback stateless SecurityFilterChain using SecurityConfig if the bean was not yet resolved.
   *
   * @param applicationContext host ApplicationContext
   * @return constructed SecurityFilterChain or null
   */
  public static Object buildFallbackSecurityFilterChain(final Object applicationContext) {
    final RuntimeContext ctx = SpringRuntimeBridge.createFrameworkContextAdapter(applicationContext);
    final SecurityConfig securityConfig = new SecurityConfig(ctx);
    final ObjectMapper mapper = PureJavaWebMvcBootstrapBridgeHelper.resolveObjectMapper(applicationContext);
    return securityConfig.securityFilterChain(
        new JwtAuthenticationFilter(new JwtTokenProviderHelper()),
        new CustomAuthenticationEntryPoint(mapper),
        new CustomAccessDeniedHandler(mapper)
    );
  }

  /**
   * Injects the stateless FilterChainProxy directly into the host securityFilterChainRegistration bean.
   *
   * @param applicationContext host ApplicationContext
   * @param newFilterChainProxy stateless FilterChainProxy instance
   */
  public static void wireSecurityRegistrationBeanDelegate(
      final Object applicationContext,
      final Object newFilterChainProxy) {
    try {
      final Object regBean = SpringRuntimeBridge.getBean(
          applicationContext,
          BridgeConstant.BEAN_SECURITY_FILTER_CHAIN_REGISTRATION
      );
      if (Objects.isNull(regBean)) {
        return;
      }
      final Object delegatingFilter = regBean.getClass().getMethod("getFilter").invoke(regBean);
      if (Objects.isNull(delegatingFilter)) {
        return;
      }
      final Field delegateField = PureJavaBeanRegistrarBridgeHelper.findFieldInHierarchy(
          delegatingFilter.getClass(),
          "delegate"
      );
      if (Objects.nonNull(delegateField)) {
        delegateField.setAccessible(true);
        delegateField.set(delegatingFilter, newFilterChainProxy);
      }
    } catch (final Exception ex) {
      log.debug("securityFilterChainRegistration wiring skipped: {}", ex.getMessage());
    }
  }

  /**
   * Updates the filterChains field on a FilterChainProxy instance and its unwrapped AOP target.
   *
   * @param candidate FilterChainProxy or proxy wrapper
   * @param customChain stateless SecurityFilterChain
   */
  public static void updateFilterChainProxyChains(final Object candidate, final Object customChain) {
    if (Objects.isNull(candidate)) {
      return;
    }
    try {
      final Object rawTarget = unwrapAopProxyTarget(candidate);
      final Field chainsField = PureJavaBeanRegistrarBridgeHelper.findFieldInHierarchy(
          rawTarget.getClass(),
          "filterChains"
      );
      if (Objects.isNull(chainsField)) {
        return;
      }
      chainsField.setAccessible(true);
      chainsField.set(rawTarget, List.of(customChain));
      if (!Objects.equals(candidate, rawTarget)) {
        chainsField.set(candidate, List.of(customChain));
      }
    } catch (final Exception ex) {
      log.debug("Failed to update FilterChainProxy chains: {}", ex.getMessage());
    }
  }

  /**
   * Traverses MockMvc filter decorators in test contexts to ensure any embedded FilterChainProxy
   * uses the framework's stateless SecurityFilterChain and prepends TraceIdFilter.
   *
   * @param applicationContext host ApplicationContext
   * @param newFilterChainProxy stateless FilterChainProxy instance
   * @param customChain stateless SecurityFilterChain
   */
  public static void wireMockMvcEmbeddedFilterChainProxy(
      final Object applicationContext,
      final Object newFilterChainProxy,
      final Object customChain) {
    try {
      final Class<?> mockMvcClass = Class.forName(BridgeConstant.CLASS_MOCK_MVC);
      final Object mockMvc = SpringRuntimeBridge.getBean(applicationContext, mockMvcClass);
      if (Objects.isNull(mockMvc)) {
        return;
      }
      final Field filtersField = PureJavaBeanRegistrarBridgeHelper.findFieldInHierarchy(mockMvcClass, "filters");
      if (Objects.isNull(filtersField)) {
        return;
      }
      filtersField.setAccessible(true);
      final Object[] filters = (Object[]) filtersField.get(mockMvc);
      if (Objects.isNull(filters)) {
        return;
      }
      for (final Object filter : filters) {
        unwrapAndWireFilterDelegate(filter, newFilterChainProxy, customChain);
      }
      prependTraceFilterToMockMvc(mockMvc, filtersField, filters);
    } catch (final Exception ex) {
      log.debug("MockMvc embedded FilterChainProxy wiring skipped: {}", ex.getMessage());
    }
  }

  /**
   * Prepends a MockMvcFilterDecorator wrapping TraceIdFilter to the MockMvc filter array.
   *
   * @param mockMvc MockMvc instance
   * @param filtersField MockMvc filters field
   * @param existingFilters existing Filter array
   */
  public static void prependTraceFilterToMockMvc(
      final Object mockMvc,
      final Field filtersField,
      final Object[] existingFilters) {
    try {
      final Class<?> decoratorClass = Class.forName(BridgeConstant.CLASS_MOCK_MVC_FILTER_DECORATOR);
      final Constructor<?> ctor = decoratorClass.getDeclaredConstructor(Filter.class, String[].class);
      ctor.setAccessible(true);
      final Filter traceProxy = (Filter) DynamicServletFilterBridge.createFilterProxy(new TraceIdFilter());
      final Object traceDecorator = ctor.newInstance(
          traceProxy,
          new String[]{BridgeConstant.URL_PATTERN_ALL}
      );
      final Object newArray = Array.newInstance(
          existingFilters.getClass().getComponentType(),
          existingFilters.length + CommonConstant.ONE
      );
      Array.set(newArray, CommonConstant.ZERO, traceDecorator);
      for (int i = CommonConstant.ZERO; i < existingFilters.length; i++) {
        Array.set(newArray, i + CommonConstant.ONE, existingFilters[i]);
      }
      filtersField.set(mockMvc, newArray);
    } catch (final Exception ex) {
      log.debug("Prepending TraceIdFilter to MockMvc skipped: {}", ex.getMessage());
    }
  }

  /**
   * Unwraps nested filter delegates and updates any discovered FilterChainProxy or DelegatingFilterProxy.
   *
   * @param filter filter wrapper
   * @param newFilterChainProxy stateless FilterChainProxy instance
   * @param customChain stateless SecurityFilterChain
   */
  public static void unwrapAndWireFilterDelegate(
      final Object filter,
      final Object newFilterChainProxy,
      final Object customChain) {
    Object current = filter;
    for (int depth = CommonConstant.ZERO; depth < BridgeConstant.MAX_FILTER_UNWRAP_DEPTH; depth++) {
      if (Objects.isNull(current)) {
        return;
      }
      final Object unwrapped = unwrapAopProxyTarget(current);
      final String className = unwrapped.getClass().getName();
      if (className.contains("FilterChainProxy")) {
        updateFilterChainProxyChains(unwrapped, customChain);
        return;
      }
      final Field delegateField = PureJavaBeanRegistrarBridgeHelper.findFieldInHierarchy(
          unwrapped.getClass(),
          "delegate"
      );
      if (Objects.isNull(delegateField)) {
        return;
      }
      current = advanceOrInjectFilterDelegate(unwrapped, delegateField, className, newFilterChainProxy);
    }
  }

  /**
   * Injects newFilterChainProxy if the target is a DelegatingFilterProxy, or returns the next nested delegate.
   *
   * @param unwrapped current unwrapped filter
   * @param delegateField delegate field descriptor
   * @param className current class name
   * @param newFilterChainProxy stateless FilterChainProxy instance
   * @return next delegate object or null if terminal
   */
  public static Object advanceOrInjectFilterDelegate(
      final Object unwrapped,
      final Field delegateField,
      final String className,
      final Object newFilterChainProxy) {
    try {
      delegateField.setAccessible(true);
      if (className.contains("DelegatingFilterProxy")) {
        delegateField.set(unwrapped, newFilterChainProxy);
        return null;
      }
      return delegateField.get(unwrapped);
    } catch (final Exception ex) {
      return null;
    }
  }

  /**
   * Unwraps a host AOP proxy (Advised) to retrieve its underlying target instance if proxied.
   *
   * @param candidate bean instance potentially wrapped by CGLIB or JDK dynamic proxy
   * @return underlying target object or the candidate itself
   */
  public static Object unwrapAopProxyTarget(final Object candidate) {
    if (Objects.isNull(candidate)) {
      return null;
    }
    try {
      final Method getTargetSource = candidate.getClass().getMethod("getTargetSource");
      final Object targetSource = getTargetSource.invoke(candidate);
      if (Objects.isNull(targetSource)) {
        return candidate;
      }
      final Object target = targetSource.getClass().getMethod("getTarget").invoke(targetSource);
      if (Objects.nonNull(target)) {
        return target;
      }
    } catch (final Exception ignored) {
      // Not an Advised proxy
    }
    return candidate;
  }
}

