package io.github.natswarchuan.core.util;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import io.github.natswarchuan.exception.ProxyInvocationException;
import io.github.natswarchuan.exception.ResourceNotFoundException;
import java.lang.reflect.Constructor;
import java.lang.reflect.InvocationTargetException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * Unit tests for {@link CircuitBreakerErrorFilterUtil}.
 *
 * @author NatswarChuan
 * @version 0.0.3
 * @since 2026-11-24
 */
public class CircuitBreakerErrorFilterUtilTest {

  @Test
  @DisplayName("Private constructor throws UnsupportedOperationException")
  public void constructor_ThrowsUnsupportedOperationException() throws NoSuchMethodException {
    final Constructor<CircuitBreakerErrorFilterUtil> ctor =
        CircuitBreakerErrorFilterUtil.class.getDeclaredConstructor();
    ctor.setAccessible(true);
    assertThatThrownBy(ctor::newInstance)
        .isInstanceOf(InvocationTargetException.class)
        .hasCauseInstanceOf(UnsupportedOperationException.class);
  }

  @Test
  @DisplayName("Ignores 4xx BaseBusinessException (including reflectively wrapped) while recording 5xx")
  public void isClientBusinessError_DistinguishesClient4xxFromServer5xx() {
    final ResourceNotFoundException notFound = new ResourceNotFoundException("Order", "id-1");
    final InvocationTargetException wrappedNotFound = new InvocationTargetException(notFound);
    final ProxyInvocationException serverError = new ProxyInvocationException("getById", "boom");

    assertThat(CircuitBreakerErrorFilterUtil.isClientBusinessError(null)).isFalse();
    assertThat(CircuitBreakerErrorFilterUtil.isClientBusinessError(notFound)).isTrue();
    assertThat(CircuitBreakerErrorFilterUtil.isClientBusinessError(wrappedNotFound)).isTrue();
    assertThat(CircuitBreakerErrorFilterUtil.isClientBusinessError(serverError)).isFalse();
    assertThat(CircuitBreakerErrorFilterUtil.isClientBusinessError(new IllegalStateException("db")))
        .isFalse();
    assertThat(CircuitBreakerErrorFilterUtil.isFourXxStatus(399)).isFalse();
    assertThat(CircuitBreakerErrorFilterUtil.isFourXxStatus(400)).isTrue();
    assertThat(CircuitBreakerErrorFilterUtil.isFourXxStatus(499)).isTrue();
    assertThat(CircuitBreakerErrorFilterUtil.isFourXxStatus(500)).isFalse();
  }
}
