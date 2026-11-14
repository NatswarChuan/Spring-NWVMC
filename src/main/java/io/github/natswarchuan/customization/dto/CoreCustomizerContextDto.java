package io.github.natswarchuan.customization.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * Strongly-typed context for Group 1: Spring Core Modules Customization.
 *
 * <p>Covers spring-core, spring-beans, spring-context, spring-expression, spring-aop,
 * spring-aspects, spring-instrument, spring-jdbc, spring-tx, spring-orm, spring-oxm,
 * spring-jms, spring-web, spring-webmvc, spring-webflux, spring-websocket, spring-test.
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
@Schema(description = "Spring Core Modules Customization Context")
public class CoreCustomizerContextDto {

  @Schema(description = "Logical Spring application name", example = "EnterpriseApiHub")
  private String applicationName;

  @Schema(description = "SpEL root evaluation expression", example = "#root.securityPrincipal")
  private String spelRootObjectExpression;

  @Schema(description = "Whether AOP proxies should use CGLIB proxyTargetClass", example = "true")
  private Boolean aopProxyTargetClass;

  @Schema(description = "Whether JVM class instrumentation is activated", example = "false")
  private Boolean enableClassInstrumentation;

  @Schema(description = "JDBC standard fetch size for batch queries", example = "200")
  private Integer jdbcFetchSize;

  @Schema(description = "Default database transaction timeout in seconds", example = "30")
  private Integer transactionTimeoutSeconds;

  @Schema(description = "Default database schema name", example = "PUBLIC")
  private String defaultSchema;

  @Schema(description = "WebSocket message broker endpoint path", example = "/ws/events")
  private String webSocketEndpointPath;

  @Schema(description = "Active test environment profile", example = "test")
  private String testEnvironmentProfile;
}

