package io.github.natswarchuan.common.helper;

import io.github.natswarchuan.common.dto.RuntimeDispatchContextDto;
import io.github.natswarchuan.common.util.LocaleContextUtil;
import io.github.natswarchuan.core.annotation.AutoComponent;
import io.github.natswarchuan.core.bridge.SecurityRuntimeBridge;
import io.github.natswarchuan.module.datasource.context.DataSourceContextHolder;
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
    final String capturedDataSource = DataSourceContextHolder.peekDataSourceKey();
    final java.util.Locale capturedLocale = LocaleContextUtil.getLocale();

    return () ->
        executeWithPropagatedContext(
            RuntimeDispatchContextDto.builder()
                .runnable(runnable)
                .mdcContext(capturedMdc)
                .securityContext(capturedSecurityContext)
                .tenantId(capturedTenantId)
                .dataSourceKey(capturedDataSource)
                .locale(capturedLocale)
                .build());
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

  /** Executes runnable with restored MDC, Security, Tenant, and DataSource routing contexts. */
  public void executeWithPropagatedContext(final RuntimeDispatchContextDto ctx) {
    applyContext(ctx.getMdcContext(), ctx.getSecurityContext(), ctx.getTenantId());
    applyDataSourceContext(ctx.getDataSourceKey());
    if (Objects.nonNull(ctx.getLocale())) {
      LocaleContextUtil.setLocale(ctx.getLocale());
    }
    try {
      ctx.getRunnable().run();
    } finally {
      cleanupContext();
    }
  }

  /** Restores or clears the routed datasource key on the executing virtual thread. */
  public void applyDataSourceContext(final String dataSourceKey) {
    if (Objects.nonNull(dataSourceKey)) {
      DataSourceContextHolder.setDataSourceKey(dataSourceKey);
    } else {
      DataSourceContextHolder.clear();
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
    DataSourceContextHolder.clear();
    LocaleContextUtil.clearLocale();
  }
}

