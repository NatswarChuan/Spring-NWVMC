package io.github.natswarchuan.customization.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * Strongly-typed context for Group 5: Spring Cloud &amp; Distributed Systems Customization.
 *
 * <p>Covers Spring Cloud Config, Spring Cloud Netflix, Spring Cloud Gateway,
 * Spring Cloud OpenFeign, Spring Cloud Circuit Breaker, Spring Cloud Consul,
 * Spring Cloud Zookeeper, Spring Cloud Vault, Spring Cloud Sleuth / OpenTelemetry,
 * Spring Cloud Function, and Spring Cloud Task.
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
@Schema(description = "Spring Cloud and Distributed Systems Customization Context")
public class CloudCustomizerContextDto {

  @Schema(description = "Spring Cloud Config Server URI", example = "https://config.cloud.internal:8888")
  private String configServerUri;

  @Schema(description = "Netflix Eureka Service Discovery endpoint URL", example = "http://eureka.internal:8761/eureka")
  private String eurekaServiceUrl;

  @Schema(description = "API Gateway routing prefix path", example = "/api/v1/gateway")
  private String gatewayRoutePrefix;

  @Schema(description = "OpenFeign target client name", example = "InventoryServiceClient")
  private String feignClientName;

  @Schema(description = "Circuit breaker failure rate threshold percentage", example = "50")
  private Integer circuitBreakerFailureThresholdPercentage;

  @Schema(description = "HashiCorp Consul agent host", example = "consul.service.internal")
  private String consulHost;

  @Schema(description = "Apache Zookeeper connection string", example = "zk1:2181,zk2:2181")
  private String zookeeperConnectString;

  @Schema(description = "Vault authentication access token", example = "s.123456789abcdef")
  private String vaultToken;

  @Schema(description = "Distributed tracing sampling rate (0.0 to 1.0)", example = "0.1")
  private String tracingSamplerProbability;

  @Schema(description = "Serverless Cloud Function definition mapping", example = "uppercase|reverse")
  private String serverlessFunctionDefinition;

  @Schema(description = "Spring Cloud Task unique execution identifier", example = "TASK-RUN-20261107")
  private String taskExecutionId;
}

