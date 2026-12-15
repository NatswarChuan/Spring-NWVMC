package io.github.natswarchuan;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.fasterxml.jackson.databind.ObjectMapper;
import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.common.constant.HttpHeaderConstant;
import io.github.natswarchuan.common.constant.ReflectionCacheConstant;
import io.github.natswarchuan.common.constant.SecurityConstant;
import io.github.natswarchuan.common.constant.StandardHttpStatus;
import io.github.natswarchuan.config.properties.ControllerToApiProperties;
import io.github.natswarchuan.config.resolver.HeaderLocaleResolver;
import io.github.natswarchuan.constant.Release013TestConstant;
import io.github.natswarchuan.core.bridge.OrderVerifyingSecurityCustomizerFixture;
import io.github.natswarchuan.core.bridge.SecurityContextHolderBridge;
import io.github.natswarchuan.core.bridge.SecurityExposurePolicyBridge;
import io.github.natswarchuan.core.bridge.SecurityFilterChainBridge;
import io.github.natswarchuan.core.bridge.TestPassthroughObjectPostProcessor;
import io.github.natswarchuan.core.helper.DeclarativeCircuitBreakerHelper;
import io.github.natswarchuan.core.proxy.dto.ProxyGuardContextDto;
import io.github.natswarchuan.core.proxy.dto.ProxyProtectedInvocationDto;
import io.github.natswarchuan.core.proxy.helper.ProxyIdempotencyGuardHelper;
import io.github.natswarchuan.core.proxy.helper.ProxyInvocationDependenciesHelper;
import io.github.natswarchuan.core.proxy.util.ControllerDtoContractUtil;
import io.github.natswarchuan.core.proxy.util.ControllerProxyTelemetryUtil;
import io.github.natswarchuan.customization.helper.SpringEcosystemCustomizerRegistryHelper;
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
import io.github.natswarchuan.module.realtime.websocket.config.WebSocketStompConfig;
import io.github.natswarchuan.module.realtime.websocket.util.WebSocketSecurityUtil;
import io.github.natswarchuan.module.security.dto.SecurityFilterChainBuildDto;
import io.github.natswarchuan.module.security.filter.JwtAuthenticationFilter;
import io.github.natswarchuan.module.security.handler.CustomAccessDeniedHandler;
import io.github.natswarchuan.module.security.handler.CustomAuthenticationEntryPoint;
import io.github.resilience4j.circuitbreaker.CircuitBreaker;
import java.lang.reflect.Method;
import java.time.Instant;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.context.ApplicationContext;
import org.springframework.context.support.GenericApplicationContext;
import org.springframework.mock.web.MockFilterChain;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.config.annotation.authentication.builders.AuthenticationManagerBuilder;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.web.FilterChainProxy;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;
import org.springframework.web.servlet.LocaleResolver;
import org.springframework.web.socket.config.annotation.WebSocketMessageBrokerConfigurer;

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

  @Test
  @DisplayName("SecurityFilterChainBridge honors configured CORS origins & 1-year HSTS")
  public void securityCorsAndHeaders_EnforceConfiguredOriginsAndOneYearHsts() throws Exception {
    final ControllerToApiProperties props = new ControllerToApiProperties();
    props.getSecurity().setCorsAllowedOriginPatterns(Release013TestConstant.ORIGIN_CONSOLE);
    final UrlBasedCorsConfigurationSource source =
        (UrlBasedCorsConfigurationSource)
            SecurityFilterChainBridge.createCorsConfigurationSource(props);
    final CorsConfiguration corsConfig =
        source.getCorsConfiguration(
            new MockHttpServletRequest(
                CommonConstant.HTTP_METHOD_GET, Release013TestConstant.PATH_WS_CONNECT));
    assertThat(corsConfig).isNotNull();
    assertThat(corsConfig.getAllowedOriginPatterns())
        .containsExactly(Release013TestConstant.ORIGIN_CONSOLE);
    assertThat(corsConfig.checkOrigin(Release013TestConstant.ORIGIN_UNTRUSTED)).isNull();

    final SecurityFilterChain chain = buildSampleSecurityFilterChain(props, source);
    final MockHttpServletRequest httpsReq =
        new MockHttpServletRequest(
            CommonConstant.HTTP_METHOD_GET, SecurityConstant.PATH_ACTUATOR_HEALTH);
    httpsReq.setSecure(true);
    final MockHttpServletResponse resp = new MockHttpServletResponse();
    new FilterChainProxy(chain).doFilter(httpsReq, resp, new MockFilterChain());
    assertThat(resp.getHeader(SecurityConstant.HEADER_STRICT_TRANSPORT_SECURITY))
        .contains(Release013TestConstant.HSTS_MAX_AGE_DIRECTIVE)
        .contains(Release013TestConstant.HSTS_INCLUDE_SUBDOMAINS);
  }

  @Test
  @DisplayName("WebSocket/STOMP fails closed without config, bridges configurer, and proxies LocaleResolver")
  public void webSocketAndLocale_FailClosedExposeWsConnectAndBridgeConfigurer() {
    assertThat(SecurityExposurePolicyBridge.resolvePublicPaths(false, true))
        .contains(SecurityConstant.PATH_WS_CONNECT_ALL)
        .doesNotContain(SecurityConstant.PATH_WS_ALL);

    final MockHttpServletRequest wsReq =
        new MockHttpServletRequest(
            CommonConstant.HTTP_METHOD_GET, Release013TestConstant.PATH_WS_CONNECT);
    assertThat(WebSocketSecurityUtil.isHandshakeAuthorized(wsReq, null, null)).isFalse();

    final WebSocketStompConfig stompConfig =
        new WebSocketStompConfig(new ControllerToApiProperties(), null);
    assertThat(stompConfig.webSocketMessageBrokerConfigurer())
        .isInstanceOf(WebSocketMessageBrokerConfigurer.class);

    assertThat(
            (LocaleResolver)
                HeaderLocaleResolver.createProxy(
                    new HeaderLocaleResolver(new ControllerToApiProperties())))
        .isInstanceOf(LocaleResolver.class);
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

  /** Builds a real SecurityFilterChain verifying reflective OWASP HSTS header output. */
  public SecurityFilterChain buildSampleSecurityFilterChain(
      final ControllerToApiProperties props, final UrlBasedCorsConfigurationSource source)
      throws Exception {
    final AuthenticationManagerBuilder authBuilder =
        new AuthenticationManagerBuilder(new TestPassthroughObjectPostProcessor());
    try (GenericApplicationContext ctx = new GenericApplicationContext()) {
      ctx.registerBean(ControllerToApiProperties.class, () -> props);
      ctx.refresh();
      final Map<Class<?>, Object> shared = new HashMap<>();
      shared.put(ApplicationContext.class, ctx);
      final HttpSecurity http =
          new HttpSecurity(new TestPassthroughObjectPostProcessor(), authBuilder, shared);
      final ObjectMapper mapper = new ObjectMapper();
      final SpringEcosystemCustomizerRegistryHelper registry =
          new SpringEcosystemCustomizerRegistryHelper(
              List.of(),
              List.of(),
              List.of(new OrderVerifyingSecurityCustomizerFixture()),
              List.of(),
              List.of(),
              List.of(),
              List.of());
      final JwtAuthenticationFilter jwtFilter = new JwtAuthenticationFilter(null, null, registry);
      return (SecurityFilterChain)
          SecurityFilterChainBridge.buildSecurityFilterChain(
              http,
              SecurityFilterChainBuildDto.builder()
                  .corsConfigurationSource(source)
                  .jwtAuthenticationFilter(jwtFilter)
                  .authenticationEntryPoint(new CustomAuthenticationEntryPoint(mapper))
                  .accessDeniedHandler(new CustomAccessDeniedHandler(mapper))
                  .build());
    }
  }
}
