package io.github.natswarchuan.module.aop;

import static org.assertj.core.api.Assertions.assertThatThrownBy;

import io.github.natswarchuan.config.properties.ControllerToApiProperties;
import io.github.natswarchuan.exception.custom.ConflictBusinessException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * Unit tests for {@link IdempotencyAspect}.
 *
 * @author NatswarChuan
 * @version 0.0.1
 * @since 2026-11-06
 */
public class IdempotencyAspectTest {

  private IdempotencyAspect aspect;

  @BeforeEach
  public void setUp() {
    final ControllerToApiProperties properties = new ControllerToApiProperties();
    aspect = new IdempotencyAspect(properties);
  }

  @Test
  @DisplayName("checkAndRegisterKey: Allows initial invocation with fresh idempotency key")
  public void checkAndRegisterKey_FreshKey_Succeeds() {
    aspect.checkAndRegisterKey("unique-idempotency-key-001");
  }

  @Test
  @DisplayName("checkAndRegisterKey: Throws ConflictBusinessException on duplicate invocation within TTL")
  public void checkAndRegisterKey_DuplicateKey_ThrowsConflictBusinessException() {
    final String key = "duplicate-idempotency-key-002";
    aspect.checkAndRegisterKey(key);

    assertThatThrownBy(() -> aspect.checkAndRegisterKey(key))
        .isInstanceOf(ConflictBusinessException.class);
  }
}

