package io.github.natswarchuan.config.properties;

import lombok.Getter;
import lombok.Setter;

/**
 * Configuration properties governing Transactional Outbox aggregate blocking policies.
 * Durable {@code @PublishCloudEvent} persistence via {@code tbl_outbox_events} is always active
 * in {@code 0.1.7+} whenever {@code TransactionalOutboxHelper} is present.
 *
 * @author NatswarChuan
 * @version 0.1.7
 * @since 2026-12-28
 */
@Getter
@Setter
public class EventDispatchProperties {

  /**
   * When {@code true} (default), preserves strict per-aggregate FIFO head-of-line blocking when an
   * earlier outbox event is {@code FAILED}; requeue or mark skipped via DLQ helpers to unblock.
   */
  private boolean outboxBlockOnFailedAggregate = true;
}
