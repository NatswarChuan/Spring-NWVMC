package io.github.natswarchuan.core.helper;

import io.github.natswarchuan.core.annotation.AutoCode;
import io.github.natswarchuan.core.annotation.StateMachine;
import io.github.natswarchuan.core.annotation.UniqueField;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.experimental.SuperBuilder;

/**
 * Top-level subclass entity fixture with inherited domain fields, {@link AutoCode}, {@link
 * StateMachine}, and {@link UniqueField} for clone testing.
 *
 * @author NatswarChuan
 * @version 0.1.1
 * @since 2026-12-03
 */
@Getter
@Setter
@SuperBuilder(toBuilder = true)
@NoArgsConstructor
@AllArgsConstructor
public class SampleChildCloneEntityFixture extends SampleParentCloneEntityFixture {

  @AutoCode(prefix = "CLN-")
  private String documentCode;

  @UniqueField private String externalSku;

  @StateMachine(
      initial = "DRAFT",
      transitions = {"DRAFT:PUBLISHED"})
  private String lifecycleState;
}
