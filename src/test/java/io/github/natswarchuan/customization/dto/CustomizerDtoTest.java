package io.github.natswarchuan.customization.dto;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * Unit test verifying builders and getters for all Customizer Context DTOs.
 *
 * @author NatswarChuan
 * @version 0.0.1
 * @since 2026-11-07
 */
class CustomizerDtoTest {

  @Test
  @DisplayName("Should verify CoreCustomizerContextDto")
  void shouldVerifyCoreCustomizerContextDto() {
    final CoreCustomizerContextDto dto = CoreCustomizerContextDto.builder()
        .applicationName("CoreApp")
        .spelRootObjectExpression("#root")
        .aopProxyTargetClass(true)
        .enableClassInstrumentation(false)
        .jdbcFetchSize(100)
        .transactionTimeoutSeconds(15)
        .defaultSchema("APP")
        .webSocketEndpointPath("/ws")
        .testEnvironmentProfile("test")
        .build();

    assertThat(dto.getApplicationName()).isEqualTo("CoreApp");
    assertThat(dto.getSpelRootObjectExpression()).isEqualTo("#root");
    assertThat(dto.getAopProxyTargetClass()).isTrue();
    assertThat(dto.getEnableClassInstrumentation()).isFalse();
    assertThat(dto.getJdbcFetchSize()).isEqualTo(100);
    assertThat(dto.getTransactionTimeoutSeconds()).isEqualTo(15);
    assertThat(dto.getDefaultSchema()).isEqualTo("APP");
    assertThat(dto.getWebSocketEndpointPath()).isEqualTo("/ws");
    assertThat(dto.getTestEnvironmentProfile()).isEqualTo("test");

    final CoreCustomizerContextDto copy = dto.toBuilder().applicationName("CoreApp2").build();
    assertThat(copy.getApplicationName()).isEqualTo("CoreApp2");
  }

  @Test
  @DisplayName("Should verify PlatformAiCustomizerContextDto")
  void shouldVerifyPlatformAiCustomizerContextDto() {
    final PlatformAiCustomizerContextDto dto = PlatformAiCustomizerContextDto.builder()
        .bootBannerMode("CONSOLE")
        .lazyInitialization(true)
        .aiModelProvider("OpenAI")
        .aiEmbeddingModel("text-embedding")
        .aiTemperature(0.5d)
        .aiMaxTokens(1024)
        .vectorStoreCollectionName("vectors")
        .build();

    assertThat(dto.getBootBannerMode()).isEqualTo("CONSOLE");
    assertThat(dto.getLazyInitialization()).isTrue();
    assertThat(dto.getAiModelProvider()).isEqualTo("OpenAI");
    assertThat(dto.getAiTemperature()).isEqualTo(0.5d);
    assertThat(dto.getAiMaxTokens()).isEqualTo(1024);
    assertThat(dto.getVectorStoreCollectionName()).isEqualTo("vectors");
  }

  @Test
  @DisplayName("Should verify SecurityCustomizerContextDto")
  void shouldVerifySecurityCustomizerContextDto() {
    final SecurityCustomizerContextDto dto = SecurityCustomizerContextDto.builder()
        .issuerUri("https://auth.example.com")
        .jwkSetUri("https://auth.example.com/jwks")
        .audience("api://service")
        .requireHttps(true)
        .credHubBaseUri("https://credhub.internal")
        .secretVaultPath("/secret/vault")
        .build();

    assertThat(dto.getIssuerUri()).isEqualTo("https://auth.example.com");
    assertThat(dto.getRequireHttps()).isTrue();
    assertThat(dto.getSecretVaultPath()).isEqualTo("/secret/vault");
  }

  @Test
  @DisplayName("Should verify DataCustomizerContextDto")
  void shouldVerifyDataCustomizerContextDto() {
    final DataCustomizerContextDto dto = DataCustomizerContextDto.builder()
        .hibernateDdlAuto("validate")
        .showSql(true)
        .redisKeyPrefix("cache:")
        .mongoDatabaseName("mongo_db")
        .cassandraKeyspace("keyspace")
        .neo4jDatabase("neo4j")
        .elasticsearchIndexPrefix("idx_")
        .couchbaseBucketName("bucket")
        .batchChunkSize(250)
        .graphQlPath("/graphql")
        .build();

    assertThat(dto.getHibernateDdlAuto()).isEqualTo("validate");
    assertThat(dto.getShowSql()).isTrue();
    assertThat(dto.getBatchChunkSize()).isEqualTo(250);
  }

  @Test
  @DisplayName("Should verify CloudCustomizerContextDto")
  void shouldVerifyCloudCustomizerContextDto() {
    final CloudCustomizerContextDto dto = CloudCustomizerContextDto.builder()
        .configServerUri("https://config.internal")
        .eurekaServiceUrl("https://eureka.internal")
        .gatewayRoutePrefix("/gw")
        .feignClientName("UserClient")
        .circuitBreakerFailureThresholdPercentage(40)
        .consulHost("consul.internal")
        .zookeeperConnectString("zk:2181")
        .vaultToken("tok-123")
        .tracingSamplerProbability("1.0")
        .serverlessFunctionDefinition("func")
        .taskExecutionId("TASK-1")
        .build();

    assertThat(dto.getConfigServerUri()).isEqualTo("https://config.internal");
    assertThat(dto.getCircuitBreakerFailureThresholdPercentage()).isEqualTo(40);
  }

  @Test
  @DisplayName("Should verify MessagingCustomizerContextDto")
  void shouldVerifyMessagingCustomizerContextDto() {
    final MessagingCustomizerContextDto dto = MessagingCustomizerContextDto.builder()
        .integrationChannelName("chan-1")
        .streamBindingDestination("dest-1")
        .amqpExchangeName("ex-1")
        .amqpRoutingKey("key-1")
        .kafkaBootstrapServers("kafka:9092")
        .kafkaConsumerGroupId("grp-1")
        .kafkaTopicName("topic-1")
        .pulsarServiceUrl("pulsar:6650")
        .pulsarTopicName("p-topic")
        .build();

    assertThat(dto.getIntegrationChannelName()).isEqualTo("chan-1");
    assertThat(dto.getKafkaTopicName()).isEqualTo("topic-1");
  }

  @Test
  @DisplayName("Should verify ArchitectureCustomizerContextDto")
  void shouldVerifyArchitectureCustomizerContextDto() {
    final ArchitectureCustomizerContextDto dto = ArchitectureCustomizerContextDto.builder()
        .sessionStoreType("REDIS")
        .sessionTimeoutSeconds(3600)
        .modulithRootPackage("io.github.natswarchuan")
        .enforceModulithBoundaries(true)
        .hateoasBaseUri("https://api.example.com")
        .restdocsOutputDir("target/snippets")
        .shellPromptText("shell:>")
        .floGraphCanvasId("canvas-01")
        .build();

    assertThat(dto.getSessionStoreType()).isEqualTo("REDIS");
    assertThat(dto.getEnforceModulithBoundaries()).isTrue();
  }

  @Test
  @DisplayName("Should verify CustomizerRegistrySummaryDto")
  void shouldVerifyCustomizerRegistrySummaryDto() {
    final CustomizerRegistrySummaryDto summary = CustomizerRegistrySummaryDto.builder()
        .coreCustomizerCount(1)
        .platformAiCustomizerCount(2)
        .securityCustomizerCount(1)
        .dataCustomizerCount(3)
        .cloudCustomizerCount(1)
        .messagingCustomizerCount(2)
        .architectureCustomizerCount(1)
        .totalCustomizerCount(11)
        .build();

    assertThat(summary.getTotalCustomizerCount()).isEqualTo(11);
    assertThat(summary.getCoreCustomizerCount()).isEqualTo(1);
    assertThat(summary.getDataCustomizerCount()).isEqualTo(3);
  }
}

