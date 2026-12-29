package io.github.natswarchuan.core.bridge;

import static org.assertj.core.api.Assertions.assertThat;

import io.github.natswarchuan.module.event.EntityCreatedEvent;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * Unit tests verifying ascending {@code EntityDomainEventListener#getOrder()} routing in {@link
 * EntityDomainEventRoutingBridge}.
 *
 * @author NatswarChuan
 * @version 0.1.7
 * @since 2026-12-29
 */
public class EntityDomainEventRoutingBridgeTest {

  @Test
  @DisplayName("Dispatches registered EntityDomainEventListener beans sorted by ascending order")
  public void testOrderedDomainEventRouting() {
    final List<String> orderLog = new ArrayList<>();
    final Map<String, OrderedDomainListenerStub> listeners = new LinkedHashMap<>();
    listeners.put("webhook", new OrderedDomainListenerStub(50, "webhook", orderLog));
    listeners.put("outbox", new OrderedDomainListenerStub(10, "outbox", orderLog));
    listeners.put("sse", new OrderedDomainListenerStub(30, "sse", orderLog));

    final StubEventApplicationContext ctx = new StubEventApplicationContext(listeners);
    EntityDomainEventRoutingBridge.routeEntityDomainEvent(
        ctx, new EntityCreatedEvent<>("payload", String.class, "trace-1"));

    assertThat(orderLog).containsExactly("outbox", "sse", "webhook");
  }
}
