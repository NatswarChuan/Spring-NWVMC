package io.github.natswarchuan.core.helper;

import io.github.natswarchuan.common.entity.BaseAuditEntity;
import io.github.natswarchuan.core.annotation.StateMachine;
import io.github.natswarchuan.exception.BusinessRuleViolationException;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.experimental.SuperBuilder;

/**
 * Top-level entity fixture for testing {@link DynamicJpaWorkflowHelper} {@code @BusinessAction}
 * state machine enforcement and {@code entityMethod} execution.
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
public class SampleWorkflowActionTargetFixture extends BaseAuditEntity {

  @StateMachine(
      initial = "DRAFT",
      transitions = {"DRAFT:SUBMITTED,CANCELLED", "SUBMITTED:APPROVED"})
  private String status;

  private String note;

  /** Domain method invoked declaratively via {@code BusinessAction#entityMethod()}. */
  public void stampProcessedNote() {
    this.note = "DOMAIN_METHOD_EXECUTED";
  }

  /** Domain method raising a custom business rule exception to verify unwrapped propagation. */
  public void rejectDomainRule() {
    throw new BusinessRuleViolationException("status", "FORBIDDEN_DOMAIN_INVARIANT");
  }
}
