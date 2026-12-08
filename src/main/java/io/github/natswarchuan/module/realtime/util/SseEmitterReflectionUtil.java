package io.github.natswarchuan.module.realtime.util;

import io.github.natswarchuan.common.constant.BridgeConstant;
import io.github.natswarchuan.common.constant.BridgeConstant;
import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.common.constant.EventConstant;
import io.github.natswarchuan.common.util.ReflectionMetadataCacheUtil;
import io.github.natswarchuan.module.security.context.TenantContextHolder;
import java.lang.reflect.Method;
import java.util.Objects;
import java.util.function.Consumer;
import lombok.extern.slf4j.Slf4j;

/**
 * Pure Java reflection utility encapsulating host Spring {@code SseEmitter} instantiation,
 * lifecycle callback binding, event construction, and delivery.
 *
 * <p>Eliminates direct compile-time Spring WebMVC imports while guaranteeing full stack-trace
 * logging on reflection or transport failures.
 *
 * @author NatswarChuan
 * @version 0.0.3
 * @since 2026-11-15
 */
@Slf4j
public final class SseEmitterReflectionUtil {

  private SseEmitterReflectionUtil() {
    throw new UnsupportedOperationException(CommonConstant.MSG_UTILITY_CLASS);
  }

  /**
   * Instantiates host {@code SseEmitter} reflectively with the specified timeout.
   *
   * @param timeoutMillis idle timeout duration in milliseconds
   * @return initialized {@code SseEmitter} instance or {@code null} if unavailable
   */
  public static Object instantiateSseEmitter(final long timeoutMillis) {
    try {
      final Class<?> clazz =
          ReflectionMetadataCacheUtil.resolveClass(BridgeConstant.CLASS_SSE_EMITTER);
      return ReflectionMetadataCacheUtil.resolveConstructor(clazz, Long.class)
          .newInstance(timeoutMillis);
    } catch (final Exception ex) {
      log.warn(CommonConstant.STR_SSE_EMITTER_CLASS_UNAVAILABLE, ex.getMessage(), ex);
      return null;
    }
  }

  /**
   * Registers completion, timeout, and error callbacks on the emitter invoking cleanup action.
   *
   * @param emitter target {@code SseEmitter} instance
   * @param onCleanup cleanup hook executed when connection terminates or errors
   */
  public static void registerCallbacks(final Object emitter, final Runnable onCleanup) {
    if (Objects.isNull(emitter)) {
      return;
    }
    if (Objects.isNull(onCleanup)) {
      return;
    }
    try {
      final Class<?> emitterClass = emitter.getClass();
      final Method onCompletion = ReflectionMetadataCacheUtil.resolveMethod(
          emitterClass, CommonConstant.STR_ON_COMPLETION, Runnable.class);
      onCompletion.invoke(emitter, onCleanup);

      final Method onTimeout = ReflectionMetadataCacheUtil.resolveMethod(
          emitterClass, CommonConstant.STR_ON_TIMEOUT, Runnable.class);
      onTimeout.invoke(emitter, onCleanup);

      final Method onError = ReflectionMetadataCacheUtil.resolveMethod(
          emitterClass, CommonConstant.STR_ON_ERROR, Consumer.class);
      onError.invoke(emitter, (Consumer<?>) throwable -> onCleanup.run());
    } catch (final Exception ex) {
      log.debug(CommonConstant.STR_CALLBACK_REGISTRATION_FAILED_ON_SSE, ex.getMessage(), ex);
    }
  }

  /**
   * Sends a constructed SSE event builder object through target emitter.
   *
   * @param entityName entity class name for warning attribution
   * @param emitter target {@code SseEmitter} instance
   * @param eventObj constructed {@code SseEventBuilder} object
   * @return {@code true} if send succeeded, {@code false} when failed and caller should evict
   */
  public static boolean sendEventObject(
      final String entityName, final Object emitter, final Object eventObj) {
    if (Objects.isNull(emitter)) {
      return false;
    }
    if (Objects.isNull(eventObj)) {
      return true;
    }
    try {
      final Class<?> builderClass =
          ReflectionMetadataCacheUtil.resolveClass(BridgeConstant.CLASS_SSE_EVENT_BUILDER);
      Method sendMethod = null;
      if (Objects.nonNull(builderClass)) {
        sendMethod =
            ReflectionMetadataCacheUtil.resolveMethod(
                emitter.getClass(), CommonConstant.STR_SEND, builderClass);
      }
      if (Objects.isNull(sendMethod)) {
        sendMethod =
            ReflectionMetadataCacheUtil.resolveMethod(
                emitter.getClass(), CommonConstant.STR_SEND, Object.class);
      }
      sendMethod.invoke(emitter, eventObj);
      return true;
    } catch (final Exception ex) {
      log.warn(EventConstant.LOG_SSE_ERROR, entityName, ex.getMessage(), ex);
      return false;
    }
  }

  /**
   * Reflectively builds a host {@code SseEmitter.SseEventBuilder} payload.
   *
   * @param name event name (nullable)
   * @param id event identifier (nullable)
   * @param data event payload object (nullable)
   * @return constructed event object or {@code null} on reflection failure
   */
  public static Object buildSseEvent(final String name, final String id, final Object data) {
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
      log.debug(CommonConstant.STR_FAILED_TO_BUILD_SSE_EMITTER_EVENT, ex.getMessage(), ex);
      return null;
    }
  }

  /**
   * Completes an evicted or terminating host {@code SseEmitter} reflectively so client connections
   * close promptly instead of leaking sockets until container idle timeout.
   *
   * @param emitter target {@code SseEmitter} instance (nullable)
   */
  public static void completeEmitterSafely(final Object emitter) {
    if (Objects.isNull(emitter)) {
      return;
    }
    try {
      final Method completeMethod =
          ReflectionMetadataCacheUtil.resolveMethod(emitter.getClass(), CommonConstant.STR_COMPLETE);
      if (Objects.nonNull(completeMethod)) {
        completeMethod.invoke(emitter);
      }
    } catch (final Exception ex) {
      log.debug(EventConstant.LOG_SSE_COMPLETED, emitter.getClass().getSimpleName(), ex);
    }
  }

  /**
   * Captures the currently bound tenant identifier when active, or {@code null} when unbound.
   *
   * @return bound tenant ID or {@code null}
   */
  public static String captureActiveTenantId() {
    if (!TenantContextHolder.isTenantBound()) {
      return null;
    }
    return TenantContextHolder.getTenantId();
  }

  /**
   * Resolves the tenant-isolated SSE subscriber bucket key for an entity channel.
   *
   * @param entityName target entity simple name
   * @param tenantId active tenant identifier (nullable)
   * @return tenant-scoped channel key or base {@code entityName} when global/unbound
   */
  public static String resolveScopedChannelKey(final String entityName, final String tenantId) {
    if (Objects.isNull(entityName)) {
      return CommonConstant.EMPTY_STRING;
    }
    if (entityName.contains(CommonConstant.COLON_SEPARATOR)) {
      return entityName;
    }
    if (Objects.isNull(tenantId)) {
      return entityName;
    }
    final String trimmed = tenantId.trim();
    if (trimmed.isEmpty()) {
      return entityName;
    }
    return entityName + CommonConstant.COLON_SEPARATOR + trimmed;
  }
}
