package io.github.natswarchuan.core.bridge;

import io.github.natswarchuan.module.event.BaseEntityEvent;
import io.github.natswarchuan.module.event.listener.EntityDomainEventListener;
import java.util.List;

/**
 * Top-level ordered listener stub verifying ascending {@link EntityDomainEventListener#getOrder()}
 * dispatch inside {@link EntityDomainEventRoutingBridge}.
 *
 * @author NatswarChuan
 * @version 0.1.7
 * @since 2026-12-29
 */
public final class OrderedDomainListenerStub implements EntityDomainEventListener {

  private final int order;
  private final String label;
  private final List<String> sink;

  public OrderedDomainListenerStub(
      final int order, final String label, final List<String> sink) {
    this.order = order;
    this.label = label;
    this.sink = sink;
  }

  @Override
  public void onEntityEvent(final BaseEntityEvent<?> event) {
    sink.add(label);
  }

  @Override
  public int getOrder() {
    return order;
  }
}
