package io.github.natswarchuan.customization.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * Strongly-typed context for Group 6: Messaging &amp; Event Integration Customization.
 *
 * <p>Covers Spring Integration, Spring Cloud Stream, Spring AMQP (RabbitMQ),
 * Spring for Apache Kafka, and Spring for Apache Pulsar.
 *
 * @author NatswarChuan
 * @version 0.0.1
 * @since 2026-11-07
 */
@Getter
@Setter
@Builder(toBuilder = true)
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "Messaging and Event Integration Customization Context")
public class MessagingCustomizerContextDto {

  @Schema(description = "Spring Integration default channel name", example = "ordersProcessingChannel")
  private String integrationChannelName;

  @Schema(description = "Spring Cloud Stream binding destination topic", example = "orders.stream.inbound")
  private String streamBindingDestination;

  @Schema(description = "RabbitMQ AMQP exchange identifier", example = "orders.direct.exchange")
  private String amqpExchangeName;

  @Schema(description = "RabbitMQ routing key", example = "orders.created.key")
  private String amqpRoutingKey;

  @Schema(description = "Kafka cluster bootstrap servers list", example = "kafka1:9092,kafka2:9092")
  private String kafkaBootstrapServers;

  @Schema(description = "Kafka consumer group identifier", example = "inventory-consumer-group")
  private String kafkaConsumerGroupId;

  @Schema(description = "Kafka target topic name", example = "inventory-events")
  private String kafkaTopicName;

  @Schema(description = "Apache Pulsar service connection URL", example = "pulsar://pulsar.internal:6650")
  private String pulsarServiceUrl;

  @Schema(description = "Apache Pulsar destination topic name", example = "persistent://public/default/orders")
  private String pulsarTopicName;
}

