package io.github.natswarchuan.common.util;

import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.common.context.VirtualThreadContextScope;
import io.github.natswarchuan.common.dto.VirtualThreadContextSnapshotDto;
import io.github.natswarchuan.core.bridge.SecurityContextHolderBridge;
import io.github.natswarchuan.module.datasource.context.DataSourceContextHolder;
import io.github.natswarchuan.module.security.context.TenantContextHolder;
import java.util.Objects;
import org.slf4j.MDC;

/**
 * Pure stateless utility opening and restoring {@link VirtualThreadContextScope} instances safely
 * across Java 21 LTS Virtual Threads (migration-ready for future JDK {@code ScopedValue}).
 *
 * @author NatswarChuan
 * @version 0.1.7
 * @since 2026-12-29
 */
public final class VirtualThreadContextScopeUtil {

  private VirtualThreadContextScopeUtil() {
    throw new UnsupportedOperationException(CommonConstant.MSG_UTILITY_CLASS);
  }

  /** Opens a scope binding tenant, datasource, and trace ID (no SecurityContext override). */
  public static VirtualThreadContextScope openScope(
      final String tenantId, final String datasourceKey, final String traceId) {
    return openScope(
        VirtualThreadContextSnapshotDto.builder()
            .tenantId(tenantId)
            .datasourceKey(datasourceKey)
            .traceId(traceId)
            .build());
  }

  /** Opens a scope binding tenant, datasource, trace ID, and optional Spring SecurityContext. */
  public static VirtualThreadContextScope openScope(
      final VirtualThreadContextSnapshotDto snapshot) {
    final boolean hadTenant = TenantContextHolder.isTenantBound();
    String prevTenant = null;
    if (hadTenant) {
      prevTenant = TenantContextHolder.getTenantId();
    }
    final String prevDatasource = DataSourceContextHolder.peekDataSourceKey();
    final VirtualThreadContextScope scope =
        new VirtualThreadContextScope(prevTenant, hadTenant, prevDatasource);
    if (Objects.isNull(snapshot)) {
      return scope;
    }
    applyTenant(snapshot.getTenantId());
    applyDatasource(snapshot.getDatasourceKey());
    applyTraceId(snapshot.getTraceId());
    applySecurityContext(snapshot.getSecurityContext());
    return scope;
  }

  /** Applies tenant context when non-null. */
  public static void applyTenant(final String tenantId) {
    if (Objects.nonNull(tenantId)) {
      TenantContextHolder.setTenantId(tenantId);
    }
  }

  /** Applies datasource routing key when non-null. */
  public static void applyDatasource(final String datasourceKey) {
    if (Objects.nonNull(datasourceKey)) {
      DataSourceContextHolder.setDataSourceKey(datasourceKey);
    }
  }

  /** Applies MDC trace ID when non-null. */
  public static void applyTraceId(final String traceId) {
    if (Objects.nonNull(traceId)) {
      MDC.put(CommonConstant.KEY_TRACE_ID, traceId);
    }
  }

  /** Applies Spring SecurityContext reflectively when non-null. */
  public static void applySecurityContext(final Object securityContext) {
    if (Objects.nonNull(securityContext)) {
      SecurityContextHolderBridge.setContext(securityContext);
    }
  }

  /** Restores or clears {@link TenantContextHolder}. */
  public static void restoreTenant(final boolean hadPrevious, final String previousTenant) {
    if (hadPrevious) {
      TenantContextHolder.setTenantId(previousTenant);
      return;
    }
    TenantContextHolder.clear();
  }

  /** Restores or clears {@link DataSourceContextHolder}. */
  public static void restoreDatasource(
      final boolean hadPrevious, final String previousDatasource) {
    if (hadPrevious) {
      DataSourceContextHolder.setDataSourceKey(previousDatasource);
      return;
    }
    DataSourceContextHolder.clear();
  }

  /** Restores or removes MDC {@code traceId}. */
  public static void restoreTraceId(final String previousTraceId) {
    if (Objects.nonNull(previousTraceId)) {
      MDC.put(CommonConstant.KEY_TRACE_ID, previousTraceId);
      return;
    }
    MDC.remove(CommonConstant.KEY_TRACE_ID);
  }

  /** Restores or clears Spring {@code SecurityContextHolder}. */
  public static void restoreSecurityContext(
      final boolean hadPrevious, final Object previousSecurityContext) {
    if (hadPrevious) {
      SecurityContextHolderBridge.setContext(previousSecurityContext);
      return;
    }
    SecurityContextHolderBridge.clearContext();
  }
}
