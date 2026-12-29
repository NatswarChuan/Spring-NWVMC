package io.github.natswarchuan.module.event.util;

import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.common.constant.EventConstant;
import io.github.natswarchuan.core.bridge.RuntimeContext;
import io.github.natswarchuan.module.event.OutboxEvent;
import io.github.natswarchuan.module.event.dto.CloudEventEnvelopeDto;
import io.github.natswarchuan.module.event.helper.TransactionalOutboxHelper;
import java.util.List;
import java.util.Objects;

/**
 * Pure stateless bridge persisting and re-publishing durable CNCF CloudEvents 1.0 envelopes stored
 * inside {@code tbl_outbox_events} ({@code event_kind = 'CLOUDEVENT'}).
 *
 * @author NatswarChuan
 * @version 0.1.7
 * @since 2026-12-29
 */
public final class OutboxCloudEventBridgeUtil {

  private OutboxCloudEventBridgeUtil() {
    throw new UnsupportedOperationException(CommonConstant.MSG_UTILITY_CLASS);
  }

  /** Resolves {@link TransactionalOutboxHelper} from a {@link RuntimeContext} when available. */
  public static TransactionalOutboxHelper resolveOutboxHelper(final Object eventPublisher) {
    if (!(eventPublisher instanceof RuntimeContext ctx)) {
      return null;
    }
    try {
      return ctx.getBean(TransactionalOutboxHelper.class);
    } catch (final Exception ex) {
      return null;
    }
  }

  /** Builds a durable {@link OutboxEvent} entity representing a CloudEvent envelope. */
  public static <T> OutboxEvent toCloudOutboxEntity(
      final CloudEventEnvelopeDto<T> envelope, final String payloadJson) {
    return OutboxEvent.builder()
        .eventKind(EventConstant.EVENT_KIND_CLOUDEVENT)
        .cloudEventSource(envelope.getSource())
        .aggregateType(envelope.getType())
        .aggregateId(envelope.getId())
        .eventType(envelope.getType())
        .status(EventConstant.OUTBOX_STATUS_PENDING)
        .retryCount(CommonConstant.ZERO)
        .payload(payloadJson)
        .traceId(envelope.getTraceparent())
        .build();
  }

  /** Publishes all drained CloudEvent rows strictly outside active database transactions. */
  public static void publishAllCloudEventRows(
      final List<OutboxEvent> publishedRows, final RuntimeContext frameworkContext) {
    if (Objects.isNull(publishedRows)) {
      return;
    }
    for (final OutboxEvent row : publishedRows) {
      publishIfCloudEventRow(row, frameworkContext);
    }
  }

  /** Publishes a drained CloudEvent outbox record onto {@link RuntimeContext} listeners. */
  public static void publishIfCloudEventRow(
      final OutboxEvent record, final RuntimeContext frameworkContext) {
    if (Objects.isNull(record)) {
      return;
    }
    if (Objects.isNull(frameworkContext)) {
      return;
    }
    if (!Objects.equals(EventConstant.EVENT_KIND_CLOUDEVENT, record.getEventKind())) {
      return;
    }
    final CloudEventEnvelopeDto<String> envelope =
        CloudEventEnvelopeDto.<String>builder()
            .id(record.getAggregateId())
            .source(record.getCloudEventSource())
            .type(record.getEventType())
            .traceparent(record.getTraceId())
            .data(record.getPayload())
            .build();
    frameworkContext.publishEvent(envelope);
  }
}
