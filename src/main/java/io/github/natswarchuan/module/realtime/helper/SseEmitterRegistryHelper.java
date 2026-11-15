package io.github.natswarchuan.module.realtime.helper;


import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.common.constant.BridgeConstant;
import io.github.natswarchuan.common.constant.EventConstant;
import io.github.natswarchuan.common.util.ReflectionMetadataCacheUtil;
import io.github.natswarchuan.core.annotation.AutoComponent;
import java.lang.reflect.Method;
import java.util.List;
import java.util.Objects;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Consumer;
import lombok.extern.slf4j.Slf4j;

/**
 * Pure Java helper managing lifecycle and coordinating broadcast Server-Sent Events (SSE) real-time.
 *
 * <p>Contains zero compile-time Spring WebMVC imports, dynamically delegating to host SseEmitter via reflection.
 *
 * @author NatswarChuan
 * @version 0.0.1
 * @since 2026-11-08
 */
@Slf4j
@AutoComponent
public final class SseEmitterRegistryHelper {

  private final ConcurrentHashMap<String, CopyOnWriteArrayList<Object>> emitterMap =
      new ConcurrentHashMap<>();

  /**
   * Registers a new SSE connection for target entity type reflectively.
   *
   * @param <T> emitter type
   * @param entityName name entity class
   * @return initialized SseEmitter instance or null if runtime unavailable
   */
  @SuppressWarnings("unchecked")
  public <T> T createEmitter(final String entityName) {
    final Object emitter = instantiateSseEmitter();
    if (Objects.isNull(emitter)) {
      return null;
    }
    final CopyOnWriteArrayList<Object> list = emitterMap.computeIfAbsent(
        entityName,
        k -> new CopyOnWriteArrayList<>()
    );
    list.add(emitter);

    registerCallbacks(entityName, emitter);
    sendHeartbeat(entityName, emitter);

    return (T) emitter;
  }

  /**
   * Instantiates host SseEmitter reflectively.
   *
   * @return SseEmitter instance or null
   */
  public Object instantiateSseEmitter() {
    try {
      final Class<?> clazz =
          ReflectionMetadataCacheUtil.resolveClass(BridgeConstant.CLASS_SSE_EMITTER);
      return ReflectionMetadataCacheUtil.resolveConstructor(clazz, Long.class)
          .newInstance(EventConstant.DEFAULT_SSE_TIMEOUT_MILLIS);
    } catch (final Exception ex) {
      log.warn(CommonConstant.STR_SSE_EMITTER_CLASS_UNAVAILABLE, ex.getMessage());
      return null;
    }
  }

  /**
   * Registers completion, timeout, and error callbacks to prevent memory leaks.
   *
   * @param entityName entity class name
   * @param emitter target SseEmitter instance
   */
  public void registerCallbacks(final String entityName, final Object emitter) {
    if (Objects.isNull(emitter)) {
      return;
    }
    try {
      final Class<?> emitterClass = emitter.getClass();
      final Method onCompletion = ReflectionMetadataCacheUtil.resolveMethod(
          emitterClass, CommonConstant.STR_ON_COMPLETION, Runnable.class);
      onCompletion.invoke(emitter, (Runnable) () -> removeEmitter(entityName, emitter));

      final Method onTimeout = ReflectionMetadataCacheUtil.resolveMethod(
          emitterClass, CommonConstant.STR_ON_TIMEOUT, Runnable.class);
      onTimeout.invoke(emitter, (Runnable) () -> removeEmitter(entityName, emitter));

      final Method onError = ReflectionMetadataCacheUtil.resolveMethod(
          emitterClass, CommonConstant.STR_ON_ERROR, Consumer.class);
      onError.invoke(emitter, (Consumer<?>) throwable -> removeEmitter(entityName, emitter));
    } catch (final Exception ex) {
      log.debug(CommonConstant.STR_CALLBACK_REGISTRATION_FAILED_ON_SSE, ex.getMessage());
    }
  }

  /**
   * Sends initial heartbeat SSE event to verify connection readiness.
   *
   * @param entityName entity class name
   * @param emitter target SseEmitter instance
   */
  public void sendHeartbeat(final String entityName, final Object emitter) {
    if (Objects.isNull(emitter)) {
      return;
    }
    try {
      final Object eventObj = buildSseEvent(EventConstant.SSE_EVENT_NAME_HEARTBEAT, null, EventConstant.SSE_HEARTBEAT_DATA);
      if (Objects.nonNull(eventObj)) {
        final Method sendMethod = ReflectionMetadataCacheUtil.resolveMethod(
            emitter.getClass(), CommonConstant.STR_SEND, Object.class);
        sendMethod.invoke(emitter, eventObj);
      }
    } catch (final Exception ex) {
      log.warn(EventConstant.LOG_SSE_ERROR, entityName, ex.getMessage());
      removeEmitter(entityName, emitter);
    }
  }

  /**
   * Broadcasts entity change event to all active SSE subscribers.
   *
   * @param entityName entity class name
   * @param eventType lifecycle event action identifier
   * @param data event payload data
   */
  public void broadcast(final String entityName, final String eventType, final Object data) {
    final List<Object> list = emitterMap.get(entityName);
    if (Objects.isNull(list)) {
      return;
    }
    for (final Object emitter : list) {
      try {
        final Object eventObj = buildSseEvent(EventConstant.SSE_EVENT_NAME_CHANGE, eventType, data);
        if (Objects.nonNull(eventObj)) {
          final Method sendMethod = ReflectionMetadataCacheUtil.resolveMethod(
              emitter.getClass(), CommonConstant.STR_SEND, Object.class);
          sendMethod.invoke(emitter, eventObj);
        }
      } catch (final Exception ex) {
        log.warn(EventConstant.LOG_SSE_ERROR, entityName, ex.getMessage());
        removeEmitter(entityName, emitter);
      }
    }
  }

  /**
   * Reflectively constructs SseEventBuilder object.
   *
   * @param name event name
   * @param id event id
   * @param data event payload
   * @return configured event object or null
   */
  public Object buildSseEvent(final String name, final String id, final Object data) {
    try {
      final Class<?> sseEmitterClass =
          ReflectionMetadataCacheUtil.resolveClass(BridgeConstant.CLASS_SSE_EMITTER);
      final Method eventMethod =
          ReflectionMetadataCacheUtil.resolveMethod(sseEmitterClass, CommonConstant.STR_EVENT);
      Object builder = eventMethod.invoke(null);
      if (Objects.nonNull(name)) {
        final Method nameMethod = ReflectionMetadataCacheUtil.resolveMethod(
            builder.getClass(), CommonConstant.STR_NAME, String.class);
        builder = nameMethod.invoke(builder, name);
      }
      if (Objects.nonNull(id)) {
        final Method idMethod = ReflectionMetadataCacheUtil.resolveMethod(
            builder.getClass(), CommonConstant.FIELD_ID, String.class);
        builder = idMethod.invoke(builder, id);
      }
      if (Objects.nonNull(data)) {
        final Method dataMethod = ReflectionMetadataCacheUtil.resolveMethod(
            builder.getClass(), CommonConstant.STR_DATA, Object.class);
        builder = dataMethod.invoke(builder, data);
      }
      return builder;
    } catch (final Exception ex) {
      log.debug(CommonConstant.STR_FAILED_TO_BUILD_SSE_EMITTER_EVENT, ex.getMessage());
      return null;
    }
  }

  /**
   * Unregisters and closes SSE connection preventing resource leaks.
   *
   * @param entityName entity class name
   * @param emitter target SseEmitter instance
   */
  public void removeEmitter(final String entityName, final Object emitter) {
    final List<Object> list = emitterMap.get(entityName);
    if (Objects.nonNull(list)) {
      list.remove(emitter);
    }
  }

  /**
   * Counts active SSE connections for target entity.
   *
   * @param entityName entity class name
   * @return count of open connections
   */
  public int getActiveCount(final String entityName) {
    final List<Object> list = emitterMap.get(entityName);
    if (Objects.isNull(list)) {
      return 0;
    }
    return list.size();
  }
}
