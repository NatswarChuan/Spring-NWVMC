package io.github.natswarchuan.module.realtime.websocket;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

import io.github.natswarchuan.module.event.EntityCreatedEvent;
import io.github.natswarchuan.module.event.EntityDeletedEvent;
import io.github.natswarchuan.module.event.EntityUpdatedEvent;
import io.github.natswarchuan.module.realtime.websocket.helper.WebSocketEntityBroadcasterHelper;
import io.github.natswarchuan.module.realtime.websocket.listener.EntityEventWebSocketBroadcasterListener;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.messaging.simp.SimpMessagingTemplate;

/**
 * Unit tests verifying real-time STOMP WebSocket broadcasting and entity domain event listeners.
 *
 * @author NatswarChuan
 * @version 0.0.1
 * @since 2026-11-07
 */
public class WebSocketStompSubsystemTest {

  public SimpMessagingTemplate messagingTemplate;
  public WebSocketEntityBroadcasterHelper broadcasterHelper;
  public EntityEventWebSocketBroadcasterListener listener;

  @BeforeEach
  public void setUp() {
    messagingTemplate = mock(SimpMessagingTemplate.class);
    broadcasterHelper = new WebSocketEntityBroadcasterHelper(messagingTemplate);
    listener = new EntityEventWebSocketBroadcasterListener(broadcasterHelper);
  }

  @Test
  @DisplayName("buildTopicDestination should construct lowercase standardized topic paths")
  public void testBuildTopicDestination() {
    final String topic = broadcasterHelper.buildTopicDestination("ProductCatalog", "CREATED");
    assertThat(topic).isEqualTo("/topic/productcatalog/created");
  }

  @Test
  @DisplayName("broadcastEntityEvent should send payload to converted topic destination")
  public void testBroadcastEntityEvent() {
    final String payload = "SAMPLE_PAYLOAD";
    broadcasterHelper.broadcastEntityEvent("Order", "UPDATED", payload);

    verify(messagingTemplate).convertAndSend(eq("/topic/order/updated"), eq(payload));
  }

  @Test
  @DisplayName("domain event listener should intercept lifecycle events and dispatch STOMP broadcast")
  public void testEventListenerDispatch() {
    final String testPayload = "ENTITY_BODY";
    final EntityCreatedEvent<String> createdEvent = new EntityCreatedEvent<>(testPayload, String.class, "trace-001");
    listener.onEntityCreated(createdEvent);
    verify(messagingTemplate).convertAndSend(eq("/topic/string/created"), eq(testPayload));

    final EntityUpdatedEvent<String> updatedEvent = new EntityUpdatedEvent<>(testPayload, String.class, "trace-002");
    listener.onEntityUpdated(updatedEvent);
    verify(messagingTemplate).convertAndSend(eq("/topic/string/updated"), eq(testPayload));

    final EntityDeletedEvent<String> deletedEvent = new EntityDeletedEvent<>(testPayload, String.class, "trace-003");
    listener.onEntityDeleted(deletedEvent);
    verify(messagingTemplate).convertAndSend(eq("/topic/string/deleted"), eq(testPayload));
  }
}
