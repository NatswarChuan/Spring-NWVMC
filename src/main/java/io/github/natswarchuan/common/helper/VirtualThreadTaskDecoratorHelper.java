package io.github.natswarchuan.common.helper;

import io.github.natswarchuan.core.annotation.AutoComponent;
import io.github.natswarchuan.core.bridge.SecurityRuntimeBridge;
import io.github.natswarchuan.module.security.context.TenantContextHolder;
import java.util.Map;
import java.util.Objects;
import java.util.function.UnaryOperator;
import org.slf4j.MDC;

/**
 * Universal Java 21 Virtual Thread task decorator propagating MDC trace IDs,
 * Spring Security authorization context, and SaaS Tenant Context across virtual threads.
 *
 * <p>Guarantees zero context loss and zero ThreadLocal memory leakage under high concurrency.
 *
 * @author NatswarChuan
 * @version 0.0.1
 * @since 2026-11-07
 */
@AutoComponent
public final class VirtualThreadTaskDecoratorHelper implements UnaryOperator<Runnable> {

  /**
   * Decorates target runnable with propagated MDC, SecurityContext, and Tenant context.
   *
   * @param runnable target task
   * @return decorated runnable
   */
  public Runnable decorate(final Runnable runnable) {
    Objects.requireNonNull(runnable);

    final Map<String, String> capturedMdc = MDC.getCopyOfContextMap();
    final Object capturedSecurityContext = SecurityRuntimeBridge.getContext();
    final String capturedTenantId = captureBoundTenantId();

    return () -> executeWithPropagatedContext(
        runnable,
        capturedMdc,
        capturedSecurityContext,
        capturedTenantId
    );
  }

  /**
   * Captures the currently bound tenant identifier when active, or returns {@code null} when
   * unbound so virtual threads never spuriously receive the default tenant fallback.
   *
   * @return active tenant identifier or {@code null}
   */
  public String captureBoundTenantId() {
    if (!TenantContextHolder.isTenantBound()) {
      return null;
    }
    return TenantContextHolder.getTenantId();
  }

  /**
   * {@inheritDoc}
   */
  @Override
  public Runnable apply(final Runnable runnable) {
    return decorate(runnable);
  }

  /**
   * Executes the target runnable with restored context and cleans up in a finally block.
   *
   * @param runnable target task
   * @param mdcContext captured MDC map
   * @param securityContext captured security context
   * @param tenantId captured tenant identifier
   */
  public void executeWithPropagatedContext(
      final Runnable runnable,
      final Map<String, String> mdcContext,
      final Object securityContext,
      final String tenantId) {
    applyContext(mdcContext, securityContext, tenantId);
    try {
      runnable.run();
    } finally {
      cleanupContext();
    }
  }

  /**
   * Restores context values to the executing virtual thread.
   *
   * @param mdcContext MDC map
   * @param securityContext security context
   * @param tenantId tenant identifier
   */
  public void applyContext(
      final Map<String, String> mdcContext,
      final Object securityContext,
      final String tenantId) {
    if (Objects.nonNull(mdcContext)) {
      MDC.setContextMap(mdcContext);
    } else {
      MDC.clear();
    }
    if (Objects.nonNull(securityContext)) {
      SecurityRuntimeBridge.setContext(securityContext);
    } else {
      SecurityRuntimeBridge.clearContext();
    }
    if (Objects.nonNull(tenantId)) {
      TenantContextHolder.setTenantId(tenantId);
    } else {
      TenantContextHolder.clear();
    }
  }

  /**
   * Purges thread-local state upon virtual thread task completion.
   */
  public void cleanupContext() {
    MDC.clear();
    SecurityRuntimeBridge.clearContext();
    TenantContextHolder.clear();
  }
}

