package io.github.natswarchuan.customization.customizer;

import io.github.natswarchuan.customization.dto.CloudCustomizerContextDto;

/**
 * SPI Customizer for Group 5: Spring Cloud &amp; Distributed Systems.
 *
 * <p>Provides deep interception and configuration hooks for:
 * <ul>
 *   <li>Spring Cloud Config, Spring Cloud Netflix, Spring Cloud Gateway,
 *       Spring Cloud OpenFeign, Spring Cloud Circuit Breaker, Spring Cloud Consul,
 *       Spring Cloud Zookeeper, Spring Cloud Vault, Spring Cloud Sleuth / OpenTelemetry,
 *       Spring Cloud Function, and Spring Cloud Task ({@link #customizeCloudContext})</li>
 * </ul>
 *
 * @author NatswarChuan
 * @version 0.0.1
 * @since 2026-11-07
 */
public interface SpringCloudCustomizer {

  /**
   * Customizes cloud config URIs, discovery endpoints, gateway routing, resilience, and distributed tracing.
   *
   * @param contextDto typed cloud and distributed systems context DTO
   */
  default void customizeCloudContext(final CloudCustomizerContextDto contextDto) {
    // Default no-op for custom implementations
  }
}

