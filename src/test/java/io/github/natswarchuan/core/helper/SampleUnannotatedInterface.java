package io.github.natswarchuan.core.helper;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import io.github.natswarchuan.core.annotation.EntityRetry;
import io.github.natswarchuan.exception.RetryExhaustedException;
import io.github.resilience4j.retry.Retry;
import java.lang.reflect.Method;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

public interface SampleUnannotatedInterface {
  void plainMethod();
}
