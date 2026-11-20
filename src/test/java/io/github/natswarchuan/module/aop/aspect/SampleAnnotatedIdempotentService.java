package io.github.natswarchuan.module.aop.aspect;

import io.github.natswarchuan.core.annotation.Idempotent;

/**
 * Top-level sample service annotated with class-level and method-level {@link Idempotent} metadata.
 *
 * @author NatswarChuan
 * @version 0.0.3
 * @since 2026-11-15
 */
@Idempotent(headerName = "X-Class-Idem", ttlSeconds = 120L)
public class SampleAnnotatedIdempotentService {

  /**
   * Operation inheriting class-level {@link Idempotent} configuration.
   *
   * @return status text
   */
  public String classDefaultOperation() {
    return "OK";
  }

  /**
   * Operation overriding header name and TTL via method-level {@link Idempotent}.
   *
   * @return status text
   */
  @Idempotent(headerName = "X-Method-Idem", ttlSeconds = 30L)
  public String customHeaderOperation() {
    return "OVERRIDDEN";
  }
}
