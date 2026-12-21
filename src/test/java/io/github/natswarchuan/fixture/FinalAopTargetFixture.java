package io.github.natswarchuan.fixture;

import io.github.natswarchuan.core.annotation.Idempotent;

/**
 * Top-level fixture declaring a {@code final} class annotated with {@link Idempotent} to verify
 * fail-fast AOP proxyability validation.
 */
@Idempotent
public final class FinalAopTargetFixture {

  /** Sample operation on a non-proxyable final class. */
  public String executeSample() {
    return "blocked";
  }
}
