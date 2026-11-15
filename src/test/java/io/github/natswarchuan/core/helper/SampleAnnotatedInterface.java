package io.github.natswarchuan.core.helper;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import io.github.natswarchuan.core.annotation.EntityCircuitBreaker;
import io.github.natswarchuan.exception.CircuitBreakerOpenException;
import io.github.resilience4j.circuitbreaker.CircuitBreaker;
import java.lang.reflect.Method;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

@EntityCircuitBreaker(name = "InterfaceCircuit", failureRateThreshold = 40.0f, slidingWindowSize = 10)
public interface SampleAnnotatedInterface {
  void defaultMethod();

  @EntityCircuitBreaker(name = "CustomMethodCircuit", failureRateThreshold = 60.0f, slidingWindowSize = 5)
  void customMethod();
}
