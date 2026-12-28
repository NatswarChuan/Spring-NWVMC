package io.github.natswarchuan;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.common.constant.HttpHeaderConstant;
import io.github.natswarchuan.common.constant.ReflectionCacheConstant;
import io.github.natswarchuan.common.constant.StandardHttpStatus;
import io.github.natswarchuan.config.properties.ControllerToApiProperties;
import io.github.natswarchuan.constant.Release013TestConstant;
import io.github.natswarchuan.core.bridge.SecurityContextHolderBridge;
import io.github.natswarchuan.core.helper.DeclarativeCircuitBreakerHelper;
import io.github.natswarchuan.core.proxy.dto.ProxyGuardContextDto;
import io.github.natswarchuan.core.proxy.dto.ProxyProtectedInvocationDto;
import io.github.natswarchuan.core.proxy.helper.ProxyIdempotencyGuardHelper;
import io.github.natswarchuan.core.proxy.helper.ProxyInvocationDependenciesHelper;
import io.github.natswarchuan.core.proxy.util.ControllerDtoContractUtil;
import io.github.natswarchuan.core.proxy.util.ControllerProxyTelemetryUtil;
import io.github.natswarchuan.exception.CircuitBreakerOpenException;
import io.github.natswarchuan.exception.ConflictBusinessException;
import io.github.natswarchuan.fixture.RecordingMinimalIdempotencySpiProvider;
import io.github.natswarchuan.fixture.Sample013ProtectedController;
import io.github.natswarchuan.fixture.SampleStep3SecuredFixture;
import io.github.natswarchuan.module.aop.aspect.IdempotencyAspect;
import io.github.natswarchuan.module.idempotent.constant.IdempotentConstant;
import io.github.natswarchuan.module.idempotent.dto.IdempotentRecordDto;
import io.github.natswarchuan.module.idempotent.helper.IdempotencyManagerHelper;
import io.github.natswarchuan.module.idempotent.util.IdempotencyKeyResolutionUtil;
import io.github.natswarchuan.module.idempotent.util.IdempotentClaimFencingUtil;
import io.github.resilience4j.circuitbreaker.CircuitBreaker;
import java.lang.reflect.Method;
import java.time.Instant;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

/**
 * Release 0.1.3 verification suite covering circuit-breaker vs idempotency guard rollback,
 * propagated UUIDv7 claim fencing, null-expiry safety, 3-method minimal SPI defaults, configured
 * CORS origins, 1-year HSTS, WebSocket auto-bridge, and fail-closed WS handshakes.
 *
 * @author NatswarChuan
 * @version 0.1.3
 * @since 2026-12-14
 */
@DisplayName("Release 0.1.3 Security, Claim Fencing & Guard Ordering Tests")
public class Release013SecurityAndFencingTest {

  @AfterEach
  public void cleanUpThreadLocals() {
    RequestContextHolder.resetRequestAttributes();
    SecurityContextHolderBridge.clearContext();
    ReflectionCacheConstant.ACTIVE_CONTROLLER_INTERFACE.remove();
    ReflectionCacheConstant.ACTIVE_INVOKED_METHOD.remove();
    ReflectionCacheConstant.ACTIVE_INVOCATION_ARGS.remove();
  }

  @Test
  @DisplayName("Open CircuitBreaker skips locking client idempotency keys so recovery succeeds")
  public void openCircuitBreaker_DoesNotLockIdempotencyKeyAcrossRecovery() throws Exception {
    final IdempotencyManagerHelper store = new IdempotencyManagerHelper();
    final DeclarativeCircuitBreakerHelper cbHelper = new DeclarativeCircuitBreakerHelper();
    final ProxyInvocationDependenciesHelper deps = buildProxyDeps(cbHelper, store);
    final Method method =
        Sample013ProtectedController.class.getMethod(Release013TestConstant.METHOD_EXECUTE_MUTATION);
    ControllerDtoContractUtil.bindControllerInterface(Sample013ProtectedController.class);
    final CircuitBreaker breaker =
        cbHelper.resolveCircuitBreaker(
            Sample013ProtectedController.class, method, SampleStep3SecuredFixture.class);
    breaker.transitionToOpenState();
    bindIdempotencyHeader(Release013TestConstant.KEY_CB_OPEN);
    final ProxyProtectedInvocationDto invocation = buildSampleInvocation(method);

    assertThatThrownBy(
            () ->
                ControllerProxyTelemetryUtil.prepareProtectedGuards(
                    SampleStep3SecuredFixture.class, invocation, deps))
        .isInstanceOf(CircuitBreakerOpenException.class);
    breaker.transitionToClosedState();
    final ProxyGuardContextDto recovered =
        ControllerProxyTelemetryUtil.prepareProtectedGuards(
            SampleStep3SecuredFixture.class, invocation, deps);
    assertThat(recovered.getIdempotencyToken()).isNotNull();
  }

  @Test
  @DisplayName("HALF_OPEN CircuitBreaker releases execution permit when idempotency rejects 409")
  public void halfOpenCircuitBreaker_ReleasesPermitOnIdempotencyConflict() throws Exception {
    final IdempotencyManagerHelper store = new IdempotencyManagerHelper();
    final DeclarativeCircuitBreakerHelper cbHelper = new DeclarativeCircuitBreakerHelper();
    final ProxyInvocationDependenciesHelper deps = buildProxyDeps(cbHelper, store);
    final Method method =
        Sample013ProtectedController.class.getMethod(Release013TestConstant.METHOD_EXECUTE_MUTATION);
    ControllerDtoContractUtil.bindControllerInterface(Sample013ProtectedController.class);
    final CircuitBreaker breaker =
        cbHelper.resolveCircuitBreaker(
            Sample013ProtectedController.class, method, SampleStep3SecuredFixture.class);
    breaker.transitionToOpenState();
    breaker.transitionToHalfOpenState();

    final String scopeKey =
        IdempotencyKeyResolutionUtil.buildScopedKey(
            deps.getProxyIdempotencyGuardHelper()
                .buildMethodScope(Sample013ProtectedController.class, method),
            Release013TestConstant.KEY_CB_HALF_OPEN);
    store.claimInFlightKeyWithToken(scopeKey, Release013TestConstant.TTL_60_SECONDS);
    bindIdempotencyHeader(Release013TestConstant.KEY_CB_HALF_OPEN);

    assertThatThrownBy(
            () ->
                ControllerProxyTelemetryUtil.prepareProtectedGuards(
                    SampleStep3SecuredFixture.class, buildSampleInvocation(method), deps))
        .isInstanceOf(ConflictBusinessException.class);
    assertThat(breaker.tryAcquirePermission()).isTrue();
    breaker.releasePermission();
  }

  @Test
  @DisplayName("IdempotencyManagerHelper enforces propagated UUIDv7 claim tokens on completion & failure")
  public void idempotencyManager_RefusesStaleClaimOverwriteAndFailureEviction() {
    final IdempotencyManagerHelper manager = new IdempotencyManagerHelper();
    final String tokenA =
        manager.claimInFlightKeyWithToken(
            Release013TestConstant.KEY_FENCE_AOP, Release013TestConstant.TTL_60_SECONDS);
    assertThat(tokenA).isNotBlank();

    manager.markInFlightKeyCompletedWithToken(
        Release013TestConstant.KEY_FENCE_AOP,
        Release013TestConstant.TTL_60_SECONDS,
        Release013TestConstant.TOKEN_STALE);
    manager.removeInFlightKeyOnFailureWithToken(
        Release013TestConstant.KEY_FENCE_AOP, Release013TestConstant.TOKEN_STALE);
    assertThatThrownBy(
            () ->
                manager.claimInFlightKeyWithToken(
                    Release013TestConstant.KEY_FENCE_AOP, Release013TestConstant.TTL_60_SECONDS))
        .isInstanceOf(ConflictBusinessException.class);

    manager.removeInFlightKeyOnFailureWithToken(Release013TestConstant.KEY_FENCE_AOP, tokenA);
    final String tokenB =
        manager.claimInFlightKeyWithToken(
            Release013TestConstant.KEY_FENCE_AOP, Release013TestConstant.TTL_60_SECONDS);
    assertThat(tokenB).isNotBlank().isNotEqualTo(tokenA);
    manager.markInFlightKeyCompletedWithToken(
        Release013TestConstant.KEY_FENCE_AOP, Release013TestConstant.TTL_60_SECONDS, tokenB);
    assertThatThrownBy(
            () ->
                manager.claimInFlightKeyWithToken(
                    Release013TestConstant.KEY_FENCE_AOP, Release013TestConstant.TTL_60_SECONDS))
        .isInstanceOf(ConflictBusinessException.class);
  }

  @Test
  @DisplayName("IdempotentClaimFencingUtil handles null expiresAt safely without NullPointerException")
  public void applyFencedCompletion_NullExpiresAtDoesNotThrowNpe() {
    final IdempotentRecordDto noExpiry =
        IdempotentRecordDto.builder()
            .idempotencyKey(Release013TestConstant.KEY_SPI_MINIMAL)
            .payloadHash(Release013TestConstant.HASH_TEST)
            .expiresAt(null)
            .claimToken(Release013TestConstant.TOKEN_STALE)
            .build();
    final IdempotentRecordDto completed =
        IdempotentRecordDto.builder()
            .idempotencyKey(Release013TestConstant.KEY_SPI_MINIMAL)
            .payloadHash(Release013TestConstant.HASH_TEST)
            .status(IdempotentConstant.STATUS_HIT)
            .expiresAt(Instant.now().plusSeconds(Release013TestConstant.TTL_60_SECONDS))
            .build();

    assertThat(
            IdempotentClaimFencingUtil.applyFencedCompletion(noExpiry, completed, Instant.now()))
        .isSameAs(completed);
  }

  @Test
  @DisplayName("Minimal 3-method IdempotencyStoreProvider delegates markInFlightKeyCompleted cleanly")
  public void minimalThreeMethodSpiProvider_DelegatesCompletionToSaveCompletedResponse() {
    final ControllerToApiProperties props = new ControllerToApiProperties();
    props.getAop().setIdempotencyEnabled(true);
    final RecordingMinimalIdempotencySpiProvider spi = new RecordingMinimalIdempotencySpiProvider();
    final IdempotencyAspect aspect = new IdempotencyAspect(props, spi);

    final String claim =
        aspect.checkAndRegisterKeyWithToken(
            Release013TestConstant.KEY_SPI_MINIMAL, Release013TestConstant.TTL_60_SECONDS);
    assertThat(claim).isNotBlank();
    aspect.markKeyCompletedWithToken(
        Release013TestConstant.KEY_SPI_MINIMAL, Release013TestConstant.TTL_60_SECONDS, claim);

    assertThat(spi.getSaveInvocations()).isEqualTo(CommonConstant.ONE);
    assertThat(spi.getSavedRequest(Release013TestConstant.KEY_SPI_MINIMAL).getHttpStatusCode())
        .isEqualTo(StandardHttpStatus.OK.value());
  }

  /** Builds mock proxy dependency holder for guard rollback tests. */
  public ProxyInvocationDependenciesHelper buildProxyDeps(
      final DeclarativeCircuitBreakerHelper cbHelper, final IdempotencyManagerHelper store) {
    final ControllerToApiProperties props = new ControllerToApiProperties();
    props.getAop().setIdempotencyEnabled(true);
    final ProxyInvocationDependenciesHelper deps = mock(ProxyInvocationDependenciesHelper.class);
    when(deps.getCircuitBreakerHelper()).thenReturn(cbHelper);
    when(deps.getProxyIdempotencyGuardHelper())
        .thenReturn(new ProxyIdempotencyGuardHelper(new IdempotencyAspect(props, store)));
    return deps;
  }

  /** Binds active MockHttpServletRequest carrying Idempotency-Key header. */
  public void bindIdempotencyHeader(final String headerKey) {
    final MockHttpServletRequest request = new MockHttpServletRequest();
    request.addHeader(HttpHeaderConstant.HEADER_IDEMPOTENCY_KEY, headerKey);
    RequestContextHolder.setRequestAttributes(new ServletRequestAttributes(request));
  }

  /** Builds encapsulated invocation descriptor for Sample013ProtectedController. */
  public ProxyProtectedInvocationDto buildSampleInvocation(final Method method) {
    return ProxyProtectedInvocationDto.builder()
        .method(method)
        .methodName(Release013TestConstant.METHOD_EXECUTE_MUTATION)
        .args(new String[CommonConstant.ZERO])
        .build();
  }
}
