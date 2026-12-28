package io.github.natswarchuan.core.bridge;

import io.github.natswarchuan.common.constant.BridgeConstant;
import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.common.util.ReflectionMetadataCacheUtil;
import io.github.natswarchuan.core.bridge.dto.BridgeWiringContextDto;
import io.github.natswarchuan.filter.TraceIdFilter;
import jakarta.servlet.Filter;
import java.lang.reflect.Array;
import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.Objects;
import lombok.extern.slf4j.Slf4j;

/**
 * Pure Java reflection bridge wiring stateless Spring Security filter chains into embedded Tomcat
 * container filter configs and MockMvc test filter decorators via cached reflection metadata.
 *
 * @author NatswarChuan
 * @version 0.0.1
 * @since 2026-11-15
 */
@Slf4j
public final class SecurityContainerWiringBridge {

  private SecurityContainerWiringBridge() {
    throw new UnsupportedOperationException(CommonConstant.MSG_UTILITY_CLASS);
  }

  /**
   * Wires the stateless proxy across registration bean, embedded Tomcat container, and MockMvc.
   *
   * @param applicationContext host ApplicationContext
   * @param newFilterChainProxy stateless FilterChainProxy instance
   * @param customChain stateless SecurityFilterChain
   */
  public static void wireAllSecurityDelegates(
      final Object applicationContext,
      final Object newFilterChainProxy,
      final Object customChain) {
    PureJavaSecurityFilterBridge.wireSecurityRegistrationBeanDelegate(
        applicationContext, newFilterChainProxy);
    wireServletContainerSecurityFilterDelegate(
        applicationContext, newFilterChainProxy, customChain);
    wireMockMvcEmbeddedFilterChainProxy(applicationContext, newFilterChainProxy, customChain);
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
      final Method getServletCtx = ReflectionMetadataCacheUtil.resolveMethod(
          applicationContext.getClass(), CommonConstant.STR_GET_SERVLET_CONTEXT);
      if (Objects.isNull(getServletCtx)) {
        return;
      }
      final Object servletContext = getServletCtx.invoke(applicationContext);
      final Object catalinaAppContext = extractFieldValue(servletContext, CommonConstant.STR_CONTEXT);
      final Object standardContext = extractFieldValue(catalinaAppContext, CommonConstant.STR_CONTEXT);
      if (Objects.isNull(standardContext)) {
        return;
      }
      final Method findFilterConfig = ReflectionMetadataCacheUtil.resolveMethod(
          standardContext.getClass(), CommonConstant.STR_FIND_FILTER_CONFIG, String.class);
      if (Objects.isNull(findFilterConfig)) {
        return;
      }
      final Object filterConfig =
          findFilterConfig.invoke(standardContext, BridgeConstant.BEAN_SPRING_SECURITY_FILTER_CHAIN);
      final Object activeFilter = extractFieldValue(filterConfig, CommonConstant.STR_FILTER);
      if (Objects.nonNull(activeFilter)) {
        unwrapAndWireFilterDelegate(activeFilter, newFilterChainProxy, customChain);
        log.info(
            CommonConstant.STR_EMBEDDED_SERVLET_CONTAINER_SECURITY,
            activeFilter.getClass().getName());
      }
    } catch (final Exception ex) {
      log.debug(CommonConstant.STR_SERVLET_CONTAINER_FILTER_DELEGATE_WI, ex.getMessage(), ex);
    }
  }

  /**
   * Reflectively reads a field value from the given target hierarchy via metadata cache.
   *
   * @param source target object instance
   * @param fieldName field name to read
   * @return field value or {@code null}
   */
  public static Object extractFieldValue(final Object source, final String fieldName) {
    if (Objects.isNull(source)) {
      return null;
    }
    try {
      final Field field =
          ReflectionMetadataCacheUtil.resolveFieldByName(source.getClass(), fieldName);
      if (Objects.isNull(field)) {
        return null;
      }
      return field.get(source);
    } catch (final Exception ex) {
      return null;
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
      final Class<?> mockMvcClass =
          ReflectionMetadataCacheUtil.resolveClass(BridgeConstant.CLASS_MOCK_MVC);
      if (Objects.isNull(mockMvcClass)) {
        return;
      }
      final Object mockMvc = SpringRuntimeBridge.getBean(applicationContext, mockMvcClass);
      if (Objects.isNull(mockMvc)) {
        return;
      }
      final Field filtersField =
          ReflectionMetadataCacheUtil.resolveFieldByName(mockMvcClass, CommonConstant.STR_FILTERS);
      if (Objects.isNull(filtersField)) {
        return;
      }
      final Object[] filters = (Object[]) filtersField.get(mockMvc);
      if (Objects.isNull(filters)) {
        return;
      }
      for (final Object filter : filters) {
        unwrapAndWireFilterDelegate(filter, newFilterChainProxy, customChain);
      }
      prependTraceFilterToMockMvc(mockMvc, filtersField, filters);
    } catch (final Exception ex) {
      log.debug(CommonConstant.STR_MOCK_MVC_EMBEDDED_FILTER_CHAIN_PROXY, ex.getMessage(), ex);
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
      final Object mockMvc, final Field filtersField, final Object[] existingFilters) {
    try {
      final Class<?> decoratorClass =
          ReflectionMetadataCacheUtil.resolveClass(BridgeConstant.CLASS_MOCK_MVC_FILTER_DECORATOR);
      final Constructor<?> ctor = ReflectionMetadataCacheUtil.resolveConstructor(
          decoratorClass, Filter.class, String[].class);
      if (Objects.isNull(ctor)) {
        return;
      }
      final Filter traceProxy =
          (Filter) DynamicServletFilterBridge.createFilterProxy(new TraceIdFilter());
      final Object traceDecorator =
          ctor.newInstance(traceProxy, new String[] {BridgeConstant.URL_PATTERN_ALL});
      final Object newArray = Array.newInstance(
          existingFilters.getClass().getComponentType(),
          existingFilters.length + CommonConstant.ONE);
      Array.set(newArray, CommonConstant.ZERO, traceDecorator);
      for (int i = CommonConstant.ZERO; i < existingFilters.length; i++) {
        Array.set(newArray, i + CommonConstant.ONE, existingFilters[i]);
      }
      filtersField.set(mockMvc, newArray);
    } catch (final Exception ex) {
      log.debug(CommonConstant.STR_PREPENDING_TRACE_ID_FILTER_TO_MOCK_M, ex.getMessage(), ex);
    }
  }

  /**
   * Unwraps nested filter delegates and updates any discovered FilterChainProxy or
   * DelegatingFilterProxy.
   *
   * @param filter filter wrapper
   * @param newFilterChainProxy stateless FilterChainProxy instance
   * @param customChain stateless SecurityFilterChain
   */
  public static void unwrapAndWireFilterDelegate(
      final Object filter, final Object newFilterChainProxy, final Object customChain) {
    Object current = filter;
    for (int depth = CommonConstant.ZERO;
        depth < BridgeConstant.MAX_FILTER_UNWRAP_DEPTH;
        depth++) {
      if (Objects.isNull(current)) {
        return;
      }
      final Object unwrapped = unwrapAopProxyTarget(current);
      final String className = unwrapped.getClass().getName();
      if (className.contains(CommonConstant.STR_FILTER_CHAIN_PROXY)) {
        PureJavaSecurityFilterBridge.updateFilterChainProxyChains(unwrapped, customChain);
        return;
      }
      final Field delegateField = ReflectionMetadataCacheUtil.resolveFieldByName(
          unwrapped.getClass(), CommonConstant.STR_DELEGATE);
      if (Objects.isNull(delegateField)) {
        return;
      }
      current =
          advanceOrInjectFilterDelegate(
              BridgeWiringContextDto.builder()
                  .target(unwrapped)
                  .field(delegateField)
                  .name(className)
                  .secondary(newFilterChainProxy)
                  .build());
    }
  }

  /**
   * Injects newFilterChainProxy if the target is a DelegatingFilterProxy, or returns the next
   * nested delegate.
   *
   * @param ctx wiring descriptor carrying unwrapped filter, delegateField, className, and proxy
   * @return next delegate object or {@code null} if terminal
   */
  public static Object advanceOrInjectFilterDelegate(final BridgeWiringContextDto ctx) {
    try {
      if (ctx.getName().contains(CommonConstant.STR_DELEGATING_FILTER_PROXY)) {
        ctx.getField().set(ctx.getTarget(), ctx.getSecondary());
        return null;
      }
      return ctx.getField().get(ctx.getTarget());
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
      final Method getTargetSource = ReflectionMetadataCacheUtil.resolveMethod(
          candidate.getClass(), CommonConstant.STR_GET_TARGET_SOURCE);
      if (Objects.isNull(getTargetSource)) {
        return candidate;
      }
      final Object targetSource = getTargetSource.invoke(candidate);
      if (Objects.isNull(targetSource)) {
        return candidate;
      }
      final Method getTarget = ReflectionMetadataCacheUtil.resolveMethod(
          targetSource.getClass(), CommonConstant.STR_GET_TARGET);
      if (Objects.isNull(getTarget)) {
        return candidate;
      }
      final Object target = getTarget.invoke(targetSource);
      if (Objects.nonNull(target)) {
        return target;
      }
    } catch (final Exception ignored) {
      // Not an Advised proxy
    }
    return candidate;
  }
}

