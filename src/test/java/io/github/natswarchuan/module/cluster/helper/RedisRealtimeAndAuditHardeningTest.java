package io.github.natswarchuan.module.cluster.helper;

import static org.assertj.core.api.Assertions.assertThat;

import io.github.natswarchuan.module.cluster.constant.ClusterConstant;
import io.github.natswarchuan.module.cluster.provider.RedisAuditTrailStoreProvider;
import io.github.natswarchuan.module.event.BaseEntityEvent;
import io.github.natswarchuan.module.security.context.TenantContextHolder;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * Unit tests verifying redacted outbound-only realtime Pub/Sub envelopes and tenant-scoped atomic
 * Lua audit trail keys.
 *
 * @author NatswarChuan
 * @version 0.1.8
 * @since 2026-12-29
 */
public class RedisRealtimeAndAuditHardeningTest {

  @AfterEach
  public void tearDown() {
    TenantContextHolder.clear();
  }

  @Test
  @DisplayName("Redacted realtime envelope excludes raw entity fields and audit key scopes tenant")
  public void testRedactedEnvelopeAndTenantAuditKey() {
    final RedisRealtimePubSubBroadcasterHelper broadcaster =
        new RedisRealtimePubSubBroadcasterHelper(null, "custom:");
    final BaseEntityEvent<String> event =
        new BaseEntityEvent<>("TOP_SECRET_SSN", String.class, "UPDATED", "trace-1", 12345L);
    final Map<String, String> envelope = broadcaster.buildRedactedEnvelope(event);
    assertThat(envelope)
        .containsEntry(ClusterConstant.ENVELOPE_EVENT_TYPE, "UPDATED")
        .containsEntry(ClusterConstant.ENVELOPE_ENTITY_TYPE, "String")
        .containsEntry(ClusterConstant.ENVELOPE_TRACE_ID, "trace-1")
        .doesNotContainValue("TOP_SECRET_SSN");
    assertThat(broadcaster.getChannelName()).isEqualTo("custom:realtime");

    TenantContextHolder.setTenantId("acme");
    final RedisAuditTrailStoreProvider audit =
        new RedisAuditTrailStoreProvider(null, "pfx:", 50);
    final UUID id = UUID.fromString("01931f6e-6600-7000-8000-000000000001");
    assertThat(audit.buildAuditKey("Order", id)).isEqualTo("pfx:audit:acme:Order:" + id);
    assertThat(ClusterConstant.LUA_AUDIT_RPUSH_TRIM_EXPIRE).contains("rpush").contains("ltrim");
  }
}
