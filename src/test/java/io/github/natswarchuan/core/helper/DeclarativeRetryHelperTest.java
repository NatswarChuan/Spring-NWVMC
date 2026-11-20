package io.github.natswarchuan.core.helper;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import io.github.natswarchuan.core.annotation.EntityRetry;
import io.github.natswarchuan.exception.AccessDeniedBusinessException;
import io.github.natswarchuan.exception.RetryExhaustedException;
import io.github.resilience4j.retry.Retry;
import java.lang.reflect.Method;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * Unit test for {@link DeclarativeRetryHelper}.
 *
 * @author NatswarChuan
 * @version 0.0.1
 * @since 2026-11-07
 */
class DeclarativeRetryHelperTest {

  private DeclarativeRetryHelper retryHelper;




  @BeforeEach
  void setUp() {
    this.retryHelper = new DeclarativeRetryHelper();
  }

  @Test
  @DisplayName("Should resolve annotation from method level with precedence")
  void shouldResolveMethodLevelAnnotation() throws NoSuchMethodException {
    final Method method = SampleRetryInterface.class.getMethod("customMethod");
    final EntityRetry annotation = retryHelper.resolveAnnotation(SampleRetryInterface.class, method);

    assertThat(annotation).isNotNull();
    assertThat(annotation.name()).isEqualTo("CustomMethodRetryPolicy");
    assertThat(annotation.maxAttempts()).isEqualTo(2);
  }

  @Test
  @DisplayName("Should fallback to interface level annotation when method is unannotated")
  void shouldFallbackToInterfaceAnnotation() throws NoSuchMethodException {
    final Method method = SampleRetryInterface.class.getMethod("defaultMethod");
    final EntityRetry annotation = retryHelper.resolveAnnotation(SampleRetryInterface.class, method);

    assertThat(annotation).isNotNull();
    assertThat(annotation.name()).isEqualTo("InterfaceRetryPolicy");
    assertThat(annotation.maxAttempts()).isEqualTo(3);
  }

  @Test
  @DisplayName("Should return null when interface and method have no EntityRetry annotation")
  void shouldReturnNullWhenUnannotated() throws NoSuchMethodException {
    final Method method = SampleUnannotatedInterface.class.getMethod("plainMethod");
    final EntityRetry annotation = retryHelper.resolveAnnotation(SampleUnannotatedInterface.class, method);

    assertThat(annotation).isNull();
  }

  @Test
  @DisplayName("Should execute successfully on first attempt when no failure occurs")
  void shouldExecuteWithoutRetrying() throws Throwable {
    final Method method = SampleRetryInterface.class.getMethod("customMethod");
    final Retry retry = retryHelper.resolveRetry(SampleRetryInterface.class, method, DummyEntity.class);

    final String result = retryHelper.executeWithRetry(retry, () -> "SUCCESS_VAL");
    assertThat(result).isEqualTo("SUCCESS_VAL");
  }

  @Test
  @DisplayName("Should succeed on retry attempt after transient failure")
  void shouldSucceedOnRetryAfterTransientFailure() throws Throwable {
    final Method method = SampleRetryInterface.class.getMethod("defaultMethod");
    final Retry retry = retryHelper.resolveRetry(SampleRetryInterface.class, method, DummyEntity.class);

    final AtomicInteger attempts = new AtomicInteger(0);
    final String result = retryHelper.executeWithRetry(retry, () -> {
      if (attempts.incrementAndGet() < 2) {
        throw new IllegalStateException("Transient Network Glitch");
      }
      return "RECOVERED";
    });

    assertThat(result).isEqualTo("RECOVERED");
    assertThat(attempts.get()).isEqualTo(2);
  }

  @Test
  @DisplayName("Should throw RetryExhaustedException when all retry attempts fail")
  void shouldThrowRetryExhaustedException() throws NoSuchMethodException {
    final Method method = SampleRetryInterface.class.getMethod("customMethod"); // maxAttempts = 2
    final Retry retry = retryHelper.resolveRetry(SampleRetryInterface.class, method, DummyEntity.class);

    final AtomicInteger attempts = new AtomicInteger(0);
    assertThatThrownBy(() -> retryHelper.executeWithRetry(retry, () -> {
      attempts.incrementAndGet();
      throw new RuntimeException("Permanent Database Glitch");
    })).isInstanceOf(RetryExhaustedException.class);

    assertThat(attempts.get()).isEqualTo(2);
  }

  @Test
  @DisplayName("Should NOT retry deterministic 4xx BaseBusinessException failures")
  public void shouldSkipRetriesForDeterministic4xxBusinessException() throws NoSuchMethodException {
    final Method method = SampleRetryInterface.class.getMethod("defaultMethod");
    final Retry retry = retryHelper.resolveRetry(SampleRetryInterface.class, method, DummyEntity.class);
    final AccessDeniedBusinessException clientError =
        new AccessDeniedBusinessException("Order", "update");

    assertThat(retryHelper.isRetryableException(clientError)).isFalse();
    final AtomicInteger attempts = new AtomicInteger(0);
    assertThatThrownBy(
            () ->
                retryHelper.executeWithRetry(
                    retry,
                    () -> {
                      attempts.incrementAndGet();
                      throw clientError;
                    }))
        .isInstanceOf(RetryExhaustedException.class)
        .hasCause(clientError);
    assertThat(attempts.get()).isEqualTo(1);
  }
}

