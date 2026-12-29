package io.github.natswarchuan.module.event.util;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.common.constant.EventConstant;
import io.github.natswarchuan.core.bridge.RuntimeContext;
import io.github.natswarchuan.module.event.OutboxEvent;
import io.github.natswarchuan.module.event.dto.OutboxDispatchContextDto;
import io.github.natswarchuan.module.event.helper.TransactionalOutboxHelper;
import java.util.Collections;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.slf4j.MDC;

/**
 * Unit tests verifying Phase-2 per-row CloudEvent isolation outside DB transactions (no-dispatcher
 * failure triggers retry/backoff) and UUIDv7 MDC {@code traceId} binding on poll ticks.
 *
 * @author NatswarChuan
 * @version 0.1.8
 * @since 2026-12-29
 */
public class OutboxPhase2CloudEventIsolationTest {

  @Test
  @DisplayName("Throwing CloudEvent listener schedules exponential retry instead of marking PUBLISHED")
  public void testNoDispatcherCloudEventFailureTriggersRetry() {
    final RuntimeContext ctx = mock(RuntimeContext.class);
    doThrow(new IllegalStateException("listener boom")).when(ctx).publishEvent(any());
    final OutboxEvent event =
        OutboxEvent.builder()
            .eventKind(EventConstant.EVENT_KIND_CLOUDEVENT)
            .aggregateType("Order")
            .aggregateId("evt-1")
            .eventType("order.created")
            .status(EventConstant.OUTBOX_STATUS_PROCESSING)
            .retryCount(0)
            .payload("{}")
            .build();
    final OutboxDispatchContextDto dispatchCtx =
        OutboxDispatchContextDto.builder()
            .dispatchers(Collections.emptyList())
            .frameworkContext(ctx)
            .build();

    OutboxDispatchPhaseUtil.dispatchSingleDetached(event, dispatchCtx);

    assertThat(event.getStatus()).isEqualTo(EventConstant.OUTBOX_STATUS_PENDING);
    assertThat(event.getRetryCount()).isEqualTo(1);
    assertThat(event.getNextRetryAt()).isNotNull();
    assertThat(event.getErrorMessage()).contains("listener boom");
  }

  @Test
  @DisplayName("OutboxPollerLifecycleUtil binds UUIDv7 MDC traceId and restores prior value cleanly")
  public void testPollTickBindsAndRestoresMdc() {
    final TransactionalOutboxHelper helper = mock(TransactionalOutboxHelper.class);
    MDC.put(CommonConstant.KEY_TRACE_ID, "prior-trace");
    OutboxPollerLifecycleUtil.runSafePollTick(helper);
    verify(helper).dispatchPendingOutboxEvents(null);
    assertThat(MDC.get(CommonConstant.KEY_TRACE_ID)).isEqualTo("prior-trace");
    MDC.remove(CommonConstant.KEY_TRACE_ID);
  }
}
