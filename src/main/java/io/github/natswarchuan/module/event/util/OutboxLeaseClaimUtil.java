package io.github.natswarchuan.module.event.util;

import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.common.constant.EventConstant;
import io.github.natswarchuan.common.util.UuidUtil;
import io.github.natswarchuan.module.event.OutboxEvent;
import jakarta.persistence.EntityManager;
import java.time.Instant;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;

/**
 * Pure stateless utility selecting eligible transactional outbox rows and acquiring expiring leases
 * while enforcing head-of-line aggregate ordering and UUIDv7 worker identifiers.
 *
 * @author NatswarChuan
 * @version 0.1.4
 * @since 2026-12-21
 */
public final class OutboxLeaseClaimUtil {

  private OutboxLeaseClaimUtil() {
    throw new UnsupportedOperationException(CommonConstant.MSG_UTILITY_CLASS);
  }

  /**
   * Queries eligible pending or expired-lease processing outbox records ordered by creation time.
   *
   * @param entityManager active JPA entity manager
   * @param now current UTC instant
   * @return eligible outbox records
   */
  public static List<OutboxEvent> fetchEligibleEvents(
      final EntityManager entityManager, final Instant now) {
    final Instant staleCutoff = now.minusSeconds(EventConstant.OUTBOX_LEASE_TIMEOUT_SECONDS);
    return entityManager
        .createQuery(EventConstant.JPQL_SELECT_ELIGIBLE_OUTBOX, OutboxEvent.class)
        .setParameter(CommonConstant.FIELD_STATUS, EventConstant.OUTBOX_STATUS_PENDING)
        .setParameter(CommonConstant.STR_NOW, now)
        .setParameter(CommonConstant.STR_PROCESSING_STATUS, EventConstant.OUTBOX_STATUS_PROCESSING)
        .setParameter(CommonConstant.STR_STALE_CUTOFF, staleCutoff)
        .setParameter(EventConstant.PARAM_PUBLISHED_STATUS, EventConstant.OUTBOX_STATUS_PUBLISHED)
        .setParameter(EventConstant.PARAM_SKIPPED_STATUS, EventConstant.OUTBOX_STATUS_SKIPPED)
        .setMaxResults(EventConstant.OUTBOX_POLL_BATCH_SIZE)
        .getResultList();
  }

  /**
   * Atomically claims eligible outbox events, skipping subsequent events for blocked aggregates to
   * preserve head-of-line ordering.
   *
   * @param entityManager active JPA entity manager
   * @param candidates eligible outbox rows
   * @param now claim timestamp
   * @return detached claimed rows ready for Phase-2 outbound dispatch
   */
  public static List<OutboxEvent> claimAndDetachBatch(
      final EntityManager entityManager, final List<OutboxEvent> candidates, final Instant now) {
    final String workerId = UuidUtil.generateUuidV7().toString();
    final Set<String> blockedAggregates = new HashSet<>();
    final List<OutboxEvent> claimed = new ArrayList<>();
    for (final OutboxEvent record : candidates) {
      final String aggKey =
          record.getAggregateType() + CommonConstant.COLON_SEPARATOR + record.getAggregateId();
      if (blockedAggregates.contains(aggKey)) {
        continue;
      }
      if (!claimWithLease(entityManager, record, workerId)) {
        blockedAggregates.add(aggKey);
        continue;
      }
      record.setStatus(EventConstant.OUTBOX_STATUS_PROCESSING);
      record.setLockedBy(workerId);
      record.setLockedAt(now);
      entityManager.detach(record);
      claimed.add(record);
    }
    return claimed;
  }

  /**
   * Atomically transitions a {@code PENDING} or stale-lease {@code PROCESSING} row using a UUIDv7
   * worker lease owner.
   *
   * @param entityManager active JPA entity manager
   * @param record candidate outbox event
   * @param workerId unique worker lease owner (UUIDv7)
   * @return {@code true} when this worker won the claim
   */
  public static boolean claimWithLease(
      final EntityManager entityManager, final OutboxEvent record, final String workerId) {
    if (Objects.isNull(record)) {
      return false;
    }
    if (Objects.isNull(record.getId())) {
      return true;
    }
    final Instant now = Instant.now();
    final Instant staleCutoff = now.minusSeconds(EventConstant.OUTBOX_LEASE_TIMEOUT_SECONDS);
    final int updated =
        entityManager
            .createQuery(EventConstant.JPQL_CLAIM_OUTBOX_WITH_LEASE)
            .setParameter(CommonConstant.STR_NEW_STATUS, EventConstant.OUTBOX_STATUS_PROCESSING)
            .setParameter(CommonConstant.STR_LOCKED_BY, workerId)
            .setParameter(CommonConstant.STR_LOCKED_AT, now)
            .setParameter(CommonConstant.FIELD_ID, record.getId())
            .setParameter(CommonConstant.FIELD_STATUS, EventConstant.OUTBOX_STATUS_PENDING)
            .setParameter(CommonConstant.STR_STALE_CUTOFF, staleCutoff)
            .executeUpdate();
    return updated > CommonConstant.ZERO;
  }

  /** Executes a fenced Phase-3 update verifying {@code expectedWorkerId} still owns the lease. */
  public static boolean finishWithFencedLease(
      final EntityManager entityManager,
      final OutboxEvent record,
      final String expectedWorkerId) {
    if (Objects.isNull(record)) {
      return false;
    }
    if (Objects.isNull(record.getId())) {
      entityManager.merge(record);
      return true;
    }
    if (Objects.isNull(expectedWorkerId)) {
      entityManager.merge(record);
      return true;
    }
    final int updated =
        entityManager
            .createQuery(EventConstant.JPQL_FINISH_OUTBOX_WITH_LEASE)
            .setParameter(CommonConstant.FIELD_STATUS, record.getStatus())
            .setParameter(EventConstant.PARAM_RETRY_COUNT, record.getRetryCount())
            .setParameter(EventConstant.PARAM_NEXT_RETRY_AT, record.getNextRetryAt())
            .setParameter(EventConstant.PARAM_ERROR_MESSAGE, record.getErrorMessage())
            .setParameter(CommonConstant.FIELD_ID, record.getId())
            .setParameter(CommonConstant.STR_LOCKED_BY, expectedWorkerId)
            .executeUpdate();
    return updated > CommonConstant.ZERO;
  }

  /** Captures worker lease ownership identifiers prior to Phase-2 clearing. */
  public static java.util.Map<java.util.UUID, String> captureLeaseOwners(
      final List<OutboxEvent> claimedBatch) {
    final java.util.Map<java.util.UUID, String> owners = new java.util.HashMap<>();
    for (final OutboxEvent record : claimedBatch) {
      if (Objects.nonNull(record.getId())) {
        owners.put(record.getId(), record.getLockedBy());
      }
    }
    return owners;
  }

  /** Reads expected lease owner ID safely when map or entity ID is absent. */
  public static String readExpectedOwner(
      final java.util.Map<java.util.UUID, String> leaseOwners, final OutboxEvent record) {
    if (Objects.isNull(leaseOwners)) {
      return null;
    }
    if (Objects.isNull(record.getId())) {
      return null;
    }
    return leaseOwners.get(record.getId());
  }
}
