package io.github.natswarchuan.core.proxy.dto;

import java.lang.reflect.Method;
import lombok.Builder;
import lombok.Getter;

/**
 * Immutable parameter object encapsulating dynamic proxy invocation context passed across {@link
 * io.github.natswarchuan.core.proxy.handler.ControllerProxyInvocationHandler}.
 *
 * @author NatswarChuan
 * @version 0.1.2
 * @since 2026-12-08
 */
@Getter
@Builder
public final class ProxyProtectedInvocationDto {

  /** Active dynamic proxy instance (nullable for direct invocation tests). */
  private final Object proxy;

  /** Reflected controller method descriptor being dispatched. */
  private final Method method;

  /** Simple method name matching {@link #method}. */
  private final String methodName;

  /** Runtime argument values supplied to the controller invocation. */
  private final Object[] args;
}
