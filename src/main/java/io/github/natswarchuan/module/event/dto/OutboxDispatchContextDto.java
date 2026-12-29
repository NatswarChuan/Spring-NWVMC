package io.github.natswarchuan.module.event.dto;

import io.github.natswarchuan.core.bridge.RuntimeContext;
import io.github.natswarchuan.module.event.provider.OutboxEventDispatcherProvider;
import java.util.List;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

/**
 * Immutable context bundling external outbox dispatchers and {@link RuntimeContext} for Phase-2
 * delivery executed strictly outside active database transactions.
 *
 * @author NatswarChuan
 * @version 0.1.8
 * @since 2026-12-29
 */
@Getter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class OutboxDispatchContextDto {

  /** Registered external outbox dispatcher providers. */
  private List<OutboxEventDispatcherProvider> dispatchers;

  /** Host runtime context used to publish CloudEvents outside database transactions. */
  private RuntimeContext frameworkContext;
}
