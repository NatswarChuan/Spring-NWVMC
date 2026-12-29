package io.github.natswarchuan;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;

import io.github.natswarchuan.autoconfigure.SampleAotEntity;
import io.github.natswarchuan.common.constant.ErrorConstant;
import io.github.natswarchuan.common.helper.MessageHelper;
import io.github.natswarchuan.common.util.AopTargetProxyabilityValidatorUtil;
import io.github.natswarchuan.common.util.AutoResolverTargetGuardUtil;
import io.github.natswarchuan.common.util.EntityFailFastValidatorUtil;
import io.github.natswarchuan.common.util.EntityStateMachineUtil;
import io.github.natswarchuan.common.util.OriginPatternUtil;
import io.github.natswarchuan.common.util.StringDistanceUtil;
import io.github.natswarchuan.config.properties.ControllerToApiProperties;
import io.github.natswarchuan.core.bridge.FrameworkConstructorResolverBridge;
import io.github.natswarchuan.core.bridge.RuntimeContext;
import io.github.natswarchuan.core.controller.CustomContainerErrorController;
import io.github.natswarchuan.core.customsql.helper.CustomSqlExecutionHelper;
import io.github.natswarchuan.filter.RateLimitingFilter;
import java.lang.reflect.Constructor;
import io.github.natswarchuan.core.helper.DynamicJpaExecutionHelper;
import io.github.natswarchuan.core.helper.DynamicJpaWorkflowHelper;
import io.github.natswarchuan.core.helper.EntityBusinessRuleEngineHelper;
import io.github.natswarchuan.exception.ConflictBusinessException;
import io.github.natswarchuan.exception.EntityResolutionException;
import io.github.natswarchuan.exception.InvalidConfigurationException;
import io.github.natswarchuan.exception.InvalidParameterException;
import io.github.natswarchuan.exception.handler.GlobalExceptionHandler;
import io.github.natswarchuan.exception.util.ResponseStatusExceptionDispatchUtil;
import io.github.natswarchuan.fixture.FinalAopTargetFixture;
import io.github.natswarchuan.fixture.MalformedStateMachineEntityFixture;
import io.github.natswarchuan.fixture.NonFinalAopMethodFixture;
import io.github.natswarchuan.module.graphql.util.GraphQLOperationArgsUtil;
import io.github.natswarchuan.module.aop.aspect.IdempotencyAspect;
import io.github.natswarchuan.module.storage.util.StorageHttpClientUtil;
import jakarta.persistence.EntityManager;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.server.ResponseStatusException;

/**
 * Verification tests covering all {@code 0.1.4} DX, security, validation, and zero-lock-in escape
 * hatch upgrades without inner or anonymous classes.
 *
 * @author NatswarChuan
 * @version 0.1.4
 * @since 2026-12-21
 */
class Release014DxAndSecurityTest {

  @Test
  @DisplayName("IdempotencyAspect throws in-flight and completed conflict codes with dynamic header name")
  void idempotencyAspectUsesDynamicHeaderAndConflictCode() {
    final ControllerToApiProperties props = new ControllerToApiProperties();
    final IdempotencyAspect aspect = new IdempotencyAspect(props);
    final String claimToken =
        aspect.checkAndRegisterKeyWithToken("rel014-key", 60L, "X-Custom-Idem");

    assertThatThrownBy(
            () -> aspect.checkAndRegisterKeyWithToken("rel014-key", 60L, "X-Custom-Idem"))
        .isInstanceOf(ConflictBusinessException.class)
        .satisfies(
            ex -> {
              final ConflictBusinessException conflict = (ConflictBusinessException) ex;
              assertThat(conflict.getErrorCode())
                  .isEqualTo(ErrorConstant.ERR_CONCURRENT_IDEMPOTENT_IN_FLIGHT);
              assertThat(conflict.getConflictField()).isEqualTo("X-Custom-Idem");
            });

    aspect.markKeyCompletedWithToken("rel014-key", 60L, claimToken);

    assertThatThrownBy(
            () -> aspect.checkAndRegisterKeyWithToken("rel014-key", 60L, "X-Custom-Idem"))
        .isInstanceOf(ConflictBusinessException.class)
        .satisfies(
            ex -> {
              final ConflictBusinessException conflict = (ConflictBusinessException) ex;
              assertThat(conflict.getErrorCode()).isEqualTo(ErrorConstant.ERR_IDEMPOTENCY_CONFLICT);
              assertThat(conflict.getConflictField()).isEqualTo("X-Custom-Idem");
            });
  }

  @Test
  @DisplayName("ResponseStatusExceptionDispatchUtil preserves 404 and 409 status codes")
  void responseStatusExceptionDispatchPreservesHttpStatus() {
    final GlobalExceptionHandler handler = new GlobalExceptionHandler(new MessageHelper());
    final Object notFoundResp =
        ResponseStatusExceptionDispatchUtil.dispatchResponseStatusException(
            handler, new ResponseStatusException(HttpStatus.NOT_FOUND, "Missing entity"));
    assertThat(notFoundResp).isInstanceOf(ResponseEntity.class);
    assertThat(((ResponseEntity<?>) notFoundResp).getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);

    final Object conflictResp =
        handler.handleAnyException(new ResponseStatusException(HttpStatus.CONFLICT, "Version clash"));
    assertThat(conflictResp).isInstanceOf(ResponseEntity.class);
    assertThat(((ResponseEntity<?>) conflictResp).getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
  }

  @Test
  @DisplayName("EntityFailFastValidatorUtil rejects malformed @StateMachine transition rules")
  void stateMachineValidatorRejectsMissingColonSyntax() {
    assertThat(EntityStateMachineUtil.isValidTransitionRuleSyntax("OPEN:PAID,CANCELLED")).isTrue();
    assertThat(EntityStateMachineUtil.isValidTransitionRuleSyntax("OPEN_TO_CLOSED")).isFalse();
    assertThat(EntityStateMachineUtil.isValidTransitionRuleSyntax(":PAID")).isFalse();
    assertThat(EntityStateMachineUtil.isValidTransitionRuleSyntax("OPEN:")).isFalse();

    assertThatThrownBy(
            () ->
                EntityFailFastValidatorUtil.validateEntityAnnotations(
                    MalformedStateMachineEntityFixture.class))
        .isInstanceOf(InvalidConfigurationException.class)
        .hasMessageContaining("OPEN_TO_CLOSED");
  }

  @Test
  @DisplayName("AopTargetProxyabilityValidatorUtil rejects final class and final AOP method")
  void aopProxyabilityValidatorEnforcesNonFinalTargets() {
    assertThatThrownBy(
            () ->
                AopTargetProxyabilityValidatorUtil.assertProxyableAopTarget(
                    FinalAopTargetFixture.class))
        .isInstanceOf(InvalidConfigurationException.class);

    assertThatThrownBy(
            () ->
                AopTargetProxyabilityValidatorUtil.assertProxyableAopTarget(
                    NonFinalAopMethodFixture.class))
        .isInstanceOf(InvalidConfigurationException.class)
        .hasMessageContaining("lockedOperation");

    assertThatCode(
            () ->
                AopTargetProxyabilityValidatorUtil.assertProxyableAopTarget(SampleAotEntity.class))
        .doesNotThrowAnyException();
  }

  @Test
  @DisplayName("AutoResolverTargetGuardUtil enforces strict -parameters fail-fast toggle")
  void missingParametersFlagToggleWorks() {
    assertThatCode(() -> AutoResolverTargetGuardUtil.handleMissingParametersFlag("arg0", false))
        .doesNotThrowAnyException();
    assertThatThrownBy(
            () -> AutoResolverTargetGuardUtil.handleMissingParametersFlag("arg0", true))
        .isInstanceOf(InvalidConfigurationException.class)
        .hasMessageContaining("-parameters");
    assertThatCode(
            () -> AutoResolverTargetGuardUtil.handleMissingParametersFlag("orderId", true))
        .doesNotThrowAnyException();
  }

  @Test
  @DisplayName("EntityResolutionException appends @EntityScan hint when metamodel is empty")
  void entityResolutionExceptionIncludesEmptyMetamodelHint() {
    final EntityResolutionException emptyEx =
        new EntityResolutionException("OrderController", List.of());
    assertThat(emptyEx.getMessage()).contains("@EntityScan");
  }

  @Test
  @DisplayName("StorageHttpClientUtil strips presigned S3 query credentials before logging")
  void storageHttpClientStripsPresignedQueryParams() {
    final String signedUrl =
        "https://bucket.s3.amazonaws.com/key.pdf?X-Amz-Signature=deadbeef&X-Amz-Credential=secret";
    assertThat(StorageHttpClientUtil.stripUrlQueryForLog(signedUrl))
        .isEqualTo("https://bucket.s3.amazonaws.com/key.pdf")
        .doesNotContain("deadbeef")
        .doesNotContain("secret");
  }

  @Test
  @DisplayName("Workflow helper rejects null IDs and utility helpers behave cleanly")
  void workflowNullIdAndUtilityGuards() {
    final DynamicJpaWorkflowHelper helper =
        new DynamicJpaWorkflowHelper(
            mock(EntityManager.class),
            mock(DynamicJpaExecutionHelper.class),
            mock(EntityBusinessRuleEngineHelper.class));
    assertThatThrownBy(() -> helper.executeStateTransition(SampleAotEntity.class, null, "ACTIVE"))
        .isInstanceOf(InvalidParameterException.class);
    assertThat(new CustomContainerErrorController().resolveHttpStatus(null).value()).isEqualTo(500);
    assertThat(OriginPatternUtil.splitOriginsCsv("https://a.io, , https://b.io"))
        .containsExactly("https://a.io", "https://b.io");
    assertThat(StringDistanceUtil.computeLevenshteinDistance(null, "abc")).isEqualTo(3);
    assertThat(StringDistanceUtil.computeLevenshteinDistance(null, null)).isEqualTo(0);
    assertThat(GraphQLOperationArgsUtil.buildListQueryFromArgs("").getSortField()).isEqualTo("id");
    assertThat(GraphQLOperationArgsUtil.buildListQueryFromArgs("").getSortDirection())
        .isEqualTo("asc");
  }

  @Test
  @DisplayName("FrameworkConstructorResolverBridge selects widest injectable DI constructor for AOT")
  void constructorResolverSelectsSinglePrimaryDiConstructor() {
    final Constructor<?>[] sqlCtors =
        FrameworkConstructorResolverBridge.selectCandidateConstructors(
            CustomSqlExecutionHelper.class);
    assertThat(sqlCtors).hasSize(1);
    assertThat(sqlCtors[0].getParameterCount()).isEqualTo(5);

    final Constructor<?>[] rateCtors =
        FrameworkConstructorResolverBridge.selectCandidateConstructors(RateLimitingFilter.class);
    assertThat(rateCtors).hasSize(1);
    assertThat(rateCtors[0].getParameterCount()).isEqualTo(4);
    assertThat(rateCtors[0].getParameterTypes()[1]).isEqualTo(ControllerToApiProperties.class);
    assertThat(rateCtors[0].getParameterTypes()[2]).isEqualTo(MessageHelper.class);
    assertThat(rateCtors[0].getParameterTypes()[3]).isEqualTo(RuntimeContext.class);

    final Constructor<?>[] msgCtors =
        FrameworkConstructorResolverBridge.selectCandidateConstructors(MessageHelper.class);
    assertThat(msgCtors).hasSize(1);
    assertThat(msgCtors[0].getParameterCount()).isEqualTo(1);
    assertThat(msgCtors[0].getParameterTypes()[0]).isEqualTo(RuntimeContext.class);

    assertThat(FrameworkConstructorResolverBridge.selectCandidateConstructors(String.class))
        .isNull();
  }
}
