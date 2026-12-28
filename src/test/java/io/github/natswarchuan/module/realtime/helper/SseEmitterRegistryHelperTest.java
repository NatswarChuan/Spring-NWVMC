package io.github.natswarchuan.module.realtime.helper;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

import io.github.natswarchuan.common.constant.StandardHttpStatus;
import io.github.natswarchuan.config.properties.ControllerToApiProperties;
import io.github.natswarchuan.exception.BaseBusinessException;
import io.github.natswarchuan.module.metrics.constant.MetricConstant;
import io.github.natswarchuan.module.metrics.helper.DynamicEntityMetricsHelper;
import io.github.natswarchuan.module.realtime.util.SseHeartbeatSweeperUtil;
import io.github.natswarchuan.module.security.context.TenantContextHolder;
import io.micrometer.core.instrument.Gauge;
import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import java.lang.ref.WeakReference;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

/**
 * test unit for {@link SseEmitterRegistryHelper}.
 * @author NatswarChuan
 */
public class SseEmitterRegistryHelperTest {

  private SseEmitterRegistryHelper sseRegistryHelper;

  @BeforeEach
  public void setUp() {
    TenantContextHolder.clear();
    sseRegistryHelper = new SseEmitterRegistryHelper();
  }

  @AfterEach
  public void tearDown() {
    TenantContextHolder.clear();
  }

  @Test
  @DisplayName("createEmitter: register successfully emitter and manages chinh xac count connection")
  public void createEmitter_ValidEntityName_AddsEmitterToRegistry() {
    final String entityName = "Order";
    final SseEmitter emitter1 = sseRegistryHelper.createEmitter(entityName);
    final SseEmitter emitter2 = sseRegistryHelper.createEmitter(entityName);

    assertThat(emitter1).isNotNull();
    assertThat(emitter2).isNotNull();
    assertThat(sseRegistryHelper.getActiveCount(entityName)).isEqualTo(2);

    sseRegistryHelper.removeEmitter(entityName, emitter1);
    assertThat(sseRegistryHelper.getActiveCount(entityName)).isEqualTo(1);
  }

  @Test
  @DisplayName("broadcast: broadcast su kien toi the emitter multing mo ma not phat generates error")
  public void broadcast_ActiveEmitters_SendsDataWithoutException() {
    final String entityName = "Customer";
    sseRegistryHelper.createEmitter(entityName);

    sseRegistryHelper.broadcast(entityName, "TEST_EVENT", "Sample Data");
    assertThat(sseRegistryHelper.getActiveCount(entityName)).isEqualTo(1);
  }

  @Test
  @DisplayName("getActiveCount: returns 0 when entity chua has bat ky connection SSE nao")
  public void getActiveCount_UnknownEntity_ReturnsZero() {
    assertThat(sseRegistryHelper.getActiveCount("NonExistentEntity")).isZero();
  }

  @Test
  @DisplayName("createEmitter: returns null when sseEnabled is disabled")
  public void createEmitter_DisabledConfig_ReturnsNull() {
    final ControllerToApiProperties props = new ControllerToApiProperties();
    props.getRealtime().setSseEnabled(false);
    final SseEmitterRegistryHelper disabledHelper = new SseEmitterRegistryHelper(props, null);

    final SseEmitter disabledEmitter = disabledHelper.createEmitter("Order");
    assertThat(disabledEmitter).isNull();
    assertThat(disabledHelper.computeTotalActiveCount()).isZero();
  }

  @Test
  @DisplayName("createEmitter: evicts oldest emitter above maxEmittersPerEntity and syncs Micrometer gauge")
  public void createEmitter_EnforcesCapScalesTimeoutAndSyncsGauge() {
    final ControllerToApiProperties props = new ControllerToApiProperties();
    props.getRealtime().setMaxEmittersPerEntity(2);
    props.getRealtime().setHeartbeatSeconds(12L);
    final SimpleMeterRegistry meterRegistry = new SimpleMeterRegistry();
    final DynamicEntityMetricsHelper metricsHelper = new DynamicEntityMetricsHelper(meterRegistry);
    final SseEmitterRegistryHelper boundedHelper = new SseEmitterRegistryHelper(props, metricsHelper);

    final SseEmitter first = boundedHelper.createEmitter("Order");
    final SseEmitter second = boundedHelper.createEmitter("Order");
    final SseEmitter third = boundedHelper.createEmitter("Order");

    assertThat(first).isNotNull();
    assertThat(third.getTimeout()).isEqualTo(1_440_000L);
    assertThat(boundedHelper.getActiveCount("Order")).isEqualTo(2);
    assertThat(boundedHelper.computeTotalActiveCount()).isEqualTo(2);

    final Gauge activeGauge =
        meterRegistry.find(MetricConstant.METRIC_REALTIME_ACTIVE_CONNECTIONS).gauge();
    assertThat(activeGauge).isNotNull();
    assertThat(activeGauge.value()).isEqualTo(2.0d);

    boundedHelper.removeEmitter("Order", second);
    assertThat(boundedHelper.getActiveCount("Order")).isEqualTo(1);
    assertThat(activeGauge.value()).isEqualTo(1.0d);
  }

  @Test
  @DisplayName("createEmitter & broadcastToTenant isolate active emitter channels across tenants")
  public void createEmitter_MultiTenantChannels_IsolatesTenants() {
    TenantContextHolder.setTenantId("TENANT-ALPHA");
    final SseEmitter alphaEmitter = sseRegistryHelper.createEmitter("Order");
    assertThat(sseRegistryHelper.getActiveCount("Order")).isEqualTo(1);

    TenantContextHolder.setTenantId("TENANT-BETA");
    assertThat(sseRegistryHelper.getActiveCount("Order")).isZero();
    final SseEmitter betaEmitter = sseRegistryHelper.createEmitter("Order");
    assertThat(alphaEmitter).isNotSameAs(betaEmitter);
    assertThat(sseRegistryHelper.getActiveCount("Order")).isEqualTo(1);
    assertThat(sseRegistryHelper.computeTotalActiveCount()).isEqualTo(2);
  }

  @Test
  @DisplayName("createEmitter: throws HTTP 429 when global maxTotalEmitters ceiling is reached")
  public void createEmitter_GlobalCapExceeded_Throws429() {
    final ControllerToApiProperties props = new ControllerToApiProperties();
    props.getRealtime().setMaxTotalEmitters(1);
    final SseEmitterRegistryHelper capped = new SseEmitterRegistryHelper(props, null);

    final SseEmitter created = capped.createEmitter("Order");
    assertThat(created).isNotNull();
    assertThatThrownBy(() -> capped.createEmitter("Customer"))
        .isInstanceOf(BaseBusinessException.class)
        .satisfies(
            ex ->
                assertThat(((BaseBusinessException) ex).getHttpStatus())
                    .isEqualTo(StandardHttpStatus.TOO_MANY_REQUESTS));
  }

  @Test
  @DisplayName("SseHeartbeatSweeperUtil: lazy start is idempotent and collected owner shuts down executor")
  public void sweeper_StartsOnceAndShutsDownOnCollectedOwner() {
    final AtomicReference<ScheduledExecutorService> ref = new AtomicReference<>();
    final ControllerToApiProperties props = new ControllerToApiProperties();
    props.getRealtime().setHeartbeatSeconds(10L);
    SseHeartbeatSweeperUtil.ensureWeakSweeperStarted(ref, sseRegistryHelper, props.getRealtime());
    final ScheduledExecutorService first = ref.get();
    assertThat(first).isNotNull();
    SseHeartbeatSweeperUtil.ensureWeakSweeperStarted(ref, sseRegistryHelper, props.getRealtime());
    assertThat(ref.get()).isSameAs(first);
    first.shutdownNow();

    final ScheduledExecutorService mockExecutor = mock(ScheduledExecutorService.class);
    SseHeartbeatSweeperUtil.runSweepTick(new WeakReference<>(null), mockExecutor);
    verify(mockExecutor).shutdownNow();
  }
}

