package io.github.natswarchuan.core.helper;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import io.github.natswarchuan.exception.RateLimitExceededException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * Unit test suite verifying DeclarativeRateLimiterHelper sliding window logic.
 *
 * @author NatswarChuan
 * @version 0.0.1
 * @since 2026-11-07
 */
class DeclarativeRateLimiterHelperTest {

  private DeclarativeRateLimiterHelper rateLimiterHelper;

  @BeforeEach
  void setUp() {
    this.rateLimiterHelper = new DeclarativeRateLimiterHelper();
  }

  @Test
  @DisplayName("Should permit requests within quota threshold")
  void shouldPermitRequestsWithinQuotaThreshold() {
    final String clientKey = "192.168.1.100";
    final int remaining1 = rateLimiterHelper.checkAndConsume(clientKey, 5, 60);
    assertThat(remaining1).isEqualTo(4);

    final int remaining2 = rateLimiterHelper.checkAndConsume(clientKey, 5, 60);
    assertThat(remaining2).isEqualTo(3);
  }

  @Test
  @DisplayName("Should reject and throw RateLimitExceededException (HTTP 429) when exhausted")
  void shouldRejectWhenExhausted() {
    final String clientKey = "10.0.0.50";
    // Consume 3 allowed tokens
    rateLimiterHelper.checkAndConsume(clientKey, 3, 60);
    rateLimiterHelper.checkAndConsume(clientKey, 3, 60);
    rateLimiterHelper.checkAndConsume(clientKey, 3, 60);

    // 4th request must throw RateLimitExceededException
    assertThatThrownBy(() -> rateLimiterHelper.checkAndConsume(clientKey, 3, 60))
        .isInstanceOf(RateLimitExceededException.class)
        .hasMessageContaining("rate limit exceeded");
  }

  @Test
  @DisplayName("Should reset quota after administrative clear")
  void shouldResetQuotaAfterClear() {
    final String clientKey = "client-reset-test";
    rateLimiterHelper.checkAndConsume(clientKey, 1, 60);

    assertThatThrownBy(() -> rateLimiterHelper.checkAndConsume(clientKey, 1, 60))
        .isInstanceOf(RateLimitExceededException.class);

    rateLimiterHelper.resetKey(clientKey);

    final int remainingAfterReset = rateLimiterHelper.checkAndConsume(clientKey, 1, 60);
    assertThat(remainingAfterReset).isZero();
  }

  @Test
  @DisplayName("Should isolate buckets across distinct partition keys inside bounded Caffeine cache")
  public void shouldIsolateDistinctPartitionKeysInsideBoundedCache() {
    for (int i = 0; i < 200; i++) {
      final int remaining = rateLimiterHelper.checkAndConsume("partition-" + i, 2, 60);
      assertThat(remaining).isEqualTo(1);
    }
    assertThat(rateLimiterHelper.checkAndConsume("partition-0", 2, 60)).isZero();
  }
}

