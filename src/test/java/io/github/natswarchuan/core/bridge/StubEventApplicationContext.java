package io.github.natswarchuan.core.bridge;

import java.util.Map;

/**
 * Top-level stub exposing {@code getBeansOfType(Class)} for {@link
 * EntityDomainEventRoutingBridgeTest}.
 *
 * @author NatswarChuan
 * @version 0.1.7
 * @since 2026-12-29
 */
public final class StubEventApplicationContext {

  private final Map<String, ?> beans;

  public StubEventApplicationContext(final Map<String, ?> beans) {
    this.beans = beans;
  }

  public <T> Map<String, ?> getBeansOfType(final Class<T> type) {
    return beans;
  }
}
