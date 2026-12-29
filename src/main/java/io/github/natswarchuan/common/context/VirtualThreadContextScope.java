package io.github.natswarchuan.common.context;

import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.common.util.VirtualThreadContextScopeUtil;
import io.github.natswarchuan.core.bridge.SecurityContextHolderBridge;
import java.util.Objects;
import org.slf4j.MDC;

/**
 * {@link AutoCloseable} execution scope capturing and restoring tenant, datasource routing, MDC
 * {@code traceId}, and Spring {@code SecurityContext} cleanly across Java 21 Virtual Threads
 * without requiring preview {@code ScopedValue} flags.
 *
 * @author NatswarChuan
 * @version 0.1.7
 * @since 2026-12-29
 */
public final class VirtualThreadContextScope implements AutoCloseable {

  private final String previousTenant;
  private final boolean hadPreviousTenant;
  private final String previousDatasource;
  private final boolean hadPreviousDatasource;
  private final String previousTraceId;
  private final Object previousSecurityContext;
  private final boolean hadPreviousSecurityContext;
  private boolean closed;

  /** Constructs a snapshot scope holding prior thread-bound context values. */
  public VirtualThreadContextScope(
      final String previousTenant,
      final boolean hadPreviousTenant,
      final String previousDatasource) {
    this.previousTenant = previousTenant;
    this.hadPreviousTenant = hadPreviousTenant;
    this.previousDatasource = previousDatasource;
    this.hadPreviousDatasource = Objects.nonNull(previousDatasource);
    this.previousTraceId = MDC.get(CommonConstant.KEY_TRACE_ID);
    this.previousSecurityContext = SecurityContextHolderBridge.getContext();
    this.hadPreviousSecurityContext = Objects.nonNull(this.previousSecurityContext);
    this.closed = false;
  }

  /** Restores tenant, datasource, MDC trace, and SecurityContext captured on scope open. */
  @Override
  public void close() {
    if (this.closed) {
      return;
    }
    this.closed = true;
    VirtualThreadContextScopeUtil.restoreTenant(this.hadPreviousTenant, this.previousTenant);
    VirtualThreadContextScopeUtil.restoreDatasource(
        this.hadPreviousDatasource, this.previousDatasource);
    VirtualThreadContextScopeUtil.restoreTraceId(this.previousTraceId);
    VirtualThreadContextScopeUtil.restoreSecurityContext(
        this.hadPreviousSecurityContext, this.previousSecurityContext);
  }
}
