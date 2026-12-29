package io.github.natswarchuan.module.cluster.provider;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import io.github.natswarchuan.exception.ServiceUnavailableBusinessException;
import io.github.natswarchuan.module.cluster.constant.ClusterConstant;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * Unit tests verifying distinct {@code EVAL|}/{@code PROC|}/{@code HIT|} prefix parsing, strict
 * expected state resolution without stale-owner fallback, and fail-closed HTTP 503 outage handling.
 *
 * @author NatswarChuan
 * @version 0.1.8
 * @since 2026-12-29
 */
public class RedisIdempotencyStoreFencingHardeningTest {

  @Test
  @DisplayName("Null Redis template fails closed with 503 ServiceUnavailableBusinessException")
  public void testOutageThrowsServiceUnavailable() {
    final RedisIdempotencyStoreProvider provider =
        new RedisIdempotencyStoreProvider(null, "test:");
    assertThatThrownBy(() -> provider.evaluateIdempotency("k1", "body", 60L))
        .isInstanceOf(ServiceUnavailableBusinessException.class);
    assertThatThrownBy(() -> provider.claimInFlightKeyWithToken("k2", 60L))
        .isInstanceOf(ServiceUnavailableBusinessException.class);
  }

  @Test
  @DisplayName("Expected ownership state separates PROC tokens from EVAL hashes without fallback")
  public void testDistinctOwnershipPrefixes() {
    final RedisIdempotencyStoreProvider provider =
        new RedisIdempotencyStoreProvider(null, "test:");
    assertThat(provider.resolveExpectedState("tok-123", "hash-abc"))
        .isEqualTo(ClusterConstant.STATE_PROC_PREFIX + "tok-123");
    assertThat(provider.resolveExpectedState(null, "hash-abc"))
        .isEqualTo(ClusterConstant.STATE_EVAL_PREFIX + "hash-abc");
    assertThat(provider.resolveExpectedState("   ", "hash-abc"))
        .isEqualTo(ClusterConstant.STATE_EVAL_PREFIX + "hash-abc");
  }
}
