package io.github.natswarchuan.core.helper;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import io.github.natswarchuan.common.util.UuidUtil;
import io.github.natswarchuan.exception.BusinessRuleViolationException;
import jakarta.persistence.EntityManager;
import java.lang.reflect.Method;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * Unit tests verifying {@link DynamicJpaWorkflowHelper} enforces {@code @StateMachine} transitions
 * and executes {@code BusinessAction#entityMethod()} declaratively.
 *
 * @author NatswarChuan
 * @version 0.1.1
 * @since 2026-12-03
 */
public class DynamicJpaWorkflowHelperTest {

  private EntityManager entityManager;
  private DynamicJpaExecutionHelper jpaExecutionHelper;
  private DynamicJpaWorkflowHelper workflowHelper;

  @BeforeEach
  public void setUp() {
    entityManager = mock(EntityManager.class);
    jpaExecutionHelper = mock(DynamicJpaExecutionHelper.class);
    final EntityBusinessRuleEngineHelper ruleEngineHelper =
        new EntityBusinessRuleEngineHelper(
            jpaExecutionHelper, new EntityAutoFieldAndStateHelper(null), null);
    workflowHelper =
        new DynamicJpaWorkflowHelper(entityManager, jpaExecutionHelper, ruleEngineHelper);
  }

  @Test
  @DisplayName("executeDeclarativeBusinessAction enforces StateMachine and invokes entityMethod")
  public void executeDeclarativeBusinessAction_ValidTransition_RunsEntityMethod()
      throws NoSuchMethodException {
    final UUID id = UuidUtil.generateUuidV7();
    final SampleWorkflowActionTargetFixture entity =
        SampleWorkflowActionTargetFixture.builder().id(id).status("DRAFT").build();
    when(jpaExecutionHelper.findByIdWithEagerRelations(
            SampleWorkflowActionTargetFixture.class, id))
        .thenReturn(Optional.of(entity));
    when(entityManager.merge(any())).thenReturn(entity);

    final Method submitMethod =
        SampleWorkflowControllerContract.class.getMethod("submitOrder", UUID.class);
    final SampleWorkflowActionTargetFixture result =
        workflowHelper.executeDeclarativeBusinessAction(
            SampleWorkflowActionTargetFixture.class, submitMethod, new UUID[] {id});

    assertThat(result.getStatus()).isEqualTo("SUBMITTED");
    assertThat(result.getNote()).isEqualTo("DOMAIN_METHOD_EXECUTED");
  }

  @Test
  @DisplayName("executeDeclarativeBusinessAction blocks illegal StateMachine jumps and preserves BusinessRuleViolationException")
  public void executeDeclarativeBusinessAction_IllegalJumpOrDomainError_ThrowsBusinessException()
      throws NoSuchMethodException {
    final UUID id = UuidUtil.generateUuidV7();
    final SampleWorkflowActionTargetFixture entity =
        SampleWorkflowActionTargetFixture.builder().id(id).status("DRAFT").build();
    when(jpaExecutionHelper.findByIdWithEagerRelations(
            SampleWorkflowActionTargetFixture.class, id))
        .thenReturn(Optional.of(entity));

    final Method illegalMethod =
        SampleWorkflowControllerContract.class.getMethod("illegalDirectApprove", UUID.class);
    assertThatThrownBy(
            () ->
                workflowHelper.executeDeclarativeBusinessAction(
                    SampleWorkflowActionTargetFixture.class, illegalMethod, new UUID[] {id}))
        .isInstanceOf(BusinessRuleViolationException.class);

    final Method failingDomainMethod =
        SampleWorkflowControllerContract.class.getMethod("failDomainRule", UUID.class);
    assertThatThrownBy(
            () ->
                workflowHelper.executeDeclarativeBusinessAction(
                    SampleWorkflowActionTargetFixture.class, failingDomainMethod, new UUID[] {id}))
        .isInstanceOf(BusinessRuleViolationException.class);
  }
}
