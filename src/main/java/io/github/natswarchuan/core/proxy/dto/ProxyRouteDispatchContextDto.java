package io.github.natswarchuan.core.proxy.dto;

import io.github.natswarchuan.core.helper.CustomEndpointInvokerHelper;
import io.github.natswarchuan.core.proxy.helper.ProxyInvocationDependenciesHelper;
import java.lang.reflect.Method;
import lombok.Builder;
import lombok.Getter;

/**
 * Parameter object carrying Escape Hatch and special route dispatch context for controller proxies.
 *
 * @author NatswarChuan
 * @version 0.1.5
 * @since 2026-12-27
 */
@Getter
@Builder
public class ProxyRouteDispatchContextDto {

  /** Dynamic proxy instance. */
  private final Object proxy;

  /** Target managed JPA entity class. */
  private final Class<?> entityClass;

  /** Invoked controller or default method descriptor. */
  private final Method method;

  /** Invocation argument array. */
  private final Object[] args;

  /** Bundled runtime dependencies helper. */
  private final ProxyInvocationDependenciesHelper deps;

  /** Optional custom endpoint invoker for fallback default dispatch. */
  private final CustomEndpointInvokerHelper customInvoker;
}
