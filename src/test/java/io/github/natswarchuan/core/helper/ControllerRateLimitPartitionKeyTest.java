package io.github.natswarchuan.core.helper;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import io.github.natswarchuan.common.constant.RateLimitConstant;
import io.github.natswarchuan.module.metrics.helper.DynamicEntityMetricsHelper;
import io.github.natswarchuan.module.security.context.TenantContextHolder;
import java.lang.reflect.Method;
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

    final Method spelMethod =
        SamplePartitionedRateLimitController.class.getMethod("spelLimited", String.class);
    when(this.rateLimiterHelper.checkAndConsume("query-tenant", 5, 60)).thenReturn(4);

    this.evaluatorHelper.evaluateRateLimit(
        SamplePartitionedRateLimitController.class, spelMethod, new Object[] {null});

    verify(this.rateLimiterHelper).checkAndConsume("query-tenant", 5, 60);
    assertThat(response.getHeader(RateLimitConstant.HEADER_RATE_LIMIT_REMAINING)).isEqualTo("4");
  }
}
