package io.github.natswarchuan.module.realtime.websocket;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

import io.github.natswarchuan.exception.AccessDeniedBusinessException;
import io.github.natswarchuan.module.event.EntityCreatedEvent;
import io.github.natswarchuan.module.event.EntityDeletedEvent;
import io.github.natswarchuan.module.event.EntityUpdatedEvent;
import io.github.natswarchuan.module.realtime.websocket.constant.WebSocketStompConstant;
import io.github.natswarchuan.module.realtime.websocket.helper.WebSocketEntityBroadcasterHelper;
import io.github.natswarchuan.module.realtime.websocket.listener.EntityEventWebSocketBroadcasterListener;
import io.github.natswarchuan.module.realtime.websocket.util.WebSocketStompChannelAuthUtil;
import java.util.HashMap;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.messaging.Message;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.messaging.simp.stomp.StompCommand;
import org.springframework.messaging.simp.stomp.StompHeaderAccessor;
import org.springframework.messaging.support.MessageBuilder;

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
  @DisplayName("dispatchToDestination should send payload to converted topic destination")
  public void testBroadcastEntityEvent() {
    final String payload = "SAMPLE_PAYLOAD";
    broadcasterHelper.dispatchToDestination("/topic/order/updated", "Order", payload);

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

  @Test
  @DisplayName("STOMP channel auth uses session tenant and blocks cross-tenant or 2-segment topics")
  public void testStompChannelTenantAndSessionGuard() {
    final io.github.natswarchuan.config.properties.ControllerToApiProperties props =
        new io.github.natswarchuan.config.properties.ControllerToApiProperties();
    final Map<String, Object> attrs = new HashMap<>();
    attrs.put(WebSocketStompConstant.ATTR_WS_PRINCIPAL, "alice");
    attrs.put(WebSocketStompConstant.ATTR_WS_TENANT_ID, "tenant-a");

    final StompHeaderAccessor sameTenant = StompHeaderAccessor.create(StompCommand.SUBSCRIBE);
    sameTenant.setSessionAttributes(attrs);
    sameTenant.setDestination("/topic/tenant-a/order/created");
    final Message<byte[]> sameMsg = MessageBuilder.createMessage(new byte[0], sameTenant.getMessageHeaders());
    WebSocketStompChannelAuthUtil.validateStompFrame(sameMsg, props, null);

    final StompHeaderAccessor crossTenant = StompHeaderAccessor.create(StompCommand.SUBSCRIBE);
    crossTenant.setSessionAttributes(attrs);
    crossTenant.setDestination("/topic/tenant-b/order/created");
    final Message<byte[]> crossMsg = MessageBuilder.createMessage(new byte[0], crossTenant.getMessageHeaders());
    assertThatThrownBy(() -> WebSocketStompChannelAuthUtil.validateStompFrame(crossMsg, props, null))
        .isInstanceOf(AccessDeniedBusinessException.class);

    final StompHeaderAccessor globalTopic = StompHeaderAccessor.create(StompCommand.SUBSCRIBE);
    globalTopic.setSessionAttributes(attrs);
    globalTopic.setDestination("/topic/order/created");
    final Message<byte[]> globalMsg = MessageBuilder.createMessage(new byte[0], globalTopic.getMessageHeaders());
    assertThatThrownBy(() -> WebSocketStompChannelAuthUtil.validateStompFrame(globalMsg, props, null))
        .isInstanceOf(AccessDeniedBusinessException.class);
  }
}
