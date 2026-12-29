package io.github.natswarchuan.core.customsql.util;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import io.github.natswarchuan.core.annotation.MultiTenant;
import io.github.natswarchuan.exception.AccessDeniedBusinessException;
import io.github.natswarchuan.module.security.context.TenantContextHolder;
import java.util.Map;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * Unit tests verifying strict fail-closed tenant matching on modifying {@code @CustomQuery} guards.
 *
 * @author NatswarChuan
 * @version 0.1.8
 * @since 2026-12-29
 */
public class CustomSqlTenantGuardStrictMatchTest {

  @AfterEach
  public void tearDown() {
    TenantContextHolder.clear();
  }

  @Test
  @DisplayName("Null map, unbound tenant, and mismatched tenant fail closed with 403")
  public void testRejectsNullUnboundAndMismatchedTenant() {
    final String sql = "UPDATE orders SET status = 'CLOSED' WHERE tenant_id = :tenantId";
    assertThatThrownBy(
            () ->
                CustomSqlSecurityAndCacheUtil.assertModifyingTenantGuard(
                    SampleTenantEntityMarker.class, sql, null))
        .isInstanceOf(AccessDeniedBusinessException.class);
    assertThatThrownBy(
            () ->
                CustomSqlSecurityAndCacheUtil.assertModifyingTenantGuard(
                    SampleTenantEntityMarker.class, sql, Map.of("tenantId", "tenant-a")))
        .isInstanceOf(AccessDeniedBusinessException.class);
    TenantContextHolder.setTenantId("tenant-a");
    assertThatThrownBy(
            () ->
                CustomSqlSecurityAndCacheUtil.assertModifyingTenantGuard(
                    SampleTenantEntityMarker.class, sql, Map.of("tenantId", "tenant-b")))
        .isInstanceOf(AccessDeniedBusinessException.class);
    assertThatCode(
            () ->
                CustomSqlSecurityAndCacheUtil.assertModifyingTenantGuard(
                    SampleTenantEntityMarker.class, sql, Map.of("tenantId", "tenant-a")))
        .doesNotThrowAnyException();
  }
}
