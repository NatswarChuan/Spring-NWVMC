package io.github.natswarchuan.module.lock;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import io.github.natswarchuan.module.lock.exception.DistributedLockAcquisitionException;
import io.github.natswarchuan.module.lock.helper.DistributedLockManagerHelper;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * Unit tests verifying behavior and concurrency invariants of {@link DistributedLockManagerHelper}.
 *
 * @author NatswarChuan
 * @version 0.0.1
 * @since 2026-11-07
 */
public class DistributedLockSubsystemTest {

  public DistributedLockManagerHelper lockManagerHelper;

  @BeforeEach
  public void setUp() {
    lockManagerHelper = new DistributedLockManagerHelper();
  }

  @Test
  @DisplayName("acquireLock and releaseLock should manage mutex lifecycle cleanly")
  public void testLockLifecycle() {
    final String lockKey = "ORDER_LOCK_001";
    assertThat(lockManagerHelper.isLocked(lockKey)).isFalse();

    lockManagerHelper.acquireLock(lockKey, 1000L, 5000L);
    assertThat(lockManagerHelper.isLocked(lockKey)).isTrue();

    lockManagerHelper.releaseLock(lockKey);
    assertThat(lockManagerHelper.isLocked(lockKey)).isFalse();
  }

  @Test
  @DisplayName("acquireLock should throw exception when resource is locked by another thread")
  public void testLockContentionThrowsException() throws Exception {
    final String lockKey = "ORDER_LOCK_CONTENTION";
    final CountDownLatch threadHoldLatch = new CountDownLatch(1);
    final CountDownLatch threadReleaseLatch = new CountDownLatch(1);
    final AtomicBoolean acquiredByThread = new AtomicBoolean(false);

    final Thread lockingThread = new Thread(() -> {
      lockManagerHelper.acquireLock(lockKey, 1000L, 5000L);
      acquiredByThread.set(true);
      threadHoldLatch.countDown();
      try {
        threadReleaseLatch.await(5, TimeUnit.SECONDS);
      } catch (final InterruptedException ex) {
        Thread.currentThread().interrupt();
      } finally {
        lockManagerHelper.releaseLock(lockKey);
      }
    });

    lockingThread.start();
    threadHoldLatch.await(5, TimeUnit.SECONDS);
    assertThat(acquiredByThread.get()).isTrue();

    // Main thread attempts to acquire the held lock with very short timeout (50ms)
    assertThatThrownBy(() -> lockManagerHelper.acquireLock(lockKey, 50L, 5000L))
        .isInstanceOf(DistributedLockAcquisitionException.class);

    // Release thread and verify lock is released
    threadReleaseLatch.countDown();
    lockingThread.join(2000);

    assertThat(lockManagerHelper.isLocked(lockKey)).isFalse();
  }
}

