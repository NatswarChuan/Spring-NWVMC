package io.github.natswarchuan.fixture;

import io.github.natswarchuan.constant.Release013TestConstant;
import io.github.natswarchuan.core.annotation.AutoRestController;
import io.github.natswarchuan.core.annotation.EntityCircuitBreaker;
import io.github.natswarchuan.core.annotation.Idempotent;
import io.github.natswarchuan.module.idempotent.constant.IdempotentConstant;

/**
 * Top-level sample proxy controller interface combining {@link EntityCircuitBreaker} and {@link
 * Idempotent} for Release 0.1.3 guard preparation rollback verification.
 *
 * @author NatswarChuan
 * @version 0.1.3
 * @since 2026-12-14
 */
@AutoRestController
public interface Sample013ProtectedController {

  /**
   * Sample idempotent mutation guarded by a fast-opening circuit breaker.
   *
   * @return stub response payload
   */
  @EntityCircuitBreaker(
      slidingWindowSize = 2,
      failureRateThreshold = 50.0f,
      waitDurationInOpenStateSeconds = 60,
      permittedNumberOfCallsInHalfOpenState = 1)
  @Idempotent(
      headerName = IdempotentConstant.HEADER_IDEMPOTENCY_KEY,
      ttlSeconds = Release013TestConstant.TTL_60_SECONDS)
  String executeProtectedMutation();
}
