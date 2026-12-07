package io.github.natswarchuan.core.helper;

import io.github.natswarchuan.core.annotation.BusinessAction;
import java.util.UUID;

/**
 * Top-level controller contract interface declaring {@link BusinessAction} methods for workflow
 * unit testing.
 *
 * @author NatswarChuan
 * @version 0.1.1
 * @since 2026-12-03
 */
public interface SampleWorkflowControllerContract {

  @BusinessAction(
      targetStateField = "status",
      targetStateValue = "SUBMITTED",
      entityMethod = "stampProcessedNote")
  SampleWorkflowActionTargetFixture submitOrder(UUID id);

  @BusinessAction(targetStateField = "status", targetStateValue = "APPROVED")
  SampleWorkflowActionTargetFixture illegalDirectApprove(UUID id);

  @BusinessAction(entityMethod = "rejectDomainRule")
  SampleWorkflowActionTargetFixture failDomainRule(UUID id);
}
