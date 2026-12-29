package io.github.natswarchuan.filter;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.fasterxml.jackson.databind.ObjectMapper;
import io.github.natswarchuan.common.constant.StandardHttpStatus;
import io.github.natswarchuan.common.util.RateLimitBucketPolicyUtil;
import io.github.natswarchuan.common.util.StartupHardeningDiagnosticsUtil;
import io.github.natswarchuan.config.properties.ControllerToApiProperties;
import io.github.natswarchuan.core.bridge.RuntimeContext;
import io.github.natswarchuan.core.provider.RateLimiterProvider;
import io.github.natswarchuan.exception.InvalidConfigurationException;
import io.github.natswarchuan.exception.ServiceUnavailableBusinessException;
import io.github.natswarchuan.module.cluster.constant.ClusterConstant;
import io.github.natswarchuan.module.cluster.provider.RedisDistributedLockProvider;
import io.github.natswarchuan.module.cluster.provider.RedisRateLimiterProvider;
import io.github.natswarchuan.module.lock.dto.LockAcquireRequestDto;
import io.github.natswarchuan.module.storage.constant.StorageConstant;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * Unit tests verifying dedicated signed-download buckets, opt-in distributed HTTP 503 outage
 * handling, self-healing rate-limit Lua script, and JWT/local secret reuse rejection.
 *
 * @author NatswarChuan
 * @version 0.1.8
 * @since 2026-12-29
 */
public class SecurityExposureAndDistributedRateLimitTest {

  @Test
  @DisplayName("Distributed rate-limit outage maps to HTTP 503 and self-healing Lua checks pttl")
  public void testDistributedRateLimitOutageAndLua() {
    assertThat(ClusterConstant.LUA_RATE_LIMIT_INCR).contains("pttl").contains("ttl < 0");
    assertThat(RateLimitBucketPolicyUtil.isSignedDownloadPath("/api/v1/storage/signed-download/abc"))
        .isTrue();

    final RuntimeContext ctx = mock(RuntimeContext.class);
    final RateLimiterProvider provider = mock(RateLimiterProvider.class);
    when(ctx.getBean(RateLimiterProvider.class)).thenReturn(provider);
    when(provider.checkAndConsume("signed:ip:1.2.3.4", 20, 1))
        .thenThrow(new ServiceUnavailableBusinessException("REDIS", "down"));

    final ControllerToApiProperties props = new ControllerToApiProperties();
    props.getSecurity().getRateLimit().setDistributed(true);
    final RateLimitingFilter filter =
        new RateLimitingFilter(new ObjectMapper(), props).withRuntimeContext(ctx);
    assertThat(filter.evaluateQuotaStatus("signed:ip:1.2.3.4", 20, true))
        .isEqualTo(StandardHttpStatus.SERVICE_UNAVAILABLE.value());
    assertThatThrownBy(() -> new RedisRateLimiterProvider(null, "t:").checkAndConsume("k", 5, 1))
        .isInstanceOf(ServiceUnavailableBusinessException.class);
    assertThatThrownBy(
            () ->
                new RedisDistributedLockProvider(null, "t:")
                    .tryAcquireLockWithToken(
                        LockAcquireRequestDto.builder().lockKey("lk").leaseMs(1000L).build()))
        .isInstanceOf(ServiceUnavailableBusinessException.class);
  }

  @Test
  @DisplayName("StartupHardeningDiagnosticsUtil rejects reusing JWT_SECRET for local signed downloads")
  public void testSecretReuseFailFast() {
    final ControllerToApiProperties props = new ControllerToApiProperties();
    props.getSecurity().setJwtSecret("shared-secret-value-longer-than-thirty-two-bytes-123");
    props.getStorage().setEnabled(true);
    props.getStorage().setProvider(StorageConstant.PROVIDER_LOCAL);
    props.getStorage().getLocal().setSigningSecret(props.getSecurity().getJwtSecret());

    assertThatThrownBy(() -> StartupHardeningDiagnosticsUtil.validateAndWarn(props))
        .isInstanceOf(InvalidConfigurationException.class);
  }
}
