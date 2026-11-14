package io.github.natswarchuan.core.bridge;

import io.github.natswarchuan.common.context.DynamicFilterChain;
import io.github.natswarchuan.common.context.DynamicHttpRequest;
import io.github.natswarchuan.common.context.DynamicHttpResponse;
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
    this.nativeChain = Objects.requireNonNull(nativeChain, "Native filter chain cannot be null");
  }

  @Override
  public void doFilter(final DynamicHttpRequest request, final DynamicHttpResponse response) throws Exception {
    Objects.requireNonNull(request, "Request cannot be null");
    Objects.requireNonNull(response, "Response cannot be null");
    final Object rawReq = request.getNativeRequest();
    final Object rawResp = response.getNativeResponse();

    final String ifaceName = SpringRuntimeBridge.isJakartaServlet()
        ? "jakarta.servlet.FilterChain"
        : "javax.servlet.FilterChain";
    try {
      final Class<?> ifaceClass = Class.forName(ifaceName);
      for (final Method method : ifaceClass.getMethods()) {
        if (Objects.equals(method.getName(), "doFilter")) {
          if (method.getParameterCount() == 2) {
            method.invoke(this.nativeChain, rawReq, rawResp);
            return;
          }
        }
      }
    } catch (final Exception ex) {
      log.debug("Interface invocation failed on {}: {}", ifaceName, ex.getMessage());
    }

    for (final Class<?> iface : this.nativeChain.getClass().getInterfaces()) {
      if (iface.getName().endsWith("FilterChain")) {
        try {
          for (final Method method : iface.getMethods()) {
            if (Objects.equals(method.getName(), "doFilter")) {
              if (method.getParameterCount() == 2) {
                method.invoke(this.nativeChain, rawReq, rawResp);
                return;
              }
            }
          }
        } catch (final Exception ignored) {
          // Continue to next attempt
        }
      }
    }

    final Method[] methods = this.nativeChain.getClass().getMethods();
    for (final Method method : methods) {
      if (Objects.equals(method.getName(), "doFilter")) {
        if (method.getParameterCount() == 2) {
          try {
            method.setAccessible(true);
          } catch (final Exception ignored) {
            // JVM security manager restriction
          }
          method.invoke(this.nativeChain, rawReq, rawResp);
          return;
        }
      }
    }
    log.warn("Could not find doFilter(req, resp) on native chain: {}", this.nativeChain.getClass().getName());
  }
}
