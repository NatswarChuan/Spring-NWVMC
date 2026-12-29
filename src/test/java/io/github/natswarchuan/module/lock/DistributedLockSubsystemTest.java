package io.github.natswarchuan.module.lock;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import io.github.natswarchuan.common.util.UuidUtil;
import io.github.natswarchuan.module.lock.aspect.DistributedLockAspect;
import io.github.natswarchuan.module.lock.dto.LockAcquireRequestDto;
import io.github.natswarchuan.module.lock.exception.DistributedLockAcquisitionException;
import io.github.natswarchuan.module.lock.helper.DistributedLockManagerHelper;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * Unit tests verifying fenced token lifecycle and concurrency invariants of {@link
 * DistributedLockManagerHelper}.
 *
 * @author NatswarChuan
 * @version 0.1.7
 * @since 2026-11-07
 */
public class DistributedLockSubsystemTest {

  public DistributedLockManagerHelper lockManagerHelper;

  @BeforeEach
  public void setUp() {
    lockManagerHelper = new DistributedLockManagerHelper();
  }

  @Test
  @DisplayName("acquireLockWithToken and releaseLockWithToken manage mutex lifecycle cleanly")
  public void testLockLifecycle() {
    final String lockKey = "ORDER_LOCK_001";
    final String token = UuidUtil.generateUuidV7String();
    assertThat(lockManagerHelper.isLocked(lockKey)).isFalse();

    lockManagerHelper.acquireLockWithToken(
        LockAcquireRequestDto.builder()
            .lockKey(lockKey)
            .ownerToken(token)
            .waitMs(1000L)
            .leaseMs(5000L)
            .build());
    assertThat(lockManagerHelper.isLocked(lockKey)).isTrue();

    // Wrong token must NOT release held lock
    lockManagerHelper.releaseLockWithToken(lockKey, "wrong-token");
    assertThat(lockManagerHelper.isLocked(lockKey)).isTrue();

    lockManagerHelper.releaseLockWithToken(lockKey, token);
    assertThat(lockManagerHelper.isLocked(lockKey)).isFalse();
  }

  @Test
  @DisplayName("acquireLockWithToken throws exception when resource is locked by another thread")
  public void testLockContentionThrowsException() throws Exception {
    final String lockKey = "ORDER_LOCK_CONTENTION";
    final CountDownLatch threadHoldLatch = new CountDownLatch(1);
    final CountDownLatch threadReleaseLatch = new CountDownLatch(1);
    final AtomicBoolean acquiredByThread = new AtomicBoolean(false);

    final Thread lockingThread =
        new Thread(
            () -> {
              final String ownerToken = UuidUtil.generateUuidV7String();
              lockManagerHelper.acquireLockWithToken(
                  LockAcquireRequestDto.builder()
                      .lockKey(lockKey)
                      .ownerToken(ownerToken)
                      .waitMs(1000L)
                      .leaseMs(5000L)
                      .build());
              acquiredByThread.set(true);
              threadHoldLatch.countDown();
              try {
                threadReleaseLatch.await(5, TimeUnit.SECONDS);
              } catch (final InterruptedException ex) {
                Thread.currentThread().interrupt();
              } finally {
                lockManagerHelper.releaseLockWithToken(lockKey, ownerToken);
              }
            });

    lockingThread.start();
    threadHoldLatch.await(5, TimeUnit.SECONDS);
    assertThat(acquiredByThread.get()).isTrue();

    assertThatThrownBy(
            () ->
                lockManagerHelper.acquireLockWithToken(
                    LockAcquireRequestDto.builder()
                        .lockKey(lockKey)
                        .ownerToken(UuidUtil.generateUuidV7String())
                        .waitMs(50L)
                        .leaseMs(5000L)
                        .build()))
        .isInstanceOf(DistributedLockAcquisitionException.class);

    threadReleaseLatch.countDown();
    lockingThread.join(2000);

    assertThat(lockManagerHelper.isLocked(lockKey)).isFalse();
  }

  @Test
  @DisplayName("DistributedLockAspect evaluates expressions safely and blocks T(Type) injection")
  public void testSpelSimpleEvaluationBlocksTypeInjection() {
    final DistributedLockAspect aspect = new DistributedLockAspect(lockManagerHelper);
    final String evaluated =
        aspect.evaluateSpelExpression(
            "'order:' + #orderId", new String[] {"orderId"}, new Object[] {"ORD-777"});
    assertThat(evaluated).isEqualTo("order:ORD-777");

    final String injectionPayload = "#{T(java.lang.System).getProperty('user.name')}";
    final String injectedResult =
        aspect.evaluateSpelExpression(injectionPayload, new String[] {}, new Object[] {});
    assertThat(injectedResult).isEqualTo(injectionPayload);
  }

  @Test
  @DisplayName("Concurrent unlock and re-acquire maintains strict mutual exclusion")
  public void testConcurrentAcquireAndReleasePreservesMutualExclusion() throws Exception {
    final String lockKey = "RACE_STRESS_LOCK";
    final int workerCount = 8;
    final int iterationsPerWorker = 30;
    final CountDownLatch readyLatch = new CountDownLatch(workerCount);
    final CountDownLatch startLatch = new CountDownLatch(1);
    final AtomicInteger activeHolders = new AtomicInteger(0);
    final AtomicInteger maxConcurrentHolders = new AtomicInteger(0);
    final AtomicInteger successfulAcquires = new AtomicInteger(0);
    final List<Thread> workers = new ArrayList<>();

    for (int t = 0; t < workerCount; t++) {
      final Thread worker =
          new Thread(
              () -> {
                readyLatch.countDown();
                try {
                  startLatch.await(5, TimeUnit.SECONDS);
                } catch (final InterruptedException ex) {
                  Thread.currentThread().interrupt();
                  return;
                }
                for (int i = 0; i < iterationsPerWorker; i++) {
                  final String token = UuidUtil.generateUuidV7String();
                  final boolean acquired =
                      lockManagerHelper.tryAcquireLockWithToken(
                          LockAcquireRequestDto.builder()
                              .lockKey(lockKey)
                              .ownerToken(token)
                              .waitMs(2000L)
                              .leaseMs(50L)
                              .build());
                  if (acquired) {
                    try {
                      final int current = activeHolders.incrementAndGet();
                      maxConcurrentHolders.accumulateAndGet(current, Math::max);
                      successfulAcquires.incrementAndGet();
                      activeHolders.decrementAndGet();
                    } finally {
                      lockManagerHelper.releaseLockWithToken(lockKey, token);
                    }
                  }
                }
              });
      workers.add(worker);
      worker.start();
    }

    assertThat(readyLatch.await(5, TimeUnit.SECONDS)).isTrue();
    startLatch.countDown();
    for (final Thread worker : workers) {
      worker.join(10_000L);
    }

    assertThat(successfulAcquires.get()).isEqualTo(workerCount * iterationsPerWorker);
    assertThat(maxConcurrentHolders.get()).isEqualTo(1);
    assertThat(lockManagerHelper.isLocked(lockKey)).isFalse();
  }
}
