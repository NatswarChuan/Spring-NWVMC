package io.github.natswarchuan.core.helper;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import io.github.natswarchuan.core.annotation.RateLimit;
import io.github.natswarchuan.common.constant.RateLimitConstant;
import io.github.natswarchuan.module.security.context.TenantContextHolder;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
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
 * Unit test for {@link ControllerRateLimitEvaluatorHelper}.
 *
 * @author NatswarChuan
 * @version 0.0.1
 * @since 2026-11-07
 */
class ControllerRateLimitEvaluatorHelperTest {

  private DeclarativeRateLimiterHelper rateLimiterHelper;
  private ControllerRateLimitEvaluatorHelper evaluatorHelper;



  @BeforeEach
  void setUp() {
    this.rateLimiterHelper = mock(DeclarativeRateLimiterHelper.class);
    this.evaluatorHelper = new ControllerRateLimitEvaluatorHelper(rateLimiterHelper);
  }

  @AfterEach
  void tearDown() {
    RequestContextHolder.resetRequestAttributes();
    TenantContextHolder.clear();
  }

  @Test
  @DisplayName("Should resolve annotation from method level when present")
  void shouldResolveMethodLevelAnnotation() throws NoSuchMethodException {
    final Method method = AnnotatedInterface.class.getMethod("overriddenMethod");
    final RateLimit rateLimit = evaluatorHelper.resolveRateLimitAnnotation(AnnotatedInterface.class, method);

    assertThat(rateLimit).isNotNull();
    assertThat(rateLimit.requests()).isEqualTo(10);
    assertThat(rateLimit.windowSeconds()).isEqualTo(5);
  }

  @Test
  @DisplayName("Should fallback to interface level annotation when method is unannotated")
  void shouldFallbackToInterfaceLevelAnnotation() throws NoSuchMethodException {
    final Method method = AnnotatedInterface.class.getMethod("defaultMethod");
    final RateLimit rateLimit = evaluatorHelper.resolveRateLimitAnnotation(AnnotatedInterface.class, method);

    assertThat(rateLimit).isNotNull();
    assertThat(rateLimit.requests()).isEqualTo(100);
    assertThat(rateLimit.windowSeconds()).isEqualTo(60);
  }

  @Test
  @DisplayName("Should return null when interface and method have no RateLimit annotation")
  void shouldReturnNullWhenAbsent() throws NoSuchMethodException {
    final Method method = NonAnnotatedInterface.class.getMethod("plainMethod");
    final RateLimit rateLimit = evaluatorHelper.resolveRateLimitAnnotation(NonAnnotatedInterface.class, method);

    assertThat(rateLimit).isNull();
  }

  @Test
  @DisplayName("Should ignore spoofed X-Forwarded-For by default and resolve rightmost trusted hop")
  void shouldResolveClientIpFromForwardedHeader() {
    final MockHttpServletRequest request = new MockHttpServletRequest();
    request.setRemoteAddr("198.51.100.10");
    request.addHeader(RateLimitConstant.HEADER_X_FORWARDED_FOR, "203.0.113.195, 70.41.3.18");
    RequestContextHolder.setRequestAttributes(new ServletRequestAttributes(request));

    assertThat(evaluatorHelper.resolvePartitionKey("clientIp")).isEqualTo("198.51.100.10");

    final io.github.natswarchuan.config.properties.ControllerToApiProperties props =
        new io.github.natswarchuan.config.properties.ControllerToApiProperties();
    props.getSecurity().setTrustForwardedHeaders(true);
    final ControllerRateLimitEvaluatorHelper trustedEvaluator =
        new ControllerRateLimitEvaluatorHelper(rateLimiterHelper, null, props);
    // Default trustedProxyHops=1 resolves the rightmost hop added by the single trusted proxy.
    assertThat(trustedEvaluator.resolvePartitionKey("clientIp")).isEqualTo("70.41.3.18");
    props.getSecurity().setTrustedProxyHops(2);
    assertThat(trustedEvaluator.resolvePartitionKey("clientIp")).isEqualTo("203.0.113.195");
  }

  @Test
  @DisplayName("Should resolve tenant ID when partition policy is tenant")
  void shouldResolveTenantId() {
    TenantContextHolder.setTenantId("tenant-alpha-99");

    final String key = evaluatorHelper.resolvePartitionKey("tenant");
    assertThat(key).isEqualTo("tenant-alpha-99");
  }

  @Test
  @DisplayName("Should evaluate rate limit and inject response header")
  void shouldEvaluateAndInjectHeader() throws NoSuchMethodException {
    final MockHttpServletRequest request = new MockHttpServletRequest();
    request.setRemoteAddr("127.0.0.1");
    final MockHttpServletResponse response = new MockHttpServletResponse();
    RequestContextHolder.setRequestAttributes(new ServletRequestAttributes(request, response));

    final Method method = AnnotatedInterface.class.getMethod("defaultMethod");
    final String expectedKey = AnnotatedInterface.class.getName() + ":defaultMethod:127.0.0.1";
    when(rateLimiterHelper.checkAndConsume(expectedKey, 100, 60)).thenReturn(99);

    evaluatorHelper.evaluateRateLimit(AnnotatedInterface.class, method);

    verify(rateLimiterHelper).checkAndConsume(expectedKey, 100, 60);
    assertThat(response.getHeader(RateLimitConstant.HEADER_RATE_LIMIT_REMAINING)).isEqualTo("99");
  }
}

