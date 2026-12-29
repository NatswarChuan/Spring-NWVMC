package io.github.natswarchuan.module.event;

import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.common.constant.EventConstant;
import io.github.natswarchuan.common.entity.BaseAuditEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Index;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import java.time.Instant;
import lombok.AllArgsConstructor;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.experimental.SuperBuilder;

/**
 * Transactional Outbox Entity ensuring at-least-once delivery and eventual consistency
 * for domain events and cross-service integration across distributed microservices.
 *
 * <p>Enqueued atomically within the same database transaction as the business entity mutation,
 * eliminating dual-write vulnerabilities.
 *
 * @version 0.0.1
 * @since 2026-11-06
 */
@Entity
@Table(
    name = EventConstant.TABLE_OUTBOX_EVENTS,
    indexes = {
        @Index(name = "idx_outbox_status_retry_id", columnList = "status, next_retry_at, id"),
        @Index(name = "idx_outbox_agg_status_id", columnList = "aggregate_type, aggregate_id, status, id")
    }
)
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@SuperBuilder
@EqualsAndHashCode(callSuper = true)
public class OutboxEvent extends BaseAuditEntity {

  @Column(name = "aggregate_type", nullable = false, length = 120)
  private String aggregateType;

  @Column(name = "aggregate_id", nullable = false, length = 64)
  private String aggregateId;

  @Column(name = "event_type", nullable = false, length = 64)
  private String eventType;

  @Column(name = "status", nullable = false, length = 32)
  private String status;

  @Column(name = "retry_count", nullable = false)
  private Integer retryCount;

  @Column(name = "payload", nullable = false, columnDefinition = "TEXT")
  private String payload;

  @Column(name = "trace_id", length = 64)
  private String traceId;

  @Column(name = "error_message", length = 500)
  private String errorMessage;

  @Column(name = EventConstant.COL_OUTBOX_LOCKED_BY, length = 120)
  private String lockedBy;

  @Column(name = EventConstant.COL_OUTBOX_LOCKED_AT)
  private Instant lockedAt;

  @Column(name = EventConstant.COL_OUTBOX_NEXT_RETRY_AT)
  private Instant nextRetryAt;

  @Column(name = EventConstant.COL_OUTBOX_EVENT_KIND, nullable = false, length = 32)
  @lombok.Builder.Default
  private String eventKind = EventConstant.EVENT_KIND_DOMAIN;

  @Column(name = EventConstant.COL_OUTBOX_CLOUD_EVENT_SOURCE, length = 255)
  private String cloudEventSource;

  @Version
  @Column(name = EventConstant.COL_OUTBOX_VERSION)
  private Long version;
}

