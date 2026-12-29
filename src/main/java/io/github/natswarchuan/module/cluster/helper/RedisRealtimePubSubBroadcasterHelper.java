package io.github.natswarchuan.module.cluster.helper;

import com.fasterxml.jackson.databind.ObjectMapper;
import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.common.util.ObjectMapperFactoryUtil;
import io.github.natswarchuan.config.properties.ControllerToApiProperties;
import io.github.natswarchuan.core.bridge.RuntimeContext;
import io.github.natswarchuan.module.cache.util.RedisPubSubBridgeUtil;
import io.github.natswarchuan.module.cluster.constant.ClusterConstant;
import io.github.natswarchuan.module.cluster.util.RedisClientBridgeUtil;
import io.github.natswarchuan.module.event.BaseEntityEvent;
import io.github.natswarchuan.module.event.listener.EntityDomainEventListener;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.atomic.AtomicReference;
import lombok.extern.slf4j.Slf4j;

/**
 * Publishes redacted committed domain entity lifecycle summaries over Redis Pub/Sub.
 *
 * <p><strong>Experimental / outbound-only in {@code 0.1.8}:</strong> publishes minimal metadata
 * envelopes (omitting raw entity bodies and sensitive {@code @FieldSecurity} fields). Inbound
 * cross-pod SSE/WebSocket fan-out subscription is planned for {@code 0.1.9}.
 *
 * @author NatswarChuan
 * @version 0.1.8
 * @since 2026-12-29
 */
@Slf4j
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
      final ObjectMapper mapper = resolveObjectMapper();
      final Map<String, String> envelope = buildRedactedEnvelope(event);
      final String payload = mapper.writeValueAsString(envelope);
      RedisPubSubBridgeUtil.publishMessage(template, channelName, payload);
    } catch (final Exception ex) {
      log.warn(ClusterConstant.LOG_WARN_REALTIME_BROADCAST_FAILED, channelName, ex.getMessage());
    }
  }

  /** Builds a minimal non-sensitive metadata map avoiding raw {@code @FieldSecurity} leaks. */
  public Map<String, String> buildRedactedEnvelope(final BaseEntityEvent<?> event) {
    final Map<String, String> summary = new LinkedHashMap<>();
    summary.put(
        ClusterConstant.ENVELOPE_EVENT_TYPE,
        Objects.toString(event.getEventType(), CommonConstant.EMPTY_STRING));
    if (Objects.nonNull(event.getEntityClass())) {
      summary.put(ClusterConstant.ENVELOPE_ENTITY_TYPE, event.getEntityClass().getSimpleName());
    }
    summary.put(
        ClusterConstant.ENVELOPE_TRACE_ID,
        Objects.toString(event.getTraceId(), CommonConstant.EMPTY_STRING));
    summary.put(ClusterConstant.ENVELOPE_TIMESTAMP, String.valueOf(event.getTimestamp()));
    return summary;
  }

  /** Resolves host {@link ObjectMapper} bean from {@link RuntimeContext} or shared fallback. */
  public ObjectMapper resolveObjectMapper() {
    if (Objects.nonNull(frameworkContext)) {
      try {
        final ObjectMapper bean = frameworkContext.getBean(ObjectMapper.class);
        if (Objects.nonNull(bean)) {
          return bean;
        }
      } catch (final Exception ignored) {
        // Fallback to shared default mapper below
      }
    }
    return ObjectMapperFactoryUtil.resolveOrDefault(null);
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
