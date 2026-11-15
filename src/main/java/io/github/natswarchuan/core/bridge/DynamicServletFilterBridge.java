package io.github.natswarchuan.core.bridge;



import io.github.natswarchuan.core.bridge.handler.HttpFilterHandler;
import io.github.natswarchuan.core.bridge.handler.FilterProxyInvocationHandler;
import io.github.natswarchuan.common.constant.BridgeConstant;
import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.common.util.ReflectionMetadataCacheUtil;
import io.github.natswarchuan.common.context.DynamicFilterChain;
import io.github.natswarchuan.common.context.DynamicHttpRequest;
import io.github.natswarchuan.common.context.DynamicHttpResponse;
import java.lang.reflect.InvocationHandler;
import java.lang.reflect.Proxy;
import java.util.Objects;
import lombok.extern.slf4j.Slf4j;

/**
 * Universal dynamic servlet filter proxy bridge.
 *
 * <p>Creates runtime {@link Proxy} instances implementing either {@code jakarta.servlet.Filter}
 * (Spring Boot 3) or {@code javax.servlet.Filter} (Spring Boot 2) without compile-time imports.
 *
 * @author NatswarChuan
 * @version 0.0.1
 * @since 2026-11-07
 */
@Slf4j
public final class DynamicServletFilterBridge {

  private DynamicServletFilterBridge() {
    throw new UnsupportedOperationException(CommonConstant.MSG_UTILITY_CLASS);
  }

  /**
   * Creates a dynamic servlet Filter proxy delegating to a pure Java {@link HttpFilterHandler}.
   *
   * @param handler pure Java filter handler
   * @return native Filter proxy instance
   */
  public static Object createFilterProxy(final HttpFilterHandler handler) {
    Objects.requireNonNull(handler, CommonConstant.STR_FILTER_HANDLER_CANNOT_BE_NULL);
    final Class<?> filterInterface = resolveFilterInterface();
    if (Objects.isNull(filterInterface)) {
      log.warn(CommonConstant.STR_NO_SERVLET_FILTER_INTERFACE_JAKARTA);
      return null;
    }

    final InvocationHandler invocationHandler = new FilterProxyInvocationHandler(handler);
    return Proxy.newProxyInstance(
        filterInterface.getClassLoader(),
        new Class<?>[]{filterInterface},
        invocationHandler
    );
  }

  /**
   * Resolves the available servlet Filter interface on the classpath.
   *
   * @return Filter class descriptor or null
   */
  public static Class<?> resolveFilterInterface() {
    final ClassLoader loader = DynamicServletFilterBridge.class.getClassLoader();
    final Class<?> jakartaFilter = ReflectionMetadataCacheUtil.resolveClassNoInit(
        BridgeConstant.CLASS_JAKARTA_FILTER, loader);
    if (Objects.nonNull(jakartaFilter)) {
      return jakartaFilter;
    }
    log.debug(CommonConstant.STR_JAKARTA_SERVLET_FILTER_NOT_PRESENT_C);
    final Class<?> javaxFilter = ReflectionMetadataCacheUtil.resolveClassNoInit(
        BridgeConstant.CLASS_JAVAX_FILTER, loader);
    if (Objects.nonNull(javaxFilter)) {
      return javaxFilter;
    }
    log.debug(CommonConstant.STR_JAVAX_SERVLET_FILTER_NOT_PRESENT);
    return null;
  }

  /**
   * Wraps raw native servlet request into {@link DynamicHttpRequest}.
   *
   * @param nativeRequest raw servlet request
   * @return wrapped DynamicHttpRequest
   */
  public static DynamicHttpRequest wrapRequest(final Object nativeRequest) {
    return new ReflectiveServletHttpRequest(nativeRequest);
  }

  /**
   * Wraps raw native servlet response into {@link DynamicHttpResponse}.
   *
   * @param nativeResponse raw servlet response
   * @return wrapped DynamicHttpResponse
   */
  public static DynamicHttpResponse wrapResponse(final Object nativeResponse) {
    return new ReflectiveServletHttpResponse(nativeResponse);
  }

  /**
   * Wraps raw native filter chain into {@link DynamicFilterChain}.
   *
   * @param nativeChain raw filter chain
   * @return wrapped DynamicFilterChain
   */
  public static DynamicFilterChain wrapChain(final Object nativeChain) {
    return new ReflectiveServletFilterChain(nativeChain);
  }
}
