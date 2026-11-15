package io.github.natswarchuan.common.util;

import io.github.natswarchuan.core.annotation.StateMachine;
import lombok.Getter;
import lombok.Setter;

/**
 * Standalone top-level test fixture declaring a {@link StateMachine} lifecycle field.
 *
 * @author NatswarChuan
 * @version 0.0.1
 * @since 2026-11-15
 */
@Getter
@Setter
public class StateMachineFixture {

  @StateMachine(
      initial = "PENDING",
      transitions = {"PENDING:CONFIRMED,CANCELLED", "CONFIRMED:PAID"},
      deletableStates = {"PENDING", "CANCELLED"})
  private String orderStatus;
}

