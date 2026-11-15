package io.github.natswarchuan.module.realtime.helper;

import static org.assertj.core.api.Assertions.assertThat;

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
    sseRegistryHelper = new SseEmitterRegistryHelper();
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
}

