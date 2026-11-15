package io.github.natswarchuan.customization.customizer;

import io.github.natswarchuan.customization.dto.CoreCustomizerContextDto;

/**
 * Pure Java SPI Customizer for Group 1: Core Modules.
 *
 * <p>Provides deep interception and configuration hooks for host runtime components
 * using universal Object descriptors, decoupled from compile-time Spring imports.
 *
 * @author NatswarChuan
 * @version 0.0.1
 * @since 2026-11-07
 */
public interface SpringCoreCustomizer {

  default void customizeBeanFactory(final Object beanFactory) {
    // Default no-op
  }

  default void customizeApplicationContext(final Object applicationContext) {
    // Default no-op
  }

  default void customizeCoreContext(final CoreCustomizerContextDto contextDto) {
    // Default no-op
  }

  default void customizeJdbcTemplate(final Object jdbcTemplate) {
    // Default no-op
  }

  default void customizeTransactionManager(final Object transactionManager) {
    // Default no-op
  }

  default void customizeHttpClient(final Object restClientBuilder) {
    // Default no-op
  }

  default void customizeWebMvc(final Object configurer) {
    // Default no-op
  }

  default void customizeWebSocket(final Object configurer) {
    // Default no-op
  }
}
