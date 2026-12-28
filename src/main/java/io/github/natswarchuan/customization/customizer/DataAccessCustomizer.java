package io.github.natswarchuan.customization.customizer;

import io.github.natswarchuan.customization.dto.DataCustomizerContextDto;

/**
 * SPI Customizer for Group 4: Data Access &amp; Persistence.
 *
 * <p>Provides deep interception and configuration hooks for:
 * <ul>
 *   <li>Spring Data JPA, JDBC, R2DBC, MongoDB, Redis, KeyValue, Cassandra, Neo4j,
 *       Elasticsearch, Couchbase, Spring Batch, and Spring GraphQL ({@link #customizeDataAccessContext})</li>
 * </ul>
 *
 * @author NatswarChuan
 * @version 0.0.1
 * @since 2026-11-07
 */
public interface DataAccessCustomizer {

  /**
   * Customizes SQL/NoSQL databases, cache namespaces, batch commit intervals, and GraphQL endpoints.
   *
   * @param contextDto typed data access context DTO
   */
  default void customizeDataAccessContext(final DataCustomizerContextDto contextDto) {
    // Default no-op for custom implementations
  }
}

