package io.github.natswarchuan.module.event.provider;

import io.github.natswarchuan.module.event.OutboxEvent;
import java.util.Map;

/**
 * Service Provider Interface (SPI) allowing enterprise architectures to deliver outbox events
 * to message brokers (Apache Kafka, RabbitMQ, AWS SQS/SNS, Google Cloud Pub/Sub)
 * without coupling the core framework to specific infrastructure clients.
 *
 * @author NatswarChuan
 * @version 0.0.1
 * @since 2026-11-06
 */
public interface OutboxEventDispatcherProvider {

  /**
   * Dispatches an outbox event to external message bus or downstream listener.
   *
   * @param event outbox record with payload and metadata
   * @param headers message headers including trace context
   * @return {@code true} if dispatch acknowledged successfully
   * @throws Exception if broker rejected or network failure occurred
   */
  default boolean dispatch(final OutboxEvent event, final Map<String, String> headers) throws Exception {
    return true;
  }
}

