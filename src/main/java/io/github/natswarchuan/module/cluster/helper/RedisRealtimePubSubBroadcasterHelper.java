package io.github.natswarchuan.module.cluster.helper;

import com.fasterxml.jackson.databind.ObjectMapper;
import io.github.natswarchuan.common.util.ObjectMapperFactoryUtil;
import io.github.natswarchuan.config.properties.ControllerToApiProperties;
import io.github.natswarchuan.core.bridge.RuntimeContext;
import io.github.natswarchuan.module.cache.util.RedisPubSubBridgeUtil;
import io.github.natswarchuan.module.cluster.constant.ClusterConstant;
import io.github.natswarchuan.module.cluster.util.RedisClientBridgeUtil;
import io.github.natswarchuan.module.event.BaseEntityEvent;
import io.github.natswarchuan.module.event.listener.EntityDomainEventListener;
import java.util.Objects;
import java.util.concurrent.atomic.AtomicReference;

/**
 * Fans out committed domain entity lifecycle events across sibling pods over Redis Pub/Sub so
 * local SSE and WebSocket registries stay synchronized in Kubernetes clusters.
 *
 * @author NatswarChuan
 * @version 0.1.7
 * @since 2026-12-29
 */
public final class RedisRealtimePubSubBroadcasterHelper implements EntityDomainEventListener {

  private final RuntimeContext frameworkContext;
  private final AtomicReference<Object> templateRef;
  private final String channelName;

  /** Primary DI constructor resolving {@code StringRedisTemplate} lazily from context. */
  public RedisRealtimePubSubBroadcasterHelper(
      final RuntimeContext frameworkContext, final ControllerToApiProperties properties) {
    this.frameworkContext = frameworkContext;
    this.templateRef = new AtomicReference<>();
    this.channelName =
        RedisClientBridgeUtil.resolvePubSubPrefix(properties) + ClusterConstant.CHANNEL_REALTIME;
  }

  /** Direct constructor for unit tests providing a stubbed {@code StringRedisTemplate}. */
  public RedisRealtimePubSubBroadcasterHelper(
      final Object stringRedisTemplate, final String channelPrefix) {
    this.frameworkContext = null;
    this.templateRef = new AtomicReference<>(stringRedisTemplate);
    this.channelName =
        Objects.requireNonNullElse(channelPrefix, ClusterConstant.DEFAULT_PUBSUB_CHANNEL_PREFIX)
            + ClusterConstant.CHANNEL_REALTIME;
  }

  /** {@inheritDoc} */
  @Override
  public void onEntityEvent(final BaseEntityEvent<?> event) {
    if (Objects.isNull(event)) {
      return;
    }
    final Object template = RedisClientBridgeUtil.resolveTemplate(templateRef, frameworkContext);
    try {
      final ObjectMapper mapper = ObjectMapperFactoryUtil.resolveOrDefault(null);
      final String payload = mapper.writeValueAsString(event);
      RedisPubSubBridgeUtil.publishMessage(template, channelName, payload);
    } catch (final Exception ignored) {
      // Isolated from originating domain mutation
    }
  }

  /** {@inheritDoc} */
  @Override
  public int getOrder() {
    return ClusterConstant.REALTIME_BROADCASTER_ORDER;
  }

  /** Returns the configured Redis Pub/Sub channel name. */
  public String getChannelName() {
    return channelName;
  }
}
