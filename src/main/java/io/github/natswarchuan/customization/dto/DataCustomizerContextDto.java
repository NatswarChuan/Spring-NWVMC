package io.github.natswarchuan.customization.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * Strongly-typed context for Group 4: Data Access &amp; Persistence Customization.
 *
 * <p>Covers Spring Data, Spring Data JPA, Spring Data JDBC, Spring Data R2DBC,
 * Spring Data MongoDB, Spring Data Redis, Spring Data KeyValue, Spring Data Cassandra,
 * Spring Data Neo4j, Spring Data Elasticsearch, Spring Data Couchbase, Spring Batch,
 * and Spring GraphQL.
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
@Schema(description = "Data Access and Persistence Customization Context")
public class DataCustomizerContextDto {

  @Schema(description = "Hibernate DDL auto generation mode (validate, update, create)", example = "validate")
  private String hibernateDdlAuto;

  @Schema(description = "Whether to log generated SQL statements", example = "false")
  private Boolean showSql;

  @Schema(description = "Redis key namespace prefix", example = "app:cache:")
  private String redisKeyPrefix;

  @Schema(description = "MongoDB target database name", example = "enterprise_documents")
  private String mongoDatabaseName;

  @Schema(description = "Apache Cassandra keyspace identifier", example = "telemetry_keyspace")
  private String cassandraKeyspace;

  @Schema(description = "Neo4j graph database name", example = "graphdb")
  private String neo4jDatabase;

  @Schema(description = "Elasticsearch index naming prefix", example = "logs_index_")
  private String elasticsearchIndexPrefix;

  @Schema(description = "Couchbase document bucket name", example = "user_profiles")
  private String couchbaseBucketName;

  @Schema(description = "Spring Batch chunk processing commit interval", example = "500")
  private Integer batchChunkSize;

  @Schema(description = "Spring GraphQL API HTTP endpoint path", example = "/graphql")
  private String graphQlPath;
}

