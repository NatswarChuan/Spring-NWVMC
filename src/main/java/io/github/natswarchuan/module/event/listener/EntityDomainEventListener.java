package io.github.natswarchuan.module.event.listener;

import io.github.natswarchuan.module.event.BaseEntityEvent;

/**
 * Pluggable pure-Java SPI for domain entity lifecycle event listeners discovered and invoked in
 * ascending order by {@code EntityDomainEventRoutingBridge}.
 *
 * @author NatswarChuan
 * @version 0.1.7
 * @since 2026-12-29
 */
public interface EntityDomainEventListener {

  /**
   * Handles a committed or active-transaction domain entity lifecycle event.
   *
   * @param event lifecycle domain event
   */
  default void onEntityEvent(final BaseEntityEvent<?> event) {
    // Subtypes override to react to domain lifecycle events.
  }

  /**
   * Determines invocation ordering (lower value executes earlier).
   *
   * @return listener order value
   */
  default int getOrder() {
    return 100;
  }
}
