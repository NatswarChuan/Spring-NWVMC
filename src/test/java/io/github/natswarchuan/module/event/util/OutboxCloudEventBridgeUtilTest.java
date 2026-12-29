package io.github.natswarchuan.module.event.util;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

import io.github.natswarchuan.common.constant.EventConstant;
import io.github.natswarchuan.core.bridge.RuntimeContext;
import io.github.natswarchuan.module.event.OutboxEvent;
import io.github.natswarchuan.module.event.dto.CloudEventEnvelopeDto;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

/**
 * Unit tests verifying durable CloudEvent outbox mapping, no-dispatcher drain completion, and
 * post-Tx2 publication inside {@link OutboxCloudEventBridgeUtil} & {@link OutboxDispatchPhaseUtil}.
 *
 * @author NatswarChuan
 * @version 0.1.7
 * @since 2026-12-29
 */
public class OutboxCloudEventBridgeUtilTest {

  @Test
  @DisplayName("Maps CloudEvent envelope to durable OutboxEvent row and drains without double-wrap")
  public void testCloudEventOutboxMappingAndNoDispatcherDrain() {
    final CloudEventEnvelopeDto<String> env =
        CloudEventEnvelopeDto.<String>builder()
            .id("0193132e-4b47-7354-9a99-b1d3d6232670")
            .source("/orders")
            .type("io.github.natswarchuan.order.created")
            .traceparent("trace-99")
            .data("{\"orderId\":1}")
            .build();

    final OutboxEvent row = OutboxCloudEventBridgeUtil.toCloudOutboxEntity(env, "{\"orderId\":1}");
    assertThat(row.getEventKind()).isEqualTo(EventConstant.EVENT_KIND_CLOUDEVENT);
    assertThat(row.getCloudEventSource()).isEqualTo("/orders");
    assertThat(row.getPayload()).isEqualTo("{\"orderId\":1}");

    OutboxDispatchPhaseUtil.dispatchSingleDetached(row, List.of());
    assertThat(row.getStatus()).isEqualTo(EventConstant.OUTBOX_STATUS_PUBLISHED);

    final RuntimeContext ctx = mock(RuntimeContext.class);
    OutboxCloudEventBridgeUtil.publishAllCloudEventRows(List.of(row), ctx);
    final ArgumentCaptor<Object> captor = ArgumentCaptor.forClass(Object.class);
    verify(ctx).publishEvent(captor.capture());
    assertThat(captor.getValue()).isInstanceOf(CloudEventEnvelopeDto.class);
    final CloudEventEnvelopeDto<?> published = (CloudEventEnvelopeDto<?>) captor.getValue();
    assertThat(published.getSource()).isEqualTo("/orders");
    assertThat(published.getData()).isEqualTo("{\"orderId\":1}");
  }

  @Test
  @DisplayName("Domain rows remain PENDING when no external dispatcher is configured")
  public void testDomainRowRemainsPendingWithoutDispatcher() {
    final OutboxEvent domainRow =
        OutboxEvent.builder()
            .eventKind(EventConstant.EVENT_KIND_DOMAIN)
            .status(EventConstant.OUTBOX_STATUS_PROCESSING)
            .build();
    OutboxDispatchPhaseUtil.dispatchSingleDetached(domainRow, List.of());
    assertThat(domainRow.getStatus()).isEqualTo(EventConstant.OUTBOX_STATUS_PENDING);
    OutboxCloudEventBridgeUtil.publishIfCloudEventRow(domainRow, mock(RuntimeContext.class));
  }
}
