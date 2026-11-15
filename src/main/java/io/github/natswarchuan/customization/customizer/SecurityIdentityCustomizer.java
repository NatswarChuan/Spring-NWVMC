package io.github.natswarchuan.customization.customizer;

import io.github.natswarchuan.customization.dto.SecurityCustomizerContextDto;

/**
 * Pure Java SPI Customizer for Group 3: Security & Identity.
 *
 * <p>Provides deep interception and configuration hooks for host security infrastructure.
 *
 * @author NatswarChuan
 * @version 0.0.1
 * @since 2026-11-07
 */
public interface SecurityIdentityCustomizer {

  default void customizeSecurityFilterChain(final Object http) throws Exception {
    // Default no-op
  }

  default void customizeSecurityIdentityContext(final SecurityCustomizerContextDto contextDto) {
    // Default no-op
  }
}
