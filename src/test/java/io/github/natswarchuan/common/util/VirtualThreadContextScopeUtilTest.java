package io.github.natswarchuan.common.util;

import static org.assertj.core.api.Assertions.assertThat;

import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.common.context.VirtualThreadContextScope;
import io.github.natswarchuan.common.dto.VirtualThreadContextSnapshotDto;
import io.github.natswarchuan.core.bridge.SecurityContextHolderBridge;
import io.github.natswarchuan.module.datasource.context.DataSourceContextHolder;
import io.github.natswarchuan.module.security.context.TenantContextHolder;
import java.util.List;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.slf4j.MDC;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;

/**
 * Unit tests verifying {@link VirtualThreadContextScopeUtil} restores tenant, datasource, MDC,
 * and Spring {@code SecurityContext} across virtual-thread async boundaries.
 *
 * @author NatswarChuan
 * @version 0.1.7
 * @since 2026-12-29
 */
public class VirtualThreadContextScopeUtilTest {

  @AfterEach
  public void cleanUp() {
    TenantContextHolder.clear();
    DataSourceContextHolder.clear();
    MDC.clear();
    SecurityContextHolderBridge.clearContext();
  }

  @Test
  @DisplayName("openScope applies and cleanly restores tenant, datasource, MDC, and SecurityContext")
  public void testOpenAndRestoreAllContexts() {
    TenantContextHolder.setTenantId("outer-tenant");
    DataSourceContextHolder.setDataSourceKey("PRIMARY");
    MDC.put(CommonConstant.KEY_TRACE_ID, "outer-trace");
    SecurityContextHolderBridge.setAuthentication("alice", null, List.of("ROLE_ADMIN"));
    final SecurityContext outerSecurity = SecurityContextHolder.getContext();

    SecurityContextHolder.clearContext();
    SecurityContextHolderBridge.setAuthentication("stream-user", null, List.of("ROLE_USER"));
    final SecurityContext innerSecurity = SecurityContextHolder.getContext();
    SecurityContextHolder.setContext(outerSecurity);

    final VirtualThreadContextSnapshotDto snapshot =
        VirtualThreadContextSnapshotDto.builder()
            .tenantId("inner-tenant")
            .datasourceKey("REPLICA")
            .traceId("inner-trace")
            .securityContext(innerSecurity)
            .build();

    try (VirtualThreadContextScope scope = VirtualThreadContextScopeUtil.openScope(snapshot)) {
      assertThat(TenantContextHolder.getTenantId()).isEqualTo("inner-tenant");
      assertThat(DataSourceContextHolder.peekDataSourceKey()).isEqualTo("REPLICA");
      assertThat(MDC.get(CommonConstant.KEY_TRACE_ID)).isEqualTo("inner-trace");
      assertThat(SecurityContextHolder.getContext().getAuthentication().getName())
          .isEqualTo("stream-user");
      scope.close();
      scope.close();
    }

    assertThat(TenantContextHolder.getTenantId()).isEqualTo("outer-tenant");
    assertThat(DataSourceContextHolder.peekDataSourceKey()).isEqualTo("PRIMARY");
    assertThat(MDC.get(CommonConstant.KEY_TRACE_ID)).isEqualTo("outer-trace");
    assertThat(SecurityContextHolder.getContext().getAuthentication().getName())
        .isEqualTo("alice");
  }

  @Test
  @DisplayName("openScope clears unbound contexts instead of leaking defaults after close")
  public void testClearsUnboundContextsOnClose() {
    try (VirtualThreadContextScope ignored =
        VirtualThreadContextScopeUtil.openScope("t-1", "REPLICA", "trace-1")) {
      assertThat(TenantContextHolder.isTenantBound()).isTrue();
      assertThat(DataSourceContextHolder.peekDataSourceKey()).isEqualTo("REPLICA");
      assertThat(MDC.get(CommonConstant.KEY_TRACE_ID)).isEqualTo("trace-1");
    }
    assertThat(TenantContextHolder.isTenantBound()).isFalse();
    assertThat(DataSourceContextHolder.peekDataSourceKey()).isNull();
    assertThat(MDC.get(CommonConstant.KEY_TRACE_ID)).isNull();
    assertThat(SecurityContextHolder.getContext().getAuthentication()).isNull();
  }
}
