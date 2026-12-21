package io.github.natswarchuan.module.metrics.helper;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.fasterxml.jackson.databind.ObjectMapper;
import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.common.constant.RateLimitConstant;
import io.github.natswarchuan.core.helper.ControllerRateLimitEvaluatorHelper;
import io.github.natswarchuan.core.helper.DeclarativeCircuitBreakerHelper;
import io.github.natswarchuan.core.helper.DeclarativeRateLimiterHelper;
import io.github.natswarchuan.exception.RateLimitExceededException;
import io.github.natswarchuan.module.cache.http.annotation.HttpCacheable;
import io.github.natswarchuan.module.cache.http.constant.HttpCacheConstant;
import io.github.natswarchuan.module.cache.http.helper.HttpCacheEvaluatorHelper;
import io.github.natswarchuan.module.metrics.constant.DynamicEntityMetricsTestConstant;
import io.github.natswarchuan.module.metrics.constant.MetricConstant;
import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.Gauge;
import io.micrometer.core.instrument.Timer;
import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import io.github.resilience4j.circuitbreaker.CircuitBreaker;
import java.lang.reflect.Method;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.ResponseEntity;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

/**
 * Unit tests verifying Stage 4 Micrometer metrics registration and helper integration.
 *
 * @author NatswarChuan
 * @version 0.0.3
 * @since 2026-11-15
 */
public class DynamicEntityMetricsHelperTest {

  @Test
  @DisplayName("Should record proxy execution latency and success counter into Micrometer")
  public void testRecordSuccess_RegistersProxyDurationTimer() {
    final SimpleMeterRegistry registry = new SimpleMeterRegistry();
    final DynamicEntityMetricsHelper metricsHelper = new DynamicEntityMetricsHelper(registry);

    metricsHelper.recordSuccess(
        DynamicEntityMetricsTestConstant.ENTITY_PRODUCT,
        DynamicEntityMetricsTestConstant.OPERATION_FIND,
        DynamicEntityMetricsTestConstant.SAMPLE_DURATION_NANOS);

    final Timer proxyTimer =
        registry.find(MetricConstant.METRIC_PROXY_REQUEST_DURATION).timer();
    assertThat(proxyTimer).isNotNull();
    assertThat(proxyTimer.count())
        .isEqualTo(DynamicEntityMetricsTestConstant.EXPECTED_SINGLE_LONG_COUNT);
    final Counter totalCounter =
        registry.find(MetricConstant.METRIC_REQUESTS_TOTAL).counter();
    assertThat(totalCounter).isNotNull();
    assertThat(totalCounter.count())
        .isEqualTo(DynamicEntityMetricsTestConstant.EXPECTED_SINGLE_COUNT);
  }

  @Test
  @DisplayName("Should record HTTP ETag HIT and MISS outcomes via HttpCacheEvaluatorHelper")
  public void testHttpCacheEvaluator_RecordsHitAndMissMetrics() {
    final SimpleMeterRegistry registry = new SimpleMeterRegistry();
    final DynamicEntityMetricsHelper metricsHelper = new DynamicEntityMetricsHelper(registry);
    final HttpCacheEvaluatorHelper cacheHelper =
        new HttpCacheEvaluatorHelper(new ObjectMapper(), metricsHelper);
    final HttpCacheable cacheable = mock(HttpCacheable.class);
    when(cacheable.maxAgeSeconds())
        .thenReturn(DynamicEntityMetricsTestConstant.CACHE_MAX_AGE_SECONDS);
    when(cacheable.isPrivate()).thenReturn(false);
    when(cacheable.mustRevalidate()).thenReturn(true);
    when(cacheable.generateETag()).thenReturn(true);

    final MockHttpServletRequest request = new MockHttpServletRequest();
    request.setRequestURI(DynamicEntityMetricsTestConstant.SAMPLE_REQUEST_URI);
    RequestContextHolder.setRequestAttributes(new ServletRequestAttributes(request));
    try {
      cacheHelper.applyHttpCaching(
          cacheable, ResponseEntity.ok(DynamicEntityMetricsTestConstant.SAMPLE_CACHE_PAYLOAD));

      final String expectedTag =
          cacheHelper.computePayloadHash(DynamicEntityMetricsTestConstant.SAMPLE_CACHE_PAYLOAD);
      request.addHeader(HttpCacheConstant.HEADER_IF_NONE_MATCH, expectedTag);
      cacheHelper.applyHttpCaching(
          cacheable, ResponseEntity.ok(DynamicEntityMetricsTestConstant.SAMPLE_CACHE_PAYLOAD));
    } finally {
      RequestContextHolder.resetRequestAttributes();
    }

    final Counter missCounter =
        registry
            .find(MetricConstant.METRIC_CACHE_HTTP_REQUESTS)
            .tag(MetricConstant.TAG_OUTCOME, MetricConstant.OUTCOME_MISS)
            .counter();
    final Counter hitCounter =
        registry
            .find(MetricConstant.METRIC_CACHE_HTTP_REQUESTS)
            .tag(MetricConstant.TAG_OUTCOME, MetricConstant.OUTCOME_HIT)
            .counter();
    assertThat(missCounter).isNotNull();
    assertThat(hitCounter).isNotNull();
    assertThat(missCounter.count())
        .isEqualTo(DynamicEntityMetricsTestConstant.EXPECTED_SINGLE_COUNT);
    assertThat(hitCounter.count())
        .isEqualTo(DynamicEntityMetricsTestConstant.EXPECTED_SINGLE_COUNT);
  }

  @Test
  @DisplayName("Should expose outbox pending gauge and record outbox dispatch duration")
  public void testOutboxMetrics_TracksPendingGaugeAndDispatchDuration() {
    final SimpleMeterRegistry registry = new SimpleMeterRegistry();
    final DynamicEntityMetricsHelper metricsHelper = new DynamicEntityMetricsHelper(registry);

    metricsHelper.updateOutboxPendingCount(
        DynamicEntityMetricsTestConstant.PENDING_OUTBOX_INITIAL);
    metricsHelper.incrementOutboxPendingCount();
    metricsHelper.recordOutboxDispatchDuration(
        DynamicEntityMetricsTestConstant.SAMPLE_DURATION_NANOS);

    final Gauge pendingGauge =
        registry.find(MetricConstant.METRIC_OUTBOX_PENDING_EVENTS).gauge();
    final Timer dispatchTimer =
        registry.find(MetricConstant.METRIC_OUTBOX_DISPATCH_DURATION).timer();
    assertThat(pendingGauge).isNotNull();
    assertThat(pendingGauge.value())
        .isEqualTo(DynamicEntityMetricsTestConstant.EXPECTED_PENDING_INCREMENTED);
    assertThat(dispatchTimer).isNotNull();
    assertThat(dispatchTimer.count())
        .isEqualTo(DynamicEntityMetricsTestConstant.EXPECTED_SINGLE_LONG_COUNT);
  }

  @Test
  @DisplayName("Should publish Resilience4j circuit breaker state gauge transitions")
  public void testCircuitBreakerMetrics_PublishesClosedAndOpenStateCodes() {
    final SimpleMeterRegistry registry = new SimpleMeterRegistry();
    final DynamicEntityMetricsHelper metricsHelper = new DynamicEntityMetricsHelper(registry);
    final DeclarativeCircuitBreakerHelper circuitBreakerHelper =
        new DeclarativeCircuitBreakerHelper(metricsHelper);
    final CircuitBreaker breaker =
        CircuitBreaker.ofDefaults(DynamicEntityMetricsTestConstant.CIRCUIT_BREAKER_NAME);

    circuitBreakerHelper.recordSuccess(
        breaker, DynamicEntityMetricsTestConstant.SAMPLE_DURATION_NANOS);
    final Gauge stateGauge =
        registry
            .find(MetricConstant.METRIC_CIRCUIT_BREAKER_STATE)
            .tag(
                MetricConstant.TAG_CIRCUIT_BREAKER,
                DynamicEntityMetricsTestConstant.CIRCUIT_BREAKER_NAME)
            .gauge();
    assertThat(stateGauge).isNotNull();
    assertThat((int) stateGauge.value()).isEqualTo(MetricConstant.CB_STATE_CLOSED);

    breaker.transitionToOpenState();
    assertThatThrownBy(() -> circuitBreakerHelper.acquirePermission(breaker))
        .isInstanceOf(RuntimeException.class);
    assertThat((int) stateGauge.value()).isEqualTo(MetricConstant.CB_STATE_OPEN);
  }

  @Test
  @DisplayName("Should increment rate limit rejection counter when quota is exceeded")
  public void testRateLimitMetrics_IncrementsRejectionCounterOnQuotaExceeded()
      throws NoSuchMethodException {
    final SimpleMeterRegistry registry = new SimpleMeterRegistry();
    final DynamicEntityMetricsHelper metricsHelper = new DynamicEntityMetricsHelper(registry);
    final DeclarativeRateLimiterHelper limiterStub = mock(DeclarativeRateLimiterHelper.class);
    when(limiterStub.checkAndConsume(anyString(), anyInt(), anyInt()))
        .thenThrow(
            new RateLimitExceededException(
                DynamicEntityMetricsTestConstant.MSG_QUOTA_EXCEEDED));

    final ControllerRateLimitEvaluatorHelper evaluator =
        new ControllerRateLimitEvaluatorHelper(limiterStub, metricsHelper);
    final Method fetchMethod =
        SampleRateLimitedMetricsController.class.getMethod(
            DynamicEntityMetricsTestConstant.METHOD_FETCH);

    assertThatThrownBy(
            () ->
                evaluator.evaluateRateLimit(
                    SampleRateLimitedMetricsController.class, fetchMethod))
        .isInstanceOf(RateLimitExceededException.class);

    final Counter rejectionCounter =
        registry
            .find(MetricConstant.METRIC_RATELIMIT_REJECTED_TOTAL)
            .tag(MetricConstant.TAG_PARTITION, RateLimitConstant.PARTITION_TENANT)
            .counter();
    assertThat(rejectionCounter).isNotNull();
    assertThat(rejectionCounter.count())
        .isEqualTo(DynamicEntityMetricsTestConstant.EXPECTED_SINGLE_COUNT);
  }

  @Test
  @DisplayName("Should fallback blank or null partition labels and tolerate null MeterRegistry")
  public void testNullSafeGuardsAndDefaultPartitionFallback() {
    final DynamicEntityMetricsHelper noRegistryHelper = new DynamicEntityMetricsHelper(null);
    assertThatCode(
            () -> {
              noRegistryHelper.recordSuccess(
                  DynamicEntityMetricsTestConstant.ENTITY_PRODUCT,
                  DynamicEntityMetricsTestConstant.OPERATION_FIND,
                  DynamicEntityMetricsTestConstant.SAMPLE_DURATION_NANOS);
              noRegistryHelper.recordHttpCacheOutcome(true);
              noRegistryHelper.updateOutboxPendingCount(
                  DynamicEntityMetricsTestConstant.PENDING_OUTBOX_INITIAL);
              noRegistryHelper.recordOutboxDispatchDuration(
                  DynamicEntityMetricsTestConstant.SAMPLE_DURATION_NANOS);
              noRegistryHelper.recordCircuitBreakerState(
                  DynamicEntityMetricsTestConstant.CIRCUIT_BREAKER_NAME,
                  MetricConstant.CB_STATE_HALF_OPEN);
              noRegistryHelper.recordRateLimitRejected(
                  DynamicEntityMetricsTestConstant.PARTITION_IP);
            })
        .doesNotThrowAnyException();

    final SimpleMeterRegistry registry = new SimpleMeterRegistry();
    final DynamicEntityMetricsHelper metricsHelper = new DynamicEntityMetricsHelper(registry);
    metricsHelper.recordRateLimitRejected(null);
    metricsHelper.recordRateLimitRejected(DynamicEntityMetricsTestConstant.BLANK_PARTITION_INPUT);
    final Counter defaultPartitionCounter =
        registry
            .find(MetricConstant.METRIC_RATELIMIT_REJECTED_TOTAL)
            .tag(MetricConstant.TAG_PARTITION, MetricConstant.PARTITION_DEFAULT)
            .counter();
    assertThat(defaultPartitionCounter).isNotNull();
    assertThat(defaultPartitionCounter.count())
        .isEqualTo(DynamicEntityMetricsTestConstant.EXPECTED_TWO_COUNT);
  }

  @Test
  @DisplayName("Should expose real-time SSE active connection gauge and track live count")
  public void testRealtimeActiveConnectionsGauge_TracksLatestCount() {
    final SimpleMeterRegistry registry = new SimpleMeterRegistry();
    final DynamicEntityMetricsHelper metricsHelper = new DynamicEntityMetricsHelper(registry);

    metricsHelper.updateRealtimeActiveConnections(5);
    final Gauge activeGauge =
        registry.find(MetricConstant.METRIC_REALTIME_ACTIVE_CONNECTIONS).gauge();
    assertThat(activeGauge).isNotNull();
    assertThat(activeGauge.value()).isEqualTo(5.0d);

    metricsHelper.updateRealtimeActiveConnections(2);
    assertThat(activeGauge.value()).isEqualTo(2.0d);
  }
}
