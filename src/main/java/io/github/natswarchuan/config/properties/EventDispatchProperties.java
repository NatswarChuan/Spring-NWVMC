package io.github.natswarchuan.config.properties;

import lombok.Getter;
import lombok.Setter;

/**
 * Configuration properties governing {@code @PublishCloudEvent} commit-timing and Transactional
 * Outbox aggregate blocking policies.
 *
 * @author NatswarChuan
 * @version 0.1.6
 * @since 2026-12-28
 */
@Getter
@Setter
public class EventDispatchProperties {

  /**
   * When {@code true} (default), dispatches {@code @PublishCloudEvent} envelopes inside
   * {@code TransactionRuntimeBridge.executeAfterCommit(...)} so rolled-back transactions do not
   * emit phantom events. Delivery semantics remain at-most-once on JVM crash between DB commit and
   * event listener completion; use the Transactional Outbox for durable delivery.
   */
  private boolean cloudEventAfterCommit = true;

  /**
   * When {@code true} (default), preserves strict per-aggregate FIFO head-of-line blocking when an
   * earlier outbox event is {@code FAILED}; requeue or mark skipped via DLQ helpers to unblock.
   */
  private boolean outboxBlockOnFailedAggregate = true;
}
