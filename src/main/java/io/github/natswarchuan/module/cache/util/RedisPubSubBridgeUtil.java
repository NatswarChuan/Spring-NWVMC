package io.github.natswarchuan.module.cache.util;

import io.github.natswarchuan.common.constant.BridgeConstant;
import io.github.natswarchuan.common.constant.CacheConstant;
import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.common.util.ReflectionMetadataCacheUtil;
import java.lang.reflect.Constructor;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.nio.charset.StandardCharsets;
import java.util.Objects;
import java.util.function.Consumer;
import lombok.extern.slf4j.Slf4j;

/**
 * Pure-Java reflective bridge publishing and subscribing to Redis Pub/Sub channels using optional
 * {@code StringRedisTemplate} / {@code RedisConnectionFactory} beans (zero Spring imports).
 *
 * @author NatswarChuan
 * @version 0.1.7
 * @since 2026-12-29
 */
@Slf4j
public final class RedisPubSubBridgeUtil {

  private RedisPubSubBridgeUtil() {
    throw new UnsupportedOperationException(CommonConstant.MSG_UTILITY_CLASS);
  }

  /** Publishes {@code message} on Redis {@code channel} via a reflective {@code StringRedisTemplate}. */
  public static boolean publishMessage(
      final Object stringRedisTemplate, final String channel, final String message) {
    if (Objects.isNull(stringRedisTemplate)) {
      return false;
    }
    if (Objects.isNull(channel)) {
      return false;
    }
    if (Objects.isNull(message)) {
      return false;
    }
    try {
      final Method sendMethod =
          ReflectionMetadataCacheUtil.resolveMethod(
              stringRedisTemplate.getClass(),
              CacheConstant.METHOD_CONVERT_AND_SEND,
              String.class,
              Object.class);
      if (Objects.isNull(sendMethod)) {
        return false;
      }
      sendMethod.invoke(stringRedisTemplate, channel, message);
      return true;
    } catch (final Exception ex) {
      log.debug(CommonConstant.STR_REFLECTIVE_PUBLISH_EVENT_FAILED, ex.getMessage(), ex);
      return false;
    }
  }

  /** Publishes a UTF-8 Pub/Sub message using a reflective {@code RedisConnectionFactory}. */
  public static boolean publishViaConnectionFactory(
      final Object connectionFactory, final String channel, final String message) {
    if (Objects.isNull(connectionFactory)) {
      return false;
    }
    if (Objects.isNull(channel)) {
      return false;
    }
    if (Objects.isNull(message)) {
      return false;
    }
    Object connection = null;
    try {
      connection =
          ReflectionMetadataCacheUtil.resolveMethod(
                  connectionFactory.getClass(), BridgeConstant.METHOD_GET_CONNECTION)
              .invoke(connectionFactory);
      if (Objects.isNull(connection)) {
        return false;
      }
      final Method publishMethod =
          ReflectionMetadataCacheUtil.resolveMethod(
              connection.getClass(), CacheConstant.METHOD_PUBLISH, byte[].class, byte[].class);
      if (Objects.isNull(publishMethod)) {
        return false;
      }
      publishMethod.invoke(
          connection,
          channel.getBytes(StandardCharsets.UTF_8),
          message.getBytes(StandardCharsets.UTF_8));
      return true;
    } catch (final Exception ex) {
      log.warn(CacheConstant.LOG_WARN_CACHE_PUBSUB_PUBLISH_FAILED, channel, ex.getMessage());
      return false;
    } finally {
      closeConnectionQuietly(connection);
    }
  }

  /** Stops and destroys a reflective {@code RedisMessageListenerContainer} on shutdown. */
  public static void stopListenerContainer(final Object container, final String channel) {
    TwoTierCacheInvalidationUtil.stopListenerContainer(container, channel);
  }

  /** Closes a reflective Redis connection quietly when non-null. */
  public static void closeConnectionQuietly(final Object connection) {
    if (Objects.isNull(connection)) {
      return;
    }
    try {
      ReflectionMetadataCacheUtil.resolveMethod(connection.getClass(), CacheConstant.METHOD_CLOSE)
          .invoke(connection);
    } catch (final Exception ignored) {
      // Closing connection during cleanup
    }
  }

  /** Broadcasts a JSON single-key L1 eviction payload on the scoped channel. */
  public static boolean publishJsonEviction(
      final Object connectionFactory, final String channel, final String jsonPayload) {
    return publishViaConnectionFactory(connectionFactory, channel, jsonPayload);
  }

  /** Broadcasts a single-key L1 eviction payload on default channel (legacy 3-arg delegate). */
  public static boolean publishCacheKeyEviction(
      final Object connectionFactory, final String regionName, final String key) {
    final String json =
        new io.github.natswarchuan.module.cache.helper.RedisCacheInvalidationHelper()
            .encodeKeyEviction(regionName, key, null);
    return publishViaConnectionFactory(
        connectionFactory, CacheConstant.CHANNEL_CACHE_EVICT, json);
  }

  /** Subscribes a {@link Consumer} onto a Redis Pub/Sub channel via reflective listener container. */
  public static Object subscribeChannel(
      final Object connectionFactory, final String channel, final Consumer<String> onMessage) {
    if (Objects.isNull(connectionFactory)) {
      return null;
    }
    if (Objects.isNull(onMessage)) {
      return null;
    }
    final Class<?> containerClass =
        ReflectionMetadataCacheUtil.resolveClass(
            CacheConstant.CLASS_REDIS_MESSAGE_LISTENER_CONTAINER);
    final Class<?> listenerClass =
        ReflectionMetadataCacheUtil.resolveClass(CacheConstant.CLASS_REDIS_MESSAGE_LISTENER);
    final Class<?> channelTopicClass =
        ReflectionMetadataCacheUtil.resolveClass(CacheConstant.CLASS_REDIS_CHANNEL_TOPIC);
    final Class<?> topicClass =
        ReflectionMetadataCacheUtil.resolveClass(CacheConstant.CLASS_REDIS_TOPIC);
    if (Objects.isNull(containerClass)) {
      log.debug(
          CacheConstant.LOG_DEBUG_REDIS_CACHE_PUBSUB_SKIPPED,
          channel,
          CacheConstant.CLASS_REDIS_MESSAGE_LISTENER_CONTAINER);
      return null;
    }
    if (Objects.isNull(listenerClass)) {
      log.debug(
          CacheConstant.LOG_DEBUG_REDIS_CACHE_PUBSUB_SKIPPED,
          channel,
          CacheConstant.CLASS_REDIS_MESSAGE_LISTENER);
      return null;
    }
    return startListenerContainer(connectionFactory, channel, onMessage);
  }

  /** Instantiates, binds, and starts a reflective {@code RedisMessageListenerContainer}. */
  public static Object startListenerContainer(
      final Object connectionFactory, final String channel, final Consumer<String> onMessage) {
    try {
      final Class<?> containerClass =
          ReflectionMetadataCacheUtil.resolveClass(
              CacheConstant.CLASS_REDIS_MESSAGE_LISTENER_CONTAINER);
      final Class<?> listenerClass =
          ReflectionMetadataCacheUtil.resolveClass(CacheConstant.CLASS_REDIS_MESSAGE_LISTENER);
      final Class<?> channelTopicClass =
          ReflectionMetadataCacheUtil.resolveClass(CacheConstant.CLASS_REDIS_CHANNEL_TOPIC);
      final Class<?> topicClass =
          ReflectionMetadataCacheUtil.resolveClass(CacheConstant.CLASS_REDIS_TOPIC);
      final Object container =
          ReflectionMetadataCacheUtil.resolveConstructor(containerClass).newInstance();
      ReflectionMetadataCacheUtil.resolveMethod(
              containerClass,
              CacheConstant.METHOD_SET_CONNECTION_FACTORY,
              getFactoryParam(containerClass))
          .invoke(container, connectionFactory);
      final Object proxyListener = createMessageListenerProxy(listenerClass, onMessage);
      final Constructor<?> topicCtor =
          ReflectionMetadataCacheUtil.resolveConstructor(channelTopicClass, String.class);
      final Object topic = topicCtor.newInstance(channel);
      ReflectionMetadataCacheUtil.resolveMethod(
              containerClass, CacheConstant.METHOD_ADD_MESSAGE_LISTENER, listenerClass, topicClass)
          .invoke(container, proxyListener, topic);
      ReflectionMetadataCacheUtil.resolveMethod(
              containerClass, CacheConstant.METHOD_AFTER_PROPERTIES_SET)
          .invoke(container);
      ReflectionMetadataCacheUtil.resolveMethod(containerClass, CacheConstant.METHOD_START)
          .invoke(container);
      log.info(CacheConstant.LOG_INFO_REDIS_CACHE_PUBSUB_SUBSCRIBED, channel);
      return container;
    } catch (final Exception ex) {
      log.warn(CacheConstant.LOG_WARN_CACHE_PUBSUB_LIFECYCLE, channel, ex.getMessage());
      return null;
    }
  }

  /** Resolves the single parameter type of {@code setConnectionFactory} on a container class. */
  public static Class<?> getFactoryParam(final Class<?> containerClass) {
    for (final Method method : containerClass.getMethods()) {
      if (!Objects.equals(method.getName(), CacheConstant.METHOD_SET_CONNECTION_FACTORY)) {
        continue;
      }
      if (method.getParameterCount() == CommonConstant.ONE) {
        return method.getParameterTypes()[CommonConstant.ZERO];
      }
    }
    return Object.class;
  }

  /** Builds a JDK dynamic {@code MessageListener} proxy forwarding UTF-8 payloads to {@code onMessage}. */
  public static Object createMessageListenerProxy(
      final Class<?> listenerClass, final Consumer<String> onMessage) {
    return Proxy.newProxyInstance(
        listenerClass.getClassLoader(),
        new Class<?>[] {listenerClass},
        (proxy, method, args) -> {
          if (Objects.equals(method.getName(), CacheConstant.METHOD_ON_MESSAGE)) {
            deliverMessagePayload(args, onMessage);
            return null;
          }
          if (Objects.equals(method.getName(), CommonConstant.METHOD_EQUALS)) {
            return isSameProxy(proxy, args);
          }
          if (Objects.equals(method.getName(), CommonConstant.METHOD_HASH_CODE)) {
            return System.identityHashCode(proxy);
          }
          return null;
        });
  }

  /** Extracts raw UTF-8 body from a reflective Spring Data Redis {@code Message}. */
  public static void deliverMessagePayload(final Object[] args, final Consumer<String> onMessage) {
    if (Objects.isNull(args)) {
      return;
    }
    if (args.length < CommonConstant.ONE) {
      return;
    }
    final Object msg = args[CommonConstant.ZERO];
    if (Objects.isNull(msg)) {
      return;
    }
    try {
      final Object body =
          ReflectionMetadataCacheUtil.resolveMethod(msg.getClass(), CacheConstant.METHOD_GET_BODY)
              .invoke(msg);
      if (body instanceof byte[] bytes) {
        onMessage.accept(decodePayload(bytes));
      }
    } catch (final Exception ex) {
      log.debug(CommonConstant.STR_REFLECTIVE_PUBLISH_EVENT_FAILED, ex.getMessage(), ex);
    }
  }

  /** Evaluates reflexive identity equality for JDK dynamic proxies. */
  public static Boolean isSameProxy(final Object proxy, final Object[] args) {
    if (Objects.isNull(args)) {
      return Boolean.FALSE;
    }
    if (args.length < CommonConstant.ONE) {
      return Boolean.FALSE;
    }
    return proxy == args[CommonConstant.ZERO];
  }

  /** Decodes a raw UTF-8 Redis Pub/Sub byte payload safely. */
  public static String decodePayload(final byte[] bytes) {
    if (Objects.isNull(bytes)) {
      return CommonConstant.EMPTY_STRING;
    }
    return new String(bytes, StandardCharsets.UTF_8);
  }
}
