package io.github.natswarchuan.module.idempotent;

import io.github.natswarchuan.module.idempotent.constant.IdempotentConstant;
import io.github.natswarchuan.module.idempotent.dto.IdempotentRecordDto;
import io.github.natswarchuan.module.idempotent.dto.IdempotentSaveRequestDto;
import io.github.natswarchuan.module.idempotent.exception.IdempotencyException;
import io.github.natswarchuan.module.idempotent.helper.IdempotencyManagerHelper;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * Unit test suite for the Declarative Distributed Idempotency Subsystem.
 *
 * @author NatswarChuan
 * @version 0.0.1
 * @since 2026-11-07
 */
class IdempotentSubsystemTest {

  private IdempotencyManagerHelper idempotencyManagerHelper;

  @BeforeEach
  void setUp() {
    idempotencyManagerHelper = new IdempotencyManagerHelper();
    idempotencyManagerHelper.clearAll();
  }

  @Test
  @DisplayName("Should permit first execution and return cached response on duplicate submission")
  void testIdempotencyMissAndHit() {
    String key = "idemp-key-order-12345";
    String payload = "{\"productId\":\"PRD-001\",\"quantity\":2}";

    // First request: MISS
    IdempotentRecordDto firstEvaluation = idempotencyManagerHelper.evaluateIdempotency(key, payload, 300L);
    Assertions.assertNull(firstEvaluation);

    // Save completed response
    String responseBody = "{\"orderId\":\"ORD-999\",\"status\":\"SUCCESS\"}";
    idempotencyManagerHelper.saveCompletedResponse(
        IdempotentSaveRequestDto.builder()
            .idempotencyKey(key)
            .rawPayload(payload)
            .responseBody(responseBody)
            .httpStatusCode(201)
            .ttlSeconds(300L)
            .build());

    // Second request with same key and payload: HIT
    IdempotentRecordDto secondEvaluation = idempotencyManagerHelper.evaluateIdempotency(key, payload, 300L);
    Assertions.assertNotNull(secondEvaluation);
    Assertions.assertEquals(IdempotentConstant.STATUS_HIT, secondEvaluation.getStatus());
    Assertions.assertEquals(201, secondEvaluation.getHttpStatusCode());
    Assertions.assertEquals(responseBody, secondEvaluation.getResponseBody());
  }

  @Test
  @DisplayName("Should reject duplicate key with mismatched body payload (HTTP 422)")
  void testRejectMismatchedPayload() {
    String key = "idemp-key-order-mismatch";
    String originalPayload = "{\"amount\":100.00}";
    String alteredPayload = "{\"amount\":200.00}";

    idempotencyManagerHelper.evaluateIdempotency(key, originalPayload, 300L);
    idempotencyManagerHelper.saveCompletedResponse(
        IdempotentSaveRequestDto.builder()
            .idempotencyKey(key)
            .rawPayload(originalPayload)
            .responseBody("{\"status\":\"OK\"}")
            .httpStatusCode(200)
            .ttlSeconds(300L)
            .build());

    Assertions.assertThrows(
        IdempotencyException.class,
        () -> idempotencyManagerHelper.evaluateIdempotency(key, alteredPayload, 300L)
    );
  }

  @Test
  @DisplayName("Should reject concurrent in-flight request on same key (HTTP 409 Conflict)")
  void testRejectConcurrentInFlightRequest() {
    String key = "idemp-key-concurrent";
    String payload = "{\"checkout\":\"CART-1\"}";

    // First thread marks key as processing
    idempotencyManagerHelper.evaluateIdempotency(key, payload, 300L);

    // Concurrent thread attempts to process same key before completion
    Assertions.assertThrows(
        IdempotencyException.class,
        () -> idempotencyManagerHelper.evaluateIdempotency(key, payload, 300L)
    );
  }

  @Test
  @DisplayName("Should reject null or blank idempotency key (HTTP 400 Bad Request)")
  void testRejectNullOrBlankKey() {
    Assertions.assertThrows(
        IdempotencyException.class,
        () -> idempotencyManagerHelper.evaluateIdempotency(null, "body", 300L)
    );

    Assertions.assertThrows(
        IdempotencyException.class,
        () -> idempotencyManagerHelper.evaluateIdempotency("   ", "body", 300L)
    );
  }

  @Test
  @DisplayName("Null or mismatched token cannot complete or evict an active fenced claim")
  void testStrictTokenFencingBlocksUnfencedEvictionOrOverwrite() {
    final String key = "fenced-key-01";
    final String token = idempotencyManagerHelper.claimInFlightKeyWithToken(key, 60L);
    Assertions.assertNotNull(token);

    // Unfenced (null) and wrong-token eviction must NOT delete the active fenced claim
    idempotencyManagerHelper.removeInFlightKeyOnFailureWithToken(key, null);
    idempotencyManagerHelper.removeInFlightKeyOnFailureWithToken(key, "wrong-token");
    Assertions.assertThrows(
        RuntimeException.class,
        () -> idempotencyManagerHelper.claimInFlightKeyWithToken(key, 60L));

    // Unfenced (null) completion must NOT release or overwrite the fenced claim
    idempotencyManagerHelper.markInFlightKeyCompletedWithToken(key, 60L, null);
    Assertions.assertThrows(
        RuntimeException.class,
        () -> idempotencyManagerHelper.claimInFlightKeyWithToken(key, 60L));

    // Matching token cleanly releases the fenced claim
    idempotencyManagerHelper.removeInFlightKeyOnFailureWithToken(key, token);
    Assertions.assertNotNull(idempotencyManagerHelper.claimInFlightKeyWithToken(key, 60L));
  }
}

