package io.github.natswarchuan.module.cluster.util;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import io.github.natswarchuan.common.dto.EntityAuditRecordDto;
import io.github.natswarchuan.config.properties.ControllerToApiProperties;
import io.github.natswarchuan.exception.RateLimitExceededException;
import io.github.natswarchuan.module.cluster.constant.ClusterConstant;
import io.github.natswarchuan.module.cluster.helper.RedisRealtimePubSubBroadcasterHelper;
import io.github.natswarchuan.module.cluster.provider.RedisAuditTrailStoreProvider;
import io.github.natswarchuan.module.cluster.provider.RedisDistributedLockProvider;
import io.github.natswarchuan.module.cluster.provider.RedisIdempotencyStoreProvider;
import io.github.natswarchuan.module.cluster.provider.RedisRateLimiterProvider;
import io.github.natswarchuan.module.event.EntityCreatedEvent;
import io.github.natswarchuan.module.idempotent.constant.IdempotentConstant;
import io.github.natswarchuan.module.idempotent.dto.IdempotentRecordDto;
import io.github.natswarchuan.module.lock.dto.LockAcquireRequestDto;
import io.github.natswarchuan.module.lock.provider.DistributedLockProvider;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.support.DefaultListableBeanFactory;
import org.springframework.beans.factory.support.GenericBeanDefinition;

/**
 * Unit tests verifying all 5 built-in pure-Java Redis multi-pod cluster SPIs plus {@link
 * ClusterRedisBootstrapUtil} host-override precedence.
 *
 * @author NatswarChuan
 * @version 0.1.7
 * @since 2026-12-29
 */
public class RedisClusterSpiPackTest {

  @Test
  @DisplayName("All 5 Redis cluster SPIs honor fenced tokens, HIT status, quotas, audit, and pubsub")
  public void testAllFiveRedisClusterSpis() {
    final FakeStringRedisTemplateStub redis = new FakeStringRedisTemplateStub();

    // 1. Idempotency
    final RedisIdempotencyStoreProvider idem = new RedisIdempotencyStoreProvider(redis, "t:");
    final String token = idem.claimInFlightKeyWithToken("k1", 60L);
    assertThat(token).isNotBlank();
    assertThat(idem.claimInFlightKeyWithToken("k1", 60L)).isNull();
    idem.removeInFlightKeyOnFailureWithToken("k1", "wrong-token");
    assertThat(idem.claimInFlightKeyWithToken("k1", 60L)).isNull();
    idem.markInFlightKeyCompletedWithToken("k1", 60L, token);
    final IdempotentRecordDto hit = idem.evaluateIdempotency("k1", "{}", 60L);
    assertThat(hit.getStatus()).isEqualTo(IdempotentConstant.STATUS_HIT);

    // 2. Distributed Lock
    final RedisDistributedLockProvider lock = new RedisDistributedLockProvider(redis, "t:");
    final LockAcquireRequestDto req =
        LockAcquireRequestDto.builder().lockKey("l1").ownerToken("tok-1").leaseMs(5000L).build();
    assertThat(lock.tryAcquireLockWithToken(req)).isTrue();
    assertThat(lock.isLocked("l1")).isTrue();
    lock.releaseLockWithToken("l1", "wrong");
    assertThat(lock.isLocked("l1")).isTrue();
    lock.releaseLockWithToken("l1", "tok-1");
    assertThat(lock.isLocked("l1")).isFalse();

    // 3. Rate Limiter
    final RedisRateLimiterProvider rl = new RedisRateLimiterProvider(redis, "t:");
    assertThat(rl.checkAndConsume("ip:1", 2, 60)).isEqualTo(1);
    assertThat(rl.checkAndConsume("ip:1", 2, 60)).isEqualTo(0);
    assertThatThrownBy(() -> rl.checkAndConsume("ip:1", 2, 60))
        .isInstanceOf(RateLimitExceededException.class);
    rl.resetKey("ip:1");
    assertThat(rl.checkAndConsume("ip:1", 2, 60)).isEqualTo(1);

    // 4. Audit Trail
    final RedisAuditTrailStoreProvider audit = new RedisAuditTrailStoreProvider(redis, "t:", 2);
    final UUID id = UUID.randomUUID();
    audit.recordAudit(
        EntityAuditRecordDto.builder().entityType("Order").entityId(id.toString()).action("C").build());
    audit.recordAudit(
        EntityAuditRecordDto.builder().entityType("Order").entityId(id.toString()).action("U1").build());
    audit.recordAudit(
        EntityAuditRecordDto.builder().entityType("Order").entityId(id.toString()).action("U2").build());
    final List<EntityAuditRecordDto> records = audit.findAuditRecords("Order", id);
    assertThat(records).hasSize(2).extracting(EntityAuditRecordDto::getAction).containsExactly("U1", "U2");

    // 5. Realtime Pub/Sub
    final RedisRealtimePubSubBroadcasterHelper realtime =
        new RedisRealtimePubSubBroadcasterHelper(redis, "t:pubsub:");
    realtime.onEntityEvent(new EntityCreatedEvent<>("evt", String.class, "tr-1"));
    assertThat(redis.getPublished()).containsKey("t:pubsub:realtime");
  }

  @Test
  @DisplayName("ClusterRedisBootstrapUtil skips when disabled and defers to host custom SPI bean")
  public void testBootstrapConditionalAndHostOverride() {
    final ControllerToApiProperties disabled = new ControllerToApiProperties();
    final DefaultListableBeanFactory bf1 = new DefaultListableBeanFactory();
    ClusterRedisBootstrapUtil.registerIfEnabled(bf1, disabled);
    assertThat(bf1.containsBeanDefinition(ClusterConstant.BEAN_REDIS_LOCK)).isFalse();

    final ControllerToApiProperties enabled = new ControllerToApiProperties();
    enabled.getCluster().setRedisEnabled(true);
    final DefaultListableBeanFactory bf2 = new DefaultListableBeanFactory();
    final GenericBeanDefinition customLock = new GenericBeanDefinition();
    customLock.setBeanClass(io.github.natswarchuan.core.bridge.CustomSpiLockProviderStub.class);
    bf2.registerBeanDefinition("customLock", customLock);
    ClusterRedisBootstrapUtil.registerIfEnabled(bf2, enabled);
    assertThat(bf2.getBeanNamesForType(DistributedLockProvider.class))
        .containsExactly("customLock");
    assertThat(bf2.containsBeanDefinition(ClusterConstant.BEAN_REDIS_IDEMPOTENCY)).isTrue();
    assertThat(bf2.containsBeanDefinition(ClusterConstant.BEAN_REDIS_RATE_LIMITER)).isTrue();
    assertThat(bf2.containsBeanDefinition(ClusterConstant.BEAN_REDIS_AUDIT)).isTrue();
    assertThat(bf2.containsBeanDefinition(ClusterConstant.BEAN_REDIS_REALTIME)).isTrue();
  }

  @Test
  @DisplayName("RedisIdempotencyStoreProvider returns original stored hash and transitions evaluate->save to HIT")
  public void testIdempotencyStoredHashMismatchAndEvaluateSaveTransition() {
    final FakeStringRedisTemplateStub redis = new FakeStringRedisTemplateStub();
    final RedisIdempotencyStoreProvider idem = new RedisIdempotencyStoreProvider(redis, "t:");

    assertThat(idem.evaluateIdempotency("k-eval", "{\"amount\":10}", 60L)).isNull();
    final IdempotentRecordDto mutated =
        idem.evaluateIdempotency("k-eval", "{\"amount\":999}", 60L);
    assertThat(mutated).isNotNull();
    assertThat(mutated.getStatus()).isEqualTo(IdempotentConstant.STATUS_PROCESSING);
    assertThat(mutated.getPayloadHash())
        .isEqualTo(
            io.github.natswarchuan.module.idempotent.util.IdempotentEntryComputationUtil
                .computePayloadHash("{\"amount\":10}"));

    idem.saveCompletedResponse(
        io.github.natswarchuan.module.idempotent.dto.IdempotentSaveRequestDto.builder()
            .idempotencyKey("k-eval")
            .rawPayload("{\"amount\":10}")
            .claimToken("unrelated-token")
            .ttlSeconds(60L)
            .build());
    final IdempotentRecordDto stillProcessing =
        idem.evaluateIdempotency("k-eval", "{\"amount\":10}", 60L);
    assertThat(stillProcessing.getStatus()).isEqualTo(IdempotentConstant.STATUS_PROCESSING);

    idem.saveCompletedResponse(
        io.github.natswarchuan.module.idempotent.dto.IdempotentSaveRequestDto.builder()
            .idempotencyKey("k-eval")
            .rawPayload("{\"amount\":10}")
            .ttlSeconds(60L)
            .build());
    final IdempotentRecordDto completed =
        idem.evaluateIdempotency("k-eval", "{\"amount\":10}", 60L);
    assertThat(completed.getStatus()).isEqualTo(IdempotentConstant.STATUS_HIT);
    assertThat(completed.getPayloadHash()).isEqualTo(mutated.getPayloadHash());
  }

  @Test
  @DisplayName("RedisRateLimiterProvider fails closed with 503 when Redis template is unavailable")
  public void testRateLimiterFailsClosedOnMissingTemplate() {
    final RedisRateLimiterProvider rl = new RedisRateLimiterProvider(null, "t:");
    assertThatThrownBy(() -> rl.checkAndConsume("ip:9", 100, 60))
        .isInstanceOf(io.github.natswarchuan.exception.ServiceUnavailableBusinessException.class);
  }

  @Test
  @DisplayName("FrameworkConstructorResolverBridge selects (RuntimeContext, ControllerToApiProperties) DI ctor for all 5 Redis SPIs")
  public void testDiConstructorResolutionForAllFiveRedisSpis() {
    final List<Class<?>> spiClasses =
        List.of(
            RedisIdempotencyStoreProvider.class,
            RedisDistributedLockProvider.class,
            RedisRateLimiterProvider.class,
            RedisAuditTrailStoreProvider.class,
            RedisRealtimePubSubBroadcasterHelper.class);
    for (final Class<?> spiClass : spiClasses) {
      final java.lang.reflect.Constructor<?>[] candidates =
          io.github.natswarchuan.core.bridge.FrameworkConstructorResolverBridge
              .selectCandidateConstructors(spiClass);
      assertThat(candidates).hasSize(1);
      assertThat(candidates[0].getParameterTypes())
          .containsExactly(
              io.github.natswarchuan.core.bridge.RuntimeContext.class,
              ControllerToApiProperties.class);
    }
  }
}
