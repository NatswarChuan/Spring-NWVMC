package io.github.natswarchuan.core.bridge;


import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.common.context.DynamicFilterChain;
import io.github.natswarchuan.common.context.DynamicHttpRequest;
import io.github.natswarchuan.common.context.DynamicHttpResponse;
import io.github.natswarchuan.common.util.ReflectionMetadataCacheUtil;
import java.lang.reflect.Method;
import java.util.Objects;
import lombok.extern.slf4j.Slf4j;

/**
 * Pure Java reflective wrapper around native servlet filter chain (jakarta or javax).
 *
 * @author NatswarChuan
 * @version 0.0.1
 * @since 2026-11-07
 */
@Slf4j
public class ReflectiveServletFilterChain implements DynamicFilterChain {

  private final Object nativeChain;

  /**
   * Initializes wrapper around raw servlet FilterChain.
   *
   * @param nativeChain jakarta or javax FilterChain
   */
  public ReflectiveServletFilterChain(final Object nativeChain) {
    this.nativeChain =
        Objects.requireNonNull(nativeChain, CommonConstant.STR_NATIVE_FILTER_CHAIN_CANNOT_BE_NULL);
  }

  @Override
  public void doFilter(final DynamicHttpRequest request, final DynamicHttpResponse response)
      throws Exception {
    Objects.requireNonNull(request, CommonConstant.STR_REQUEST_CANNOT_BE_NULL);
    Objects.requireNonNull(response, CommonConstant.STR_RESPONSE_CANNOT_BE_NULL);
    final Object rawReq = request.getNativeRequest();
    final Object rawResp = response.getNativeResponse();

    final Method cachedDoFilter = resolveCachedDoFilterMethod();
    if (Objects.nonNull(cachedDoFilter)) {
      cachedDoFilter.invoke(this.nativeChain, rawReq, rawResp);
      return;
    }

    final Method fallbackMethod = findFallbackDoFilterMethod();
    if (Objects.nonNull(fallbackMethod)) {
      fallbackMethod.invoke(this.nativeChain, rawReq, rawResp);
      return;
    }
    log.warn(
        CommonConstant.STR_COULD_NOT_FIND_DO_FILTER_REQ_RESP_ON,
        this.nativeChain.getClass().getName());
  }

  /**
   * Resolves the standard {@code FilterChain.doFilter(ServletRequest, ServletResponse)} method via
   * cached reflection metadata.
   *
   * @return resolved {@link Method} or {@code null} if unavailable
   */
  public Method resolveCachedDoFilterMethod() {
    String ifaceName = CommonConstant.STR_JAVAX_SERVLET_FILTER_CHAIN;
    if (SpringRuntimeBridge.isJakartaServlet()) {
      ifaceName = CommonConstant.STR_JAKARTA_SERVLET_FILTER_CHAIN;
    }
    final Class<?> ifaceClass = ReflectionMetadataCacheUtil.resolveClass(ifaceName);
    if (Objects.isNull(ifaceClass)) {
      return null;
    }
    final Method ifaceMethod = findTwoArgDoFilterInMethods(ifaceClass.getMethods());
    if (Objects.nonNull(ifaceMethod)) {
      return ifaceMethod;
    }
    log.debug(CommonConstant.STR_INTERFACE_INVOCATION_FAILED_ON, ifaceName, CommonConstant.STR_DO_FILTER);
    return null;
  }

  /**
   * Searches implemented interfaces and public methods of the native filter chain for a matching
   * two-argument {@code doFilter} method.
   *
   * @return accessible fallback {@link Method} or {@code null}
   */
  public Method findFallbackDoFilterMethod() {
    for (final Class<?> iface : this.nativeChain.getClass().getInterfaces()) {
      final Method ifaceMethod = findTwoArgDoFilterOnFilterChainInterface(iface);
      if (Objects.nonNull(ifaceMethod)) {
        return ifaceMethod;
      }
    }
    final Method concreteMethod = findTwoArgDoFilterInMethods(this.nativeChain.getClass().getMethods());
    if (Objects.isNull(concreteMethod)) {
      return null;
    }
    try {
      concreteMethod.setAccessible(true);
    } catch (final Exception ignored) {
      // JVM security manager restriction
    }
    return concreteMethod;
  }

  /**
   * Checks a candidate interface whose name ends with {@code FilterChain} for a two-argument {@code
   * doFilter} method.
   *
   * @param iface candidate interface class
   * @return matching {@link Method} or {@code null}
   */
  public Method findTwoArgDoFilterOnFilterChainInterface(final Class<?> iface) {
    if (!iface.getName().endsWith(CommonConstant.STR_FILTER_CHAIN)) {
      return null;
    }
    return findTwoArgDoFilterInMethods(iface.getMethods());
  }

  /**
   * Scans an array of methods for a two-parameter {@code doFilter} method.
   *
   * @param methods candidate methods
   * @return matching {@link Method} or {@code null}
   */
  public Method findTwoArgDoFilterInMethods(final Method[] methods) {
    for (final Method method : methods) {
      if (!Objects.equals(method.getName(), CommonConstant.STR_DO_FILTER)) {
        continue;
      }
      if (method.getParameterCount() == CommonConstant.TWO) {
        return method;
      }
    }
    return null;
  }
}
