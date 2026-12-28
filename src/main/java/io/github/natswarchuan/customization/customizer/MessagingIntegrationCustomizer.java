package io.github.natswarchuan.customization.customizer;

import io.github.natswarchuan.customization.dto.MessagingCustomizerContextDto;

/**
 * SPI Customizer for Group 6: Messaging &amp; Event Integration.
 *
 * <p>Provides deep interception and configuration hooks for:
 * <ul>
 *   <li>Spring Integration, Spring Cloud Stream, Spring AMQP (RabbitMQ),
 *       Spring for Apache Kafka, and Spring for Apache Pulsar ({@link #customizeMessagingContext})</li>
 * </ul>
 *
 * @author NatswarChuan
 * @version 0.0.1
 * @since 2026-11-07
 */
public interface MessagingIntegrationCustomizer {

  /**
   * Customizes message brokers, channels, bindings, topics, and serialization properties.
   *
   * @param contextDto typed messaging context DTO
   */
  default void customizeMessagingContext(final MessagingCustomizerContextDto contextDto) {
    // Default no-op for custom implementations
  }
}

