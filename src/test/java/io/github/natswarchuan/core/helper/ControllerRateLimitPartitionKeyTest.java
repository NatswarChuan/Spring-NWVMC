package io.github.natswarchuan.core.helper;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import io.github.natswarchuan.common.constant.RateLimitConstant;
import io.github.natswarchuan.core.bridge.SecurityContextHolderBridge;
import io.github.natswarchuan.exception.RateLimitExceededException;
import io.github.natswarchuan.module.metrics.helper.DynamicEntityMetricsHelper;
import io.github.natswarchuan.module.security.context.TenantContextHolder;
import java.lang.reflect.Method;
import java.util.List;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

/**
 * Unit tests verifying {@link ControllerRateLimitEvaluatorHelper} partition resolution across IP,
 * tenant, SpEL argument expressions, HTTP header/query fallbacks, and static partition keys.
 *
 * @author NatswarChuan
 * @version 0.0.3
 * @since 2026-11-15
 */
public class ControllerRateLimitPartitionKeyTest {

  private DeclarativeRateLimiterHelper rateLimiterHelper;
  private ControllerRateLimitEvaluatorHelper evaluatorHelper;

  @BeforeEach
  public void setUp() {
    this.rateLimiterHelper = mock(DeclarativeRateLimiterHelper.class);
    final DynamicEntityMetricsHelper metricsHelper = mock(DynamicEntityMetricsHelper.class);
    this.evaluatorHelper = new ControllerRateLimitEvaluatorHelper(rateLimiterHelper, metricsHelper);
  }

  @AfterEach
  public void tearDown() {
    RequestContextHolder.resetRequestAttributes();
    TenantContextHolder.clear();
    SecurityContextHolderBridge.clearContext();
  }

  @Test
  @DisplayName("Resolves IP, clientIp, tenant, SpEL arg, HTTP header/param fallback, and static key")
  public void resolvePartitionKey_AllPartitionModes_ResolvesAccurately()
      throws NoSuchMethodException {
    final MockHttpServletRequest request = new MockHttpServletRequest();
    request.setRemoteAddr("192.168.10.25");
    request.addHeader("tenantCode", "header-tenant");
    RequestContextHolder.setRequestAttributes(new ServletRequestAttributes(request));
    TenantContextHolder.setTenantId("tenant-acme");
    SecurityContextHolderBridge.setAuthentication("alice@company.com", null, List.of("ROLE_USER"));

    final Method spelMethod =
        SamplePartitionedRateLimitController.class.getMethod("spelLimited", String.class);

    assertThat(this.evaluatorHelper.resolvePartitionKey("IP", spelMethod, new Object[] {"a"}))
        .isEqualTo("192.168.10.25");
    assertThat(this.evaluatorHelper.resolvePartitionKey("clientIp", spelMethod, new Object[] {"a"}))
        .isEqualTo("192.168.10.25");
    assertThat(this.evaluatorHelper.resolvePartitionKey("tenant", spelMethod, new Object[] {"a"}))
        .isEqualTo("tenant-acme");
    assertThat(
            this.evaluatorHelper.resolvePartitionKey(
                "#tenantCode", spelMethod, new Object[] {"arg-tenant"}))
        .isEqualTo("arg-tenant");
    assertThat(
            this.evaluatorHelper.resolvePartitionKey("#tenantCode", spelMethod, new Object[] {null}))
        .isEqualTo("header-tenant");
    assertThat(
            this.evaluatorHelper.resolvePartitionKey(
                "partner-global-bucket", spelMethod, new Object[] {"a"}))
        .isEqualTo("partner-global-bucket");
  }

  @Test
  @DisplayName("Falls back to query parameter for #key and passes resolved key to rate limiter")
  public void evaluateRateLimit_QueryParamFallback_ConsumesQuota() throws NoSuchMethodException {
    final MockHttpServletRequest request = new MockHttpServletRequest();
    request.setParameter("tenantCode", "query-tenant");
    final MockHttpServletResponse response = new MockHttpServletResponse();
    RequestContextHolder.setRequestAttributes(new ServletRequestAttributes(request, response));
    SecurityContextHolderBridge.setAuthentication("alice@company.com", null, List.of("ROLE_USER"));

    final Method spelMethod =
        SamplePartitionedRateLimitController.class.getMethod("spelLimited", String.class);
    final String expectedBucket =
        SamplePartitionedRateLimitController.class.getName() + ":spelLimited:query-tenant";
    when(this.rateLimiterHelper.checkAndConsume(expectedBucket, 5, 60)).thenReturn(4);

    this.evaluatorHelper.evaluateRateLimit(
        SamplePartitionedRateLimitController.class, spelMethod, new Object[] {null});

    verify(this.rateLimiterHelper).checkAndConsume(expectedBucket, 5, 60);
    assertThat(response.getHeader(RateLimitConstant.HEADER_RATE_LIMIT_REMAINING)).isEqualTo("4");
    assertThat(response.getHeader(RateLimitConstant.HEADER_RATE_LIMIT_RESET)).isNotBlank();
  }

  @Test
  @DisplayName("Resolves USER (with anonymous IP fallback), uppercase TENANT, and GLOBAL policies")
  public void resolvePartitionKey_UserUppercaseTenantAndGlobal_ResolvesAccurately()
      throws NoSuchMethodException {
    final MockHttpServletRequest request = new MockHttpServletRequest();
    request.setRemoteAddr("10.20.30.40");
    RequestContextHolder.setRequestAttributes(new ServletRequestAttributes(request));
    TenantContextHolder.setTenantId("tenant-upper");
    final Method spelMethod =
        SamplePartitionedRateLimitController.class.getMethod("spelLimited", String.class);

    assertThat(this.evaluatorHelper.resolvePartitionKey("TENANT", spelMethod, new Object[] {"x"}))
        .isEqualTo("tenant-upper");
    assertThat(this.evaluatorHelper.resolvePartitionKey("GLOBAL", spelMethod, new Object[] {"x"}))
        .isEqualTo(RateLimitConstant.PARTITION_GLOBAL);
    assertThat(this.evaluatorHelper.resolvePartitionKey("USER", spelMethod, new Object[] {"x"}))
        .isEqualTo("10.20.30.40");

    SecurityContextHolderBridge.setAuthentication("bob@company.com", null, List.of("ROLE_USER"));
    assertThat(this.evaluatorHelper.resolvePartitionKey("USER", spelMethod, new Object[] {"x"}))
        .isEqualTo("bob@company.com");
  }

  @Test
  @DisplayName("Writes Retry-After, X-RateLimit-Reset, and X-RateLimit-Remaining: 0 on HTTP 429")
  public void evaluateRateLimit_WhenRejected_InjectsRetryAfterHeaders()
      throws NoSuchMethodException {
    final MockHttpServletRequest request = new MockHttpServletRequest();
    request.setParameter("tenantCode", "throttled-tenant");
    final MockHttpServletResponse response = new MockHttpServletResponse();
    RequestContextHolder.setRequestAttributes(new ServletRequestAttributes(request, response));
    SecurityContextHolderBridge.setAuthentication("alice@company.com", null, List.of("ROLE_USER"));

    final Method spelMethod =
        SamplePartitionedRateLimitController.class.getMethod("spelLimited", String.class);
    final String expectedBucket =
        SamplePartitionedRateLimitController.class.getName() + ":spelLimited:throttled-tenant";
    when(this.rateLimiterHelper.checkAndConsume(expectedBucket, 5, 60))
        .thenThrow(new RateLimitExceededException("Quota exhausted"));

    assertThatThrownBy(
            () ->
                this.evaluatorHelper.evaluateRateLimit(
                    SamplePartitionedRateLimitController.class, spelMethod, new Object[] {null}))
        .isInstanceOf(RateLimitExceededException.class);

    assertThat(response.getHeader(RateLimitConstant.HEADER_RATE_LIMIT_REMAINING)).isEqualTo("0");
    assertThat(response.getHeader(RateLimitConstant.HEADER_RETRY_AFTER)).isEqualTo("60");
    assertThat(response.getHeader(RateLimitConstant.HEADER_RATE_LIMIT_RESET)).isNotBlank();
  }

  @Test
  @DisplayName("Unauthenticated callers cannot spoof header or query fallback keys for #expr")
  public void resolvePartitionKey_UnauthenticatedHeaderSpoof_FallsBackToClientIp()
      throws NoSuchMethodException {
    final MockHttpServletRequest request = new MockHttpServletRequest();
    request.setRemoteAddr("198.51.100.42");
    request.addHeader("tenantCode", "spoofed-header");
    request.setParameter("tenantCode", "spoofed-param");
    RequestContextHolder.setRequestAttributes(new ServletRequestAttributes(request));
    final Method spelMethod =
        SamplePartitionedRateLimitController.class.getMethod("spelLimited", String.class);

    assertThat(
            this.evaluatorHelper.resolvePartitionKey("#tenantCode", spelMethod, new Object[] {null}))
        .isEqualTo("198.51.100.42");
  }
}
