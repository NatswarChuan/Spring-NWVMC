package io.github.natswarchuan.core.helper;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import io.github.natswarchuan.core.annotation.EntityCircuitBreaker;
import io.github.natswarchuan.exception.CircuitBreakerOpenException;
import io.github.natswarchuan.exception.ProxyInvocationException;
import io.github.natswarchuan.exception.ResourceNotFoundException;
import io.github.resilience4j.circuitbreaker.CircuitBreaker;
import java.lang.reflect.Method;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * Unit test for {@link DeclarativeCircuitBreakerHelper}.
 *
 * @author NatswarChuan
 * @version 0.0.1
 * @since 2026-11-07
 */
class DeclarativeCircuitBreakerHelperTest {

  private DeclarativeCircuitBreakerHelper helper;




  @BeforeEach
  void setUp() {
    this.helper = new DeclarativeCircuitBreakerHelper();
  }

  @Test
  @DisplayName("Should resolve annotation from method level with precedence")
  void shouldResolveMethodLevelAnnotation() throws NoSuchMethodException {
    final Method method = SampleAnnotatedInterface.class.getMethod("customMethod");
    final EntityCircuitBreaker annotation = helper.resolveAnnotation(SampleAnnotatedInterface.class, method);

    assertThat(annotation).isNotNull();
    assertThat(annotation.name()).isEqualTo("CustomMethodCircuit");
    assertThat(annotation.slidingWindowSize()).isEqualTo(5);
  }

  @Test
  @DisplayName("Should fallback to interface level annotation when method is unannotated")
  void shouldFallbackToInterfaceLevelAnnotation() throws NoSuchMethodException {
    final Method method = SampleAnnotatedInterface.class.getMethod("defaultMethod");
    final EntityCircuitBreaker annotation = helper.resolveAnnotation(SampleAnnotatedInterface.class, method);

    assertThat(annotation).isNotNull();
    assertThat(annotation.name()).isEqualTo("InterfaceCircuit");
    assertThat(annotation.slidingWindowSize()).isEqualTo(10);
  }

  @Test
  @DisplayName("Should return null when interface and method are unannotated")
  void shouldReturnNullWhenUnannotated() throws NoSuchMethodException {
    final Method method = SampleUnannotatedInterface.class.getMethod("plainMethod");
    final EntityCircuitBreaker annotation = helper.resolveAnnotation(SampleUnannotatedInterface.class, method);

    assertThat(annotation).isNull();
  }

  @Test
  @DisplayName("Should resolve and register CircuitBreaker instance")
  void shouldResolveAndRegisterCircuitBreaker() throws NoSuchMethodException {
    final Method method = SampleAnnotatedInterface.class.getMethod("customMethod");
    final CircuitBreaker cb = helper.resolveCircuitBreaker(SampleAnnotatedInterface.class, method, DummyEntity.class);

    assertThat(cb).isNotNull();
    assertThat(cb.getName()).isEqualTo("CustomMethodCircuit");
  }

  @Test
  @DisplayName("Should permit execution when circuit is CLOSED and record success")
  void shouldPermitWhenClosed() throws NoSuchMethodException {
    final Method method = SampleAnnotatedInterface.class.getMethod("customMethod");
    final CircuitBreaker cb = helper.resolveCircuitBreaker(SampleAnnotatedInterface.class, method, DummyEntity.class);

    helper.acquirePermission(cb);
    helper.recordSuccess(cb, 1000L);
    assertThat(cb.getState()).isEqualTo(CircuitBreaker.State.CLOSED);
  }

  @Test
  @DisplayName("Should throw CircuitBreakerOpenException (HTTP 503) when circuit is transitioned to OPEN")
  void shouldThrowWhenCircuitIsOpen() throws NoSuchMethodException {
    final Method method = SampleAnnotatedInterface.class.getMethod("customMethod");
    final CircuitBreaker cb = helper.resolveCircuitBreaker(SampleAnnotatedInterface.class, method, DummyEntity.class);

    cb.transitionToOpenState();

    assertThatThrownBy(() -> helper.acquirePermission(cb))
        .isInstanceOf(CircuitBreakerOpenException.class)
        .hasMessageContaining("CustomMethodCircuit");
  }

  @Test
  @DisplayName("Should ignore 4xx client business errors while tripping on 5xx server failures")
  void shouldIgnoreClient4xxAndTripOnServer5xx() throws NoSuchMethodException {
    final Method method = SampleAnnotatedInterface.class.getMethod("customMethod");
    final CircuitBreaker cb =
        helper.resolveCircuitBreaker(SampleAnnotatedInterface.class, method, DummyEntity.class);

    for (int i = 0; i < 6; i++) {
      helper.recordFailure(cb, 1000L, new ResourceNotFoundException("Product", "missing-" + i));
    }
    assertThat(cb.getState()).isEqualTo(CircuitBreaker.State.CLOSED);
    assertThat(cb.getMetrics().getNumberOfFailedCalls()).isZero();

    for (int i = 0; i < 6; i++) {
      helper.recordFailure(cb, 1000L, new ProxyInvocationException("customMethod", "db down"));
    }
    assertThat(cb.getState()).isEqualTo(CircuitBreaker.State.OPEN);
  }
}

