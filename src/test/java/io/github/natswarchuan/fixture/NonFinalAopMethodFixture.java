package io.github.natswarchuan.fixture;

import io.github.natswarchuan.core.annotation.Idempotent;

/**
 * Top-level fixture declaring a non-final class with a {@code final} {@link Idempotent} method.
 */
public class NonFinalAopMethodFixture {

  /** Sample non-overridable final method carrying an AOP annotation. */
  @Idempotent
  public final String lockedOperation() {
    return "blocked";
  }

  /** Sample proxyable operation without final modifier. */
  @Idempotent
  public String proxyableOperation() {
    return "ok";
  }
}
