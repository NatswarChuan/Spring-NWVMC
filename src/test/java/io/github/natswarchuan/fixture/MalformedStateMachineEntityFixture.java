package io.github.natswarchuan.fixture;

import io.github.natswarchuan.core.annotation.StateMachine;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import java.util.UUID;
import lombok.Getter;
import lombok.NoArgsConstructor;

/** Top-level fixture carrying a malformed {@link StateMachine} transition rule without colon. */
@Entity
@Getter
@NoArgsConstructor
public class MalformedStateMachineEntityFixture {

  @Id private UUID id;

  @StateMachine(initial = "OPEN", transitions = {"OPEN_TO_CLOSED"})
  private String status;
}
